package cn.local.waves.data

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.FormBody
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONArray
import org.json.JSONObject
import java.util.concurrent.TimeUnit

class KuroClient(private val store: SecureStore) {

    fun interface RawSink {
        fun record(path: String, status: Int, code: Int, payload: String)
    }

    var rawSink: RawSink? = null

    var cache: CacheStore? = null

    data class CacheSpec(val type: String, val uid: String, val sub: String, val ttl: Long)

    private fun cacheSpecFor(path: String, form: Map<String, String>): CacheSpec? {
        val policy = CACHE_POLICIES[path] ?: return null
        val uid = form["roleId"]?.takeIf { it.isNotBlank() } ?: "_"
        val endpoint = path.substringAfterLast("/")
        val discriminator = listOf("id", "catalogueId", "postId", "entryId", "eventType", "period", "otherUserId", "content")
            .firstNotNullOfOrNull { form[it] }
        val sub = if (discriminator == null) endpoint else "$endpoint|$discriminator"
        return CacheSpec(policy.first, uid, sub, policy.second)
    }

    private fun cachedObject(spec: CacheSpec?): JSONObject? {
        val store = cache ?: return null
        val key = spec ?: return null
        return store.get(key.type, key.uid, key.sub) { JSONObject(it) }?.value
    }

    private fun cachedArray(spec: CacheSpec?): JSONArray? {
        val store = cache ?: return null
        val key = spec ?: return null
        return store.get(key.type, key.uid, key.sub) { JSONArray(it) }?.value
    }

    private fun fallbackObject(spec: CacheSpec?): JSONObject? {
        val store = cache ?: return null
        val key = spec ?: return null
        return store.getIgnoringTtl(key.type, key.uid, key.sub) { JSONObject(it) }
    }

    private fun storeObject(spec: CacheSpec?, value: JSONObject) {
        val store = cache ?: return
        val key = spec ?: return
        store.put(key.type, key.uid, key.sub, value.toString(), key.ttl)
    }

    private fun storeArray(spec: CacheSpec?, value: JSONArray) {
        val store = cache ?: return
        val key = spec ?: return
        store.put(key.type, key.uid, key.sub, value.toString(), key.ttl)
    }

    private val client = OkHttpClient.Builder()
        .connectTimeout(15, TimeUnit.SECONDS)
        .readTimeout(20, TimeUnit.SECONDS)
        .callTimeout(30, TimeUnit.SECONDS)
        .build()

    /**
     * 发送短信验证码。首次 `geeTestData` 传空；命中 `geeTest:true` 后，用户在极验窗口过完验证，
     * 把四件套 proof（JSON 字符串）传进来重发。返回体里 `geeTest` 为真表示仍需验证。
     */
    suspend fun sendSms(mobile: String, geeTestData: String = ""): JSONObject =
        postObject(
            "/user/getSmsCode",
            mapOf("mobile" to mobile, "geeTestData" to geeTestData),
            android = true,
        )

    suspend fun login(mobile: String, code: String): String {
        val json = postObject(
            "/user/sdkLogin",
            mapOf("mobile" to mobile, "code" to code, "devCode" to store.deviceId, "gameList" to ""),
            android = true,
        )
        val token = json.optString("token")
        if (token.isEmpty()) throw KuroException(-3, "登录响应缺少 token")
        return token
    }

    suspend fun roles(token: String): List<Role> {
        val data = postAny("/gamer/role/list", mapOf("gameId" to "3"), token = token)
        val array = when (data) {
            is JSONArray -> data
            is JSONObject -> data.optJSONArray("roleList") ?: data.optJSONArray("list") ?: JSONArray()
            else -> JSONArray()
        }
        return buildList {
            for (i in 0 until array.length()) {
                val item = array.optJSONObject(i) ?: continue
                add(
                    Role(
                        gameId = item.optInt("gameId", 3),
                        serverId = item.optString("serverId"),
                        roleId = item.optString("roleId"),
                        roleName = item.optString("roleName", "漂泊者"),
                        level = item.optInt("level"),
                        iconUrl = item.optString("roleIconUrl").takeIf { it.isNotBlank() },
                    ),
                )
            }
        }
    }

    suspend fun requestToken(token: String, role: Role): String {
        val data = postAny(
            "/aki/roleBox/requestToken",
            mapOf("serverId" to role.serverId, "roleId" to role.roleId),
            token = token,
            did = store.deviceId,
            bat = "",
        )
        val obj = data as? JSONObject ?: throw KuroException(-3, "数据令牌响应异常")
        return obj.optString("accessToken").takeIf { it.isNotBlank() }
            ?: throw KuroException(-3, "未拿到数据令牌")
    }

    suspend fun widget(token: String, role: Role, bat: String): DailyInfo {
        val form = mapOf(
            "type" to "2",
            "sizeType" to "1",
            "gameId" to role.gameId.toString(),
            "serverId" to role.serverId,
            "roleId" to role.roleId,
        )
        var data = postObject(
            "/gamer/widget/game3/getData",
            form,
            token = token,
            bat = bat,
        )
        // getData 只是读服务端快照；超过 5 分钟就让服务端重新生成（官方 App 刷新按钮同款接口）。
        val snap = data.optJSONObject("energyData")
        val snapRefresh = snap?.optLong("refreshTimeStamp") ?: 0L
        val snapCur = snap?.optInt("cur") ?: 0
        val snapTotal = snap?.optInt("total") ?: 0
        val snapAtMs = if (snapRefresh > 0 && snapTotal > 0) {
            snapRefresh * 1000 - (snapTotal - snapCur) * ENERGY_STEP_MS
        } else {
            0L
        }
        if (snapAtMs <= 0 || System.currentTimeMillis() - snapAtMs > 5 * 60_000L) {
            val refreshed = runCatching {
                postObject("/gamer/widget/game3/refresh", form, token = token, bat = bat, force = true)
            }.getOrNull()
            if (refreshed != null && refreshed.optJSONObject("energyData") != null) {
                data = refreshed
            }
        }
        val energy = data.optJSONObject("energyData") ?: JSONObject()
        val storeEnergy = data.optJSONObject("storeEnergyData") ?: JSONObject()
        val liveness = data.optJSONObject("livenessData") ?: JSONObject()
        val tower = data.optJSONObject("towerData")
        val slash = data.optJSONObject("slashTowerData")
        return DailyInfo(
            roleName = data.optString("roleName", role.roleName),
            hasSignIn = data.optBoolean("hasSignIn"),
            signInText = data.optString("signInTxt"),
            energyCur = energy.optInt("cur"),
            energyTotal = energy.optInt("total", 240),
            energyFullAt = energy.optLong("refreshTimeStamp"),
            storeEnergyCur = storeEnergy.optInt("cur"),
            storeEnergyTotal = storeEnergy.optInt("total", 480),
            livenessCur = liveness.optInt("cur"),
            livenessTotal = liveness.optInt("total", 100),
            towerName = tower?.optString("name"),
            towerCur = tower?.optInt("cur") ?: 0,
            towerTotal = tower?.optInt("total") ?: 0,
            towerEndAt = tower?.optLong("refreshTimeStamp")?.takeIf { it > 0 }
                ?: tower?.optLong("expireTimeStamp") ?: 0L,
            slashName = slash?.optString("name"),
            slashCur = slash?.optInt("cur") ?: 0,
            slashTotal = slash?.optInt("total") ?: 0,
            slashEndAt = slash?.optLong("refreshTimeStamp")?.takeIf { it > 0 }
                ?: slash?.optLong("expireTimeStamp") ?: 0L,
        )
    }

    suspend fun baseInfo(token: String, role: Role, bat: String): BaseInfo {
        val data = postObject(
            "/aki/roleBox/akiBox/baseData",
            mapOf(
                "gameId" to role.gameId.toString(),
                "serverId" to role.serverId,
                "roleId" to role.roleId,
            ),
            token = token,
            bat = bat,
        )
        return BaseInfo(
            name = data.optString("name", role.roleName),
            uid = data.optString("id", role.roleId),
            level = data.optInt("level"),
            worldLevel = data.optInt("worldLevel"),
            activeDays = data.optInt("activeDays"),
            roleNum = data.optInt("roleNum"),
            achievementCount = data.optInt("achievementCount"),
            storeEnergy = data.optInt("storeEnergy"),
            storeEnergyLimit = data.optInt("storeEnergyLimit"),
        )
    }

    suspend fun signInit(token: String, role: Role, bat: String): SignInitInfo {
        val data = postObject(
            "/encourage/signIn/initSignInV2",
            mapOf(
                "gameId" to role.gameId.toString(),
                "serverId" to role.serverId,
                "roleId" to role.roleId,
            ),
            token = token,
            bat = bat,
        )
        return SignInitInfo(
            signed = data.optBoolean("isSigIn"),
            signedNum = data.optInt("sigInNum"),
            serverTime = data.optString("nowServerTimes"),
        )
    }

    suspend fun signIn(token: String, role: Role, bat: String, month: String) {
        postObject(
            "/encourage/signIn/v2",
            mapOf(
                "gameId" to role.gameId.toString(),
                "serverId" to role.serverId,
                "roleId" to role.roleId,
                "reqMonth" to month,
            ),
            token = token,
            bat = bat,
        )
    }

    suspend fun tower(token: String, role: Role, bat: String): TowerData {
        val index = parseTower(postObject("/aki/roleBox/akiBox/towerIndex", challengeForm(role), token = token, bat = bat))
        val detail = try {
            parseTower(postObject("/aki/roleBox/akiBox/towerDataDetail", challengeForm(role), token = token, bat = bat))
        } catch (e: kotlinx.coroutines.CancellationException) {
            throw e
        } catch (_: Exception) {
            null
        }
        val richer = detail?.takeIf { d -> d.difficulties.any { dif -> dif.areas.any { it.floors.isNotEmpty() } } }
        val current = index.difficulties.firstOrNull()?.difficulty
        val merged = richer ?: index
        // 详情里含历史难度；把索引标出的当前赛季难度排到第一位，避免默认展示旧数据。
        return if (current == null) merged else merged.copy(
            difficulties = merged.difficulties.sortedByDescending { it.difficulty == current },
        )
    }

    suspend fun slash(token: String, role: Role, bat: String): SlashData {
        val index = parseSlash(postObject("/aki/roleBox/akiBox/slashIndex", challengeForm(role), token = token, bat = bat))
        val detail = try {
            parseSlash(postObject("/aki/roleBox/akiBox/slashDetail", challengeForm(role), token = token, bat = bat))
        } catch (e: kotlinx.coroutines.CancellationException) {
            throw e
        } catch (_: Exception) {
            null
        }
        val richer = detail?.takeIf { d -> d.difficulties.any { it.challenges.isNotEmpty() } }
        val current = index.difficulties.firstOrNull()?.difficulty
        val merged = richer ?: index
        // 同上：海墟详情也包含往期难度，默认切到当前赛季。
        return if (current == null) merged else merged.copy(
            difficulties = merged.difficulties.sortedByDescending { it.difficulty == current },
        )
    }

    suspend fun matrix(token: String, role: Role, bat: String): MatrixData {
        val index = parseMatrix(postObject("/aki/roleBox/akiBox/newTowerIndex", challengeForm(role), token = token, bat = bat))
        val detail = try {
            parseMatrix(postObject("/aki/roleBox/akiBox/newTowerDetail", challengeForm(role), token = token, bat = bat))
        } catch (e: kotlinx.coroutines.CancellationException) {
            throw e
        } catch (_: Exception) {
            null
        }
        if (detail == null) return index
        val byMode = detail.modes.associateBy { it.modeId }
        val merged = index.modes.map { base ->
            val d = byMode[base.modeId] ?: return@map base
            base.copy(
                unlocked = base.unlocked || d.unlocked,
                hasRecord = base.hasRecord || d.hasRecord,
                rank = if (d.rank != 0) d.rank else base.rank,
                score = if (d.score != 0) d.score else base.score,
                bossCount = if (d.bossCount != 0) d.bossCount else base.bossCount,
                passBoss = if (d.passBoss != 0) d.passBoss else base.passBoss,
                round = if (d.round != 0) d.round else base.round,
                teams = if (d.teams.isNotEmpty()) d.teams else base.teams,
            )
        }
        val extra = detail.modes.filter { m -> index.modes.none { it.modeId == m.modeId } }
        return index.copy(unlocked = index.unlocked || detail.unlocked, modes = merged + extra)
    }

    suspend fun hologram(token: String, role: Role, bat: String): HologramData =
        parseHologram(postObject("/aki/roleBox/akiBox/challengeDetails", challengeForm(role), token = token, bat = bat))

    suspend fun explore(token: String, role: Role, bat: String): ExploreView =
        parseExplore(
            postObject(
                "/aki/roleBox/akiBox/exploreIndex",
                challengeForm(role) + mapOf("channelId" to "19", "countryCode" to "1"),
                token = token,
                bat = bat,
            ),
        )

    suspend fun calabash(token: String, role: Role, bat: String): CalabashView =
        parseCalabash(postObject("/aki/roleBox/akiBox/calabashData", challengeForm(role), token = token, bat = bat))

    suspend fun skins(token: String, role: Role, bat: String): GenericView =
        parseGeneric(postObject("/aki/roleBox/akiBox/skinData", challengeForm(role), token = token, bat = bat))

    suspend fun motor(token: String, role: Role, bat: String): GenericView =
        parseGeneric(postObject("/aki/roleBox/akiBox/motor", challengeForm(role), token = token, bat = bat))

    suspend fun activities(token: String, role: Role, bat: String): ActivityView =
        parseMoreActivity(postObject("/aki/roleBox/akiBox/moreActivity", challengeForm(role), token = token, bat = bat))

    suspend fun refreshPanel(token: String, role: Role, bat: String) {
        postObject("/aki/roleBox/akiBox/refreshData", challengeForm(role), token = token, bat = bat)
    }

    suspend fun mine(token: String): GenericView {
        val root = postObject("/user/mineV2", emptyMap(), token = token)
        // mineV2 的标量都在 data.mine 下，直接 parse 根对象会得到空视图。
        return parseGeneric(root.optJSONObject("mine") ?: root)
    }

    suspend fun dataReview(token: String): GenericView =
        parseGeneric(asObject(getAny("/encourage/three/getDataReview", token = token)))

    suspend fun goldTotal(token: String): GenericView =
        parseGeneric(asObject(postAny("/encourage/gold/getTotalGold", emptyMap(), token = token)))

    suspend fun taskProcess(token: String): GenericView =
        parseGeneric(asObject(postAny("/encourage/level/getTaskProcess", emptyMap(), token = token)))

    suspend fun newsList(eventType: String?, force: Boolean = false): List<NewsItem> {
        val form = mutableMapOf("gameId" to "3", "pageSize" to "20")
        if (!eventType.isNullOrBlank()) form["eventType"] = eventType
        return parseNewsList(
            postObject("/forum/companyEvent/findEventList", form, community = true, force = force),
            eventType?.toIntOrNull() ?: 0,
        )
    }

    suspend fun newsDetail(postId: String): NewsDetail = parseNewsDetail(
        postObject(
            "/forum/getPostDetail",
            mapOf("postId" to postId, "isOnlyPublisher" to "1", "showOrderType" to "2"),
            community = true,
        ),
    )

    suspend fun officialBbs(force: Boolean = false): List<NewsItem> = parseNewsList(
        postObject(
            "/forum/getMinePost",
            mapOf(
                "searchType" to "1",
                "type" to "2",
                "otherUserId" to "10011001",
                "pageIndex" to "1",
                "pageSize" to "20",
            ),
            community = true,
            force = force,
        ),
        eventType = 4,
    )

    suspend fun wikiTree(force: Boolean = false): List<WikiNode> = parseWikiTree(
        postObject(
            "/wiki/core/catalogue/config/getTree",
            mapOf("devcode" to ""),
            community = true,
            extra = mapOf("wiki_type" to "9"),
            force = force,
        ),
    )

    suspend fun wikiPage(catalogueId: String, force: Boolean = false): List<WikiEntryItem> = parseWikiPage(
        postObject(
            "/wiki/core/catalogue/item/getPage",
            mapOf("catalogueId" to catalogueId, "limit" to "1000"),
            community = true,
            extra = mapOf("wiki_type" to "9"),
            force = force,
        ),
    )

    suspend fun wikiEntry(entryId: String): WikiEntryDetail = parseWikiEntryDetail(
        postObject(
            "/wiki/core/catalogue/item/getEntryDetail",
            mapOf("id" to entryId),
            community = true,
            extra = mapOf("wiki_type" to "9"),
        ),
    )

    suspend fun onlineRoles(token: String): List<OnlineRoleView> =
        parseOnlineRoles(postArray("/aki/calculator/listRole", emptyMap(), token = token))

    suspend fun onlineWeapons(token: String): List<OnlineWeaponView> =
        parseOnlineWeapons(postArray("/aki/calculator/listWeapon", emptyMap(), token = token))

    suspend fun onlinePhantoms(token: String): List<OnlinePhantomView> =
        parseOnlinePhantoms(postArray("/aki/calculator/listPhantom", emptyMap(), token = token))

    suspend fun ownedRoles(token: String, role: Role, bat: String): List<OwnedRoleView> = parseOwnedRoles(
        postObject(
            "/aki/calculator/ownedRole/roleInfo",
            mapOf("serverId" to role.serverId, "roleId" to role.roleId),
            token = token,
            bat = bat,
        ),
    )

    suspend fun cultivateStatus(
        token: String,
        role: Role,
        bat: String,
        ids: List<String>,
    ): List<CultivateStatusView> = parseCultivateStatus(
        postArray(
            "/aki/calculator/roleCultivateStatus",
            mapOf("serverId" to role.serverId, "roleId" to role.roleId, "ids" to ids.joinToString(",")),
            token = token,
            bat = bat,
        ),
    )

    suspend fun batchRoleCost(
        token: String,
        role: Role,
        bat: String,
        content: JSONArray,
        force: Boolean = false,
    ): List<RoleCostView> = parseBatchRoleCost(
        postObject(
            "/aki/calculator/batchRoleCost",
            mapOf("serverId" to role.serverId, "roleId" to role.roleId, "content" to content.toString()),
            token = token,
            bat = bat,
            force = force,
        ),
    )

    suspend fun calculatorRefresh(token: String, role: Role, bat: String) {
        postObject(
            "/aki/calculator/refreshData",
            mapOf("serverId" to role.serverId, "roleId" to role.roleId),
            token = token,
            bat = bat,
        )
    }

    suspend fun resourcePeriods(token: String, role: Role, bat: String): PeriodListView =
        parsePeriodList(asObject(getAny("/aki/resource/period/list", token = token, bat = bat)))

    suspend fun resourceDetail(
        token: String,
        role: Role,
        bat: String,
        kind: String,
        period: Int,
    ): PeriodDetailView = parsePeriodDetail(
        postObject(
            "/aki/resource/$kind",
            mapOf("serverId" to role.serverId, "roleId" to role.roleId, "period" to period.toString()),
            token = token,
            bat = bat,
        ),
    )

    private fun asObject(data: Any?): JSONObject = data as? JSONObject ?: JSONObject()

    private fun challengeForm(role: Role): Map<String, String> = mapOf(
        "gameId" to role.gameId.toString(),
        "serverId" to role.serverId,
        "roleId" to role.roleId,
    )

    private fun parseRoles(arr: JSONArray?): List<ChallengeRoleRef> {
        if (arr == null) return emptyList()
        return buildList {
            for (i in 0 until arr.length()) {
                val item = arr.optJSONObject(i) ?: continue
                val roleId = item.optString("roleId")
                if (roleId.isBlank()) continue
                add(ChallengeRoleRef(roleId, item.optString("iconUrl").takeIf { it.isNotBlank() }))
            }
        }
    }

    private fun parseTower(data: JSONObject): TowerData {
        val difficulties = mutableListOf<TowerDifficulty>()
        val list = data.optJSONArray("difficultyList")
        if (list != null) {
            for (i in 0 until list.length()) {
                val d = list.optJSONObject(i) ?: continue
                difficulties.add(
                    TowerDifficulty(
                        difficulty = d.optInt("difficulty"),
                        name = d.optString("difficultyName", "难度 ${i + 1}"),
                        areas = parseTowerAreas(d.optJSONArray("towerAreaList")),
                    ),
                )
            }
        } else {
            val areas = data.optJSONArray("towerAreaList")
            if (areas != null) {
                difficulties.add(
                    TowerDifficulty(
                        data.optInt("difficulty"),
                        data.optString("difficultyName", "深渊"),
                        parseTowerAreas(areas),
                    ),
                )
            }
        }
        return TowerData(data.optBoolean("isUnlock", true), relativeMsToEpochSeconds(data.optLong("seasonEndTime")), difficulties)
    }

    private fun parseTowerAreas(arr: JSONArray?): List<TowerArea> {
        if (arr == null) return emptyList()
        return buildList {
            for (i in 0 until arr.length()) {
                val a = arr.optJSONObject(i) ?: continue
                val floors = mutableListOf<TowerFloor>()
                val floorArr = a.optJSONArray("floorList")
                if (floorArr != null) {
                    for (j in 0 until floorArr.length()) {
                        val f = floorArr.optJSONObject(j) ?: continue
                        floors.add(TowerFloor(f.optInt("floor", j + 1), f.optInt("star"), parseRoles(f.optJSONArray("roleList"))))
                    }
                }
                add(
                    TowerArea(
                        areaId = a.optInt("areaId"),
                        name = a.optString("areaName", "区域 ${i + 1}"),
                        star = a.optInt("star"),
                        maxStar = a.optInt("maxStar"),
                        floors = floors,
                    ),
                )
            }
        }
    }

    private fun parseSlash(data: JSONObject): SlashData {
        val difficulties = mutableListOf<SlashDifficulty>()
        val list = data.optJSONArray("difficultyList")
        if (list != null) {
            for (i in 0 until list.length()) {
                val d = list.optJSONObject(i) ?: continue
                val challenges = mutableListOf<SlashChallenge>()
                val cs = d.optJSONArray("challengeList")
                if (cs != null) {
                    for (j in 0 until cs.length()) {
                        val c = cs.optJSONObject(j) ?: continue
                        val halves = mutableListOf<SlashHalf>()
                        val hs = c.optJSONArray("halfList")
                        if (hs != null) {
                            for (k in 0 until hs.length()) {
                                val h = hs.optJSONObject(k) ?: continue
                                halves.add(
                                    SlashHalf(
                                        buffName = h.optString("buffName"),
                                        buffDesc = h.optString("buffDescription"),
                                        buffIcon = h.optString("buffIcon").takeIf { it.isNotBlank() },
                                        buffQuality = h.optInt("buffQuality"),
                                        score = h.optInt("score"),
                                        roles = parseRoles(h.optJSONArray("roleList")),
                                    ),
                                )
                            }
                        }
                        challenges.add(
                            SlashChallenge(
                                id = c.optInt("challengeId"),
                                name = c.optString("challengeName", "挑战 ${j + 1}"),
                                score = c.optInt("score"),
                                rank = c.optString("rank"),
                                halves = halves,
                            ),
                        )
                    }
                }
                difficulties.add(
                    SlashDifficulty(
                        difficulty = d.optInt("difficulty"),
                        name = d.optString("difficultyName", "难度 ${i + 1}"),
                        allScore = d.optInt("allScore"),
                        maxScore = d.optInt("maxScore"),
                        challenges = challenges,
                    ),
                )
            }
        }
        return SlashData(data.optBoolean("isUnlock", true), relativeMsToEpochSeconds(data.optLong("seasonEndTime")), difficulties)
    }

    /** tower/slash 的 seasonEndTime 是「剩余毫秒」；矩阵的 seasonEndTime 是绝对毫秒。 */
    private fun relativeMsToEpochSeconds(rawMs: Long): Long =
        if (rawMs > 0) (System.currentTimeMillis() + rawMs) / 1000 else 0L

    private fun matrixEndAt(data: JSONObject): Long {
        val seasonEnd = data.optLong("seasonEndTime")
        return when {
            seasonEnd > 1_000_000_000_000L -> seasonEnd / 1000
            seasonEnd > 0 -> relativeMsToEpochSeconds(seasonEnd)
            else -> relativeMsToEpochSeconds(data.optLong("endTime"))
        }
    }

    private fun parseMatrix(data: JSONObject): MatrixData {
        val modes = mutableListOf<MatrixMode>()
        val list = data.optJSONArray("modeDetails")
        if (list != null) {
            for (i in 0 until list.length()) {
                val m = list.optJSONObject(i) ?: continue
                val teams = mutableListOf<MatrixTeam>()
                val ts = m.optJSONArray("teams")
                if (ts != null) {
                    for (j in 0 until ts.length()) {
                        val t = ts.optJSONObject(j) ?: continue
                        val buffs = mutableListOf<MatrixBuff>()
                        val bs = t.optJSONArray("buffs")
                        if (bs != null) {
                            for (k in 0 until bs.length()) {
                                val b = bs.optJSONObject(k) ?: continue
                                buffs.add(
                                    MatrixBuff(
                                        b.optString("buffName"),
                                        b.optString("buffIcon").takeIf { it.isNotBlank() },
                                        b.optString("desc"),
                                    ),
                                )
                            }
                        }
                        teams.add(
                            MatrixTeam(
                                round = t.optInt("round"),
                                score = t.optInt("score"),
                                bossCount = t.optInt("bossCount"),
                                passBoss = t.optInt("passBoss"),
                                buffs = buffs,
                                roles = parseRoles(t.optJSONArray("roleList")),
                            ),
                        )
                    }
                }
                modes.add(
                    MatrixMode(
                        modeId = m.optInt("modeId"),
                        unlocked = m.optBoolean("isUnlock"),
                        hasRecord = m.optBoolean("hasRecord"),
                        rank = m.optInt("rank"),
                        score = m.optInt("score"),
                        bossCount = m.optInt("bossCount"),
                        passBoss = m.optInt("passBoss"),
                        round = m.optInt("round"),
                        teams = teams.sortedBy { it.round },
                    ),
                )
            }
        }
        return MatrixData(
            unlocked = data.optBoolean("isUnlock", true),
            endAt = matrixEndAt(data),
            reward = data.optInt("reward"),
            totalReward = data.optInt("totalReward"),
            modes = modes,
        )
    }

    private fun parseHologram(data: JSONObject): HologramData {
        val info = data.optJSONObject("challengeInfo")
        val areas = mutableListOf<HologramArea>()
        if (info != null) {
            val keys = info.keys()
            while (keys.hasNext()) {
                val key = keys.next()
                val arr = info.optJSONArray(key) ?: continue
                val challenges = mutableListOf<HologramChallenge>()
                var areaName: String? = null
                for (i in 0 until arr.length()) {
                    val c = arr.optJSONObject(i) ?: continue
                    if (areaName == null) areaName = c.optString("bossName").takeIf { it.isNotBlank() }
                    val roles = mutableListOf<Pair<String, Int>>()
                    val rs = c.optJSONArray("roles")
                    if (rs != null) {
                        for (j in 0 until rs.length()) {
                            val r = rs.optJSONObject(j) ?: continue
                            roles.add(r.optString("roleName") to r.optInt("roleLevel"))
                        }
                    }
                    challenges.add(
                        HologramChallenge(
                            id = c.optInt("challengeId"),
                            bossName = c.optString("bossName", "首领"),
                            bossIcon = c.optString("bossIconUrl").takeIf { it.isNotBlank() }
                                ?: c.optString("bossHeadIcon").takeIf { it.isNotBlank() },
                            bossLevel = c.optInt("bossLevel"),
                            difficulty = c.optInt("difficulty"),
                            // passTime 是秒，不是毫秒。
                            passTimeMs = c.optLong("passTime") * 1000,
                            roles = roles,
                        ),
                    )
                }
                if (challenges.isNotEmpty()) {
                    areas.add(HologramArea(areaName ?: "全息区域 $key", challenges))
                }
            }
        }
        return HologramData(
            open = data.optBoolean("open"),
            unlocked = data.optBoolean("isUnlock"),
            areas = areas,
        )
    }

    suspend fun roleSummaries(token: String, role: Role, bat: String): List<RoleSummary> {
        val data = postObject(
            "/aki/roleBox/akiBox/roleData",
            mapOf(
                "gameId" to role.gameId.toString(),
                "serverId" to role.serverId,
                "roleId" to role.roleId,
            ),
            token = token,
            bat = bat,
        )
        val array = data.optJSONArray("roleList") ?: JSONArray()
        return buildList {
            for (i in 0 until array.length()) {
                val item = array.optJSONObject(i) ?: continue
                add(
                    RoleSummary(
                        roleId = item.optString("roleId"),
                        name = item.optString("roleName", "未知角色"),
                        level = item.optInt("level"),
                        star = item.optInt("starLevel"),
                        attribute = item.optString("attributeName"),
                        weaponType = item.optString("weaponTypeName"),
                        chain = item.optInt("chainUnlockNum"),
                        icon = item.optString("roleIconUrl").takeIf { it.isNotBlank() },
                        isMainRole = item.optBoolean("isMainRole"),
                        skillLevel = item.optInt("totalSkillLevel"),
                    ),
                )
            }
        }
    }

    suspend fun roleDetail(token: String, role: Role, bat: String, charId: String): RoleDetail {
        val data = postObject(
            "/aki/roleBox/akiBox/getRoleDetail",
            mapOf(
                "gameId" to role.gameId.toString(),
                "serverId" to role.serverId,
                "roleId" to role.roleId,
                "channelId" to "19",
                "countryCode" to "1",
                "id" to charId,
            ),
            token = token,
            bat = bat,
        )
        val roleJson = data.optJSONObject("role") ?: JSONObject()

        val attributes = buildList {
            val arr = data.optJSONArray("roleAttributeList") ?: JSONArray()
            for (i in 0 until arr.length()) {
                val item = arr.optJSONObject(i) ?: continue
                val name = item.optString("attributeName")
                val value = item.optString("attributeValue")
                if (name.isNotBlank() && value.isNotBlank()) add(StatLine(name, value))
            }
        }

        val weapon = data.optJSONObject("weaponData")?.let { wd ->
            val w = wd.optJSONObject("weapon")
            if (w == null) null else WeaponInfo(
                name = w.optString("weaponName"),
                star = w.optInt("weaponStarLevel"),
                level = wd.optInt("level"),
                resonLevel = wd.optInt("resonLevel"),
                icon = w.optString("weaponIcon").takeIf { it.isNotBlank() },
                effect = w.optString("weaponEffectName").takeIf { it.isNotBlank() },
            )
        }

        val echoes = mutableListOf<EchoSlot?>()
        val phantomList = data.optJSONObject("phantomData")?.optJSONArray("equipPhantomList")
        if (phantomList != null) {
            for (i in 0 until 5) {
                val item = if (i < phantomList.length()) phantomList.optJSONObject(i) else null
                if (item == null) {
                    echoes.add(null)
                    continue
                }
                val prop = item.optJSONObject("phantomProp")
                val fetter = item.optJSONObject("fetterDetail")
                echoes.add(
                    EchoSlot(
                        name = prop?.optString("name") ?: "声骸",
                        cost = item.optInt("cost", prop?.optInt("cost") ?: 0),
                        quality = item.optInt("quality", prop?.optInt("quality") ?: 0),
                        level = item.optInt("level"),
                        icon = prop?.optString("iconUrl")?.takeIf { it.isNotBlank() },
                        sonata = fetter?.optString("name").orEmpty(),
                        sonataNum = fetter?.optInt("num") ?: 0,
                        mainStats = statArray(item.optJSONArray("mainProps")),
                        subStats = statArray(item.optJSONArray("subProps")),
                    ),
                )
            }
        }

        val chains = buildList {
            val arr = data.optJSONArray("chainList") ?: JSONArray()
            for (i in 0 until arr.length()) {
                val item = arr.optJSONObject(i) ?: continue
                add(
                    ChainInfo(
                        name = item.optString("name"),
                        order = item.optInt("order", i + 1),
                        desc = item.optString("description").replace(Regex("<[^>]+>"), ""),
                        icon = item.optString("iconUrl").takeIf { it.isNotBlank() },
                        unlocked = item.optBoolean("unlocked"),
                    ),
                )
            }
        }

        val skillMap = linkedMapOf<String, SkillInfo>()
        val skillArr = data.optJSONArray("skillList") ?: JSONArray()
        for (i in 0 until skillArr.length()) {
            val item = skillArr.optJSONObject(i) ?: continue
            val skill = item.optJSONObject("skill") ?: continue
            val type = skill.optString("type")
            val info = SkillInfo(
                type = type,
                name = skill.optString("name"),
                level = item.optInt("level"),
                icon = skill.optString("iconUrl").takeIf { it.isNotBlank() },
            )
            val old = skillMap[type]
            if (old == null || info.level > old.level) skillMap[type] = info
        }
        val order = listOf("常态攻击", "共鸣技能", "共鸣回路", "共鸣解放", "变奏技能", "延奏技能", "谐度破坏")
        val skills = skillMap.values.sortedBy { order.indexOf(it.type).let { i -> if (i < 0) 99 else i } }

        return RoleDetail(
            roleId = roleJson.optString("roleId", charId),
            name = roleJson.optString("roleName", "未知角色"),
            level = data.optInt("level"),
            star = roleJson.optInt("starLevel"),
            attribute = roleJson.optString("attributeName"),
            weaponType = roleJson.optString("weaponTypeName"),
            icon = roleJson.optString("rolePicUrl").takeIf { it.isNotBlank() }
                ?: roleJson.optString("roleIconUrl").takeIf { it.isNotBlank() },
            chainCount = chains.count { it.unlocked },
            attributes = attributes,
            weapon = weapon,
            echoes = echoes,
            chains = chains,
            skills = skills,
        )
    }

    private fun statArray(arr: JSONArray?): List<StatLine> {
        if (arr == null) return emptyList()
        return buildList {
            for (i in 0 until arr.length()) {
                val item = arr.optJSONObject(i) ?: continue
                val name = item.optString("attributeName")
                val value = item.optString("attributeValue")
                val valid = if (item.has("valid")) item.optBoolean("valid") else null
                if (name.isNotBlank()) add(StatLine(name, value, valid))
            }
        }
    }

    private suspend fun postObject(
        path: String,
        form: Map<String, String>,
        token: String? = null,
        bat: String? = null,
        community: Boolean = false,
        extra: Map<String, String> = emptyMap(),
        android: Boolean = false,
        force: Boolean = false,
    ): JSONObject {
        val spec = if (android) null else cacheSpecFor(path, form)
        if (!force) cachedObject(spec)?.let { return it }
        val data = try {
            postAny(path, form, token = token, bat = bat, community = community, extra = extra, android = android)
        } catch (e: KuroException) {
            // 强制刷新失败时仍回退到旧快照，用户看到的内容不被清空。
            if (!e.tokenExpired && !e.batExpired) fallbackObject(spec)?.let { return it }
            throw e
        }
        val obj = data as? JSONObject ?: throw KuroException(-3, "接口返回格式异常")
        storeObject(spec, obj)
        return obj
    }

    private suspend fun postArray(
        path: String,
        form: Map<String, String>,
        token: String? = null,
        bat: String? = null,
        community: Boolean = false,
        extra: Map<String, String> = emptyMap(),
    ): JSONArray {
        val spec = cacheSpecFor(path, form)
        cachedArray(spec)?.let { return it }
        val data = postAny(path, form, token = token, bat = bat, community = community, extra = extra)
        val array = data as? JSONArray ?: JSONArray()
        storeArray(spec, array)
        return array
    }

    private suspend fun postAny(
        path: String,
        form: Map<String, String>,
        token: String? = null,
        did: String = store.deviceId,
        bat: String? = null,
        community: Boolean = false,
        extra: Map<String, String> = emptyMap(),
        android: Boolean = false,
    ): Any? = withContext(Dispatchers.IO) {
        val body = FormBody.Builder().apply {
            form.forEach { (k, v) -> add(k, v) }
        }.build()
        val builder = Request.Builder().url(BASE + path).post(body)
        applyHeaders(builder, token, did, bat, community, extra, android, path = path)
        execute(builder.build(), path, token)
    }

    private suspend fun getAny(
        path: String,
        query: Map<String, String> = emptyMap(),
        token: String? = null,
        did: String = store.deviceId,
        bat: String? = null,
        community: Boolean = false,
        extra: Map<String, String> = emptyMap(),
    ): Any? = withContext(Dispatchers.IO) {
        val url = BASE + path + if (query.isEmpty()) {
            ""
        } else {
            "?" + query.entries.joinToString("&") { (k, v) ->
                java.net.URLEncoder.encode(k, "UTF-8") + "=" + java.net.URLEncoder.encode(v, "UTF-8")
            }
        }
        val spec = cacheSpecFor(path, query)
        cachedObject(spec)?.let { return@withContext it }
        val builder = Request.Builder().url(url).get()
        applyHeaders(builder, token, did, bat, community, extra)
        val result = try {
            execute(builder.build(), path, token)
        } catch (e: KuroException) {
            if (!e.tokenExpired && !e.batExpired) fallbackObject(spec)?.let { return@withContext it }
            throw e
        }
        if (result is JSONObject) storeObject(spec, result)
        result
    }

    private fun applyHeaders(
        builder: Request.Builder,
        token: String?,
        did: String,
        bat: String?,
        community: Boolean,
        extra: Map<String, String>,
        android: Boolean = false,
        path: String = "",
    ) {
        // 登录/极验实测只在 source=android + captcha_id 3f7e… 下通过，故其余接口统一 android 协议头。
        if (community) {
            builder
                .header("Content-Type", "application/x-www-form-urlencoded; charset=utf-8")
                .header("Accept", "application/json")
                .header("source", "h5")
                .header("version", KURO_VERSION)
                .header("User-Agent", WEB_USER_AGENT)
                .header("devCode", did)
                .header("Origin", "https://web-static.kurobbs.com")
                .header("did", did)
            if (!token.isNullOrBlank()) builder.header("token", token)
            if (bat != null) builder.header("b-at", bat)
            extra.forEach { (key, value) -> builder.header(key, value) }
            return
        }
        // 角色展示柜只认 did + b-at：带 token 头反而被判 code=10000「参数错误」。
        if (path.startsWith(SHOWCASE_PREFIX)) {
            builder
                .header("Content-Type", "application/x-www-form-urlencoded; charset=utf-8")
                .header("Accept", "application/json")
                .header("source", "ios")
                .header("version", KURO_VERSION)
                .header("User-Agent", IOS_USER_AGENT)
                .header("devCode", did)
                .header("did", did)
            if (!bat.isNullOrBlank()) builder.header("b-at", bat)
            extra.forEach { (key, value) -> builder.header(key, value) }
            return
        }
        builder
            .header("Content-Type", "application/x-www-form-urlencoded; charset=utf-8")
            .header("Accept", "application/json")
            .header("source", "android")
            .header("version", "2.2.0")
            .header("versionCode", "2200")
            .header("devCode", did)
            .header("distinct_id", did)
            .header("lang", "zh-Hans")
            .header("countryCode", "CN")
            .header("User-Agent", "KuroGameBox/2.2.0")
            .header("Origin", "https://web-static.kurobbs.com")
            .header("did", did)
        if (!token.isNullOrBlank()) builder.header("token", token)
        if (bat != null) builder.header("b-at", bat)
        extra.forEach { (key, value) -> builder.header(key, value) }
    }

    private fun execute(request: Request, path: String, token: String?): Any? {
        val response = try {
            client.newCall(request).execute()
        } catch (e: Exception) {
            record(path, 0, -1, "{\"error\":\"" + (e.message?.take(200) ?: "") + "\"}")
            throw KuroException(-1, "网络请求失败：${e.message ?: "未知错误"}")
        }

        return response.use { resp ->
            val text = resp.body?.string().orEmpty()
            val root = try {
                JSONObject(text)
            } catch (_: Exception) {
                record(path, resp.code, -2, text)
                throw KuroException(-2, "服务器返回了无法识别的内容（HTTP ${resp.code}）")
            }
            val code = root.optInt("code", -1)
            record(path, resp.code, code, text)
            if (code != 200 && code != 0) {
                throw KuroException(code, root.optString("msg", "请求失败（$code）"))
            }
            val data = root.opt("data") ?: return@use null
            if (data is String) {
                if (data.isBlank()) return@use null
                return@use try {
                    when {
                        data.startsWith("[") -> JSONArray(data)
                        else -> JSONObject(data)
                    }
                } catch (_: Exception) {
                    data
                }
            }
            data
        }
    }

    private fun record(path: String, status: Int, code: Int, payload: String) {
        val sink = rawSink ?: return
        runCatching { sink.record(path, status, code, payload) }
    }

    private companion object {
        const val BASE = "https://api.kurobbs.com"
        const val KURO_VERSION = "3.5.0"
        const val SHOWCASE_PREFIX = "/aki/roleBox/akiBox/"
        const val ENERGY_STEP_MS = 6 * 60 * 1000L

        val CACHE_POLICIES: Map<String, Pair<String, Long>> = mapOf(
            "/gamer/widget/game3/getData" to (CacheKeys.HOME_WIDGET to CacheKeys.TTL_MIN_10),
            "/aki/roleBox/akiBox/baseData" to (CacheKeys.HOME_BASE to CacheKeys.TTL_HOUR_1),
            "/aki/roleBox/akiBox/roleData" to (CacheKeys.ROLE_SUMMARIES to CacheKeys.TTL_HOUR_1),
            "/aki/roleBox/akiBox/getRoleDetail" to (CacheKeys.ROLE_DETAIL to CacheKeys.TTL_MIN_10),
            "/encourage/signIn/initSignInV2" to (CacheKeys.SIGN_INIT to CacheKeys.TTL_HOUR_6),
            "/aki/roleBox/akiBox/towerIndex" to (CacheKeys.TOWER to CacheKeys.TTL_MIN_30),
            "/aki/roleBox/akiBox/towerDataDetail" to (CacheKeys.TOWER to CacheKeys.TTL_MIN_30),
            "/aki/roleBox/akiBox/slashIndex" to (CacheKeys.SLASH to CacheKeys.TTL_MIN_30),
            "/aki/roleBox/akiBox/slashDetail" to (CacheKeys.SLASH to CacheKeys.TTL_MIN_30),
            "/aki/roleBox/akiBox/newTowerIndex" to (CacheKeys.MATRIX to CacheKeys.TTL_MIN_30),
            "/aki/roleBox/akiBox/newTowerDetail" to (CacheKeys.MATRIX to CacheKeys.TTL_MIN_30),
            "/aki/roleBox/akiBox/challengeDetails" to (CacheKeys.HOLOGRAM to CacheKeys.TTL_MIN_30),
            "/aki/roleBox/akiBox/exploreIndex" to (CacheKeys.HOME_EXPLORE to CacheKeys.TTL_HOUR_24),
            "/aki/roleBox/akiBox/calabashData" to (CacheKeys.HOME_CALABASH to CacheKeys.TTL_HOUR_24),
            "/aki/roleBox/akiBox/skinData" to (CacheKeys.HOME_SKIN to CacheKeys.TTL_HOUR_24),
            "/aki/roleBox/akiBox/motor" to (CacheKeys.HOME_MOTOR to CacheKeys.TTL_HOUR_24),
            "/aki/roleBox/akiBox/moreActivity" to (CacheKeys.HOME_ACTIVITY to CacheKeys.TTL_HOUR_12),
            "/user/mineV2" to (CacheKeys.MINE_V2 to CacheKeys.TTL_HOUR_24),
            "/encourage/three/getDataReview" to (CacheKeys.DATA_REVIEW to CacheKeys.TTL_HOUR_24),
            "/forum/companyEvent/findEventList" to (CacheKeys.NEWS_LIST to CacheKeys.TTL_HOUR_2),
            "/forum/getPostDetail" to (CacheKeys.NEWS_DETAIL to CacheKeys.TTL_FOREVER),
            "/forum/getMinePost" to (CacheKeys.NEWS_LIST to CacheKeys.TTL_HOUR_2),
            "/wiki/core/catalogue/config/getTree" to (CacheKeys.WIKI_TREE to CacheKeys.TTL_FOREVER),
            "/wiki/core/catalogue/item/getPage" to (CacheKeys.WIKI_PAGE to CacheKeys.TTL_FOREVER),
            "/wiki/core/catalogue/item/getEntryDetail" to (CacheKeys.WIKI_ENTRY to CacheKeys.TTL_FOREVER),
            "/aki/calculator/listRole" to (CacheKeys.LIST_ROLE to CacheKeys.TTL_FOREVER),
            "/aki/calculator/listWeapon" to (CacheKeys.LIST_WEAPON to CacheKeys.TTL_FOREVER),
            "/aki/calculator/listPhantom" to (CacheKeys.LIST_PHANTOM to CacheKeys.TTL_FOREVER),
            "/aki/calculator/ownedRole/roleInfo" to (CacheKeys.OWNED_ROLE to CacheKeys.TTL_HOUR_6),
            "/aki/calculator/roleCultivateStatus" to (CacheKeys.CULTIVATE_STATUS to CacheKeys.TTL_HOUR_6),
            "/aki/calculator/batchRoleCost" to (CacheKeys.BATCH_COST to CacheKeys.TTL_HOUR_1),
            "/aki/resource/period/list" to (CacheKeys.RESOURCE_PERIODS to CacheKeys.TTL_HOUR_6),
            "/aki/resource/month" to (CacheKeys.RESOURCE_DETAIL to CacheKeys.TTL_HOUR_6),
            "/aki/resource/week" to (CacheKeys.RESOURCE_DETAIL to CacheKeys.TTL_HOUR_6),
            "/aki/resource/version" to (CacheKeys.RESOURCE_DETAIL to CacheKeys.TTL_HOUR_6),
        )

        val IOS_USER_AGENT =
            "Mozilla/5.0 (iPhone; CPU iPhone OS 18_6 like Mac OS X) AppleWebKit/605.1.15 " +
                "(KHTML, like Gecko)  KuroGameBox/3.5.0"
        val WEB_USER_AGENT =
            "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 (KHTML, like Gecko) " +
                "Chrome/131.0.0.0 Safari/537.36"
    }
}
