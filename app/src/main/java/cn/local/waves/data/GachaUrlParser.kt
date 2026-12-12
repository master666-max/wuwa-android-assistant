package cn.local.waves.data

object GachaUrlParser {

    private val PARAM_REGEX = Regex("""([A-Za-z_][A-Za-z0-9_]*)=([^&\s"'\]]+)""")
    private val BARE_RECORD = Regex("""^[A-Za-z0-9]{16,64}$""")
    private const val MARK = "#/record?"

    private val BY_FIRST_DIGIT = mapOf(
        '1' to "76402e5b20be2c39f095a152090afddc",
        '5' to "591d6af3a3090d8ea00d8f86cf6d7501",
        '6' to "6eb2a235b30d05efd77bedb5cf60999e",
        '7' to "86d52186155b148b5c138ceb41be9650",
        '8' to "919752ae5ea09c1ced910dd668a63ffb",
        '9' to "10cd7254d57e58ae560b15d51e34b4c8",
    )

    val FALLBACK_SERVERS = listOf(
        "919752ae5ea09c1ced910dd668a63ffb",
        "591d6af3a3090d8ea00d8f86cf6d7501",
        "6eb2a235b30d05efd77bedb5cf60999e",
        "86d52186155b148b5c138ceb41be9650",
        "10cd7254d57e58ae560b15d51e34b4c8",
        "76402e5b20be2c39f095a152090afddc",
    )

    fun serverIdFor(playerId: String): String? =
        playerId.trim().firstOrNull()?.let { BY_FIRST_DIGIT[it] }

    fun isGlobal(params: GachaParams): Boolean = when (val area = params.serverArea?.lowercase()) {
        null, "" -> !params.playerId.startsWith("1")
        "global" -> true
        else -> false
    }

    fun parse(raw: String, fallbackPlayerId: String? = null): GachaParams? {
        val text = unescape(raw.trim())
        val query = extractQuery(text) ?: return null
        val map = PARAM_REGEX.findAll(query).associate { it.groupValues[1] to it.groupValues[2] }

        val playerId = map["player_id"]?.takeIf { it.isNotBlank() }
            ?: fallbackPlayerId?.takeIf { it.isNotBlank() }
            ?: return null
        // UI 允许直接粘贴 32 位 record_id，此时用当前角色 UID 兜底 player_id。
        val directRecordId = text.takeIf { BARE_RECORD.matches(it) }
        val recordId = map["record_id"]?.takeIf { it.isNotBlank() }
            ?: directRecordId
            ?: return null

        return GachaParams(
            playerId = playerId,
            recordId = recordId,
            cardPoolId = map["resources_id"].orEmpty(),
            serverId = map["svr_id"]?.takeIf { it.isNotBlank() }
                ?: serverIdFor(playerId).orEmpty(),
            languageCode = map["lang"]?.takeIf { it.isNotBlank() } ?: "zh-Hans",
            serverArea = map["svr_area"],
        )
    }

    private fun extractQuery(text: String): String? {
        val index = text.indexOf(MARK)
        if (index >= 0) {
            val after = text.substring(index + MARK.length)
            return after.substringBefore('"').substringBefore('\'').trim()
        }
        return text.substringAfter('?', text).trim()
    }

    private fun unescape(s: String): String =
        Regex("""\\u([0-9A-Fa-f]{4})""").replace(s) { m ->
            m.groupValues[1].toInt(16).toChar().toString()
        }
}
