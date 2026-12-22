package cn.local.waves.core

import android.content.Context
import cn.local.waves.data.AuthRepository
import cn.local.waves.data.CacheStore
import cn.local.waves.data.GachaApi
import cn.local.waves.data.GachaStore
import cn.local.waves.data.KuroClient
import cn.local.waves.data.RawStore
import cn.local.waves.data.RoleWeightApi
import cn.local.waves.data.RoleWeaponStore
import cn.local.waves.data.ScoreEchoApi
import cn.local.waves.data.SecureStore
import cn.local.waves.data.SettingsStore
import cn.local.waves.data.WavesApi
import cn.local.waves.engine.RoleWeightStore
import cn.local.waves.engine.WeightStore

object Graph {
    lateinit var store: SecureStore
        private set
    lateinit var kuro: KuroClient
        private set
    lateinit var auth: AuthRepository
        private set
    lateinit var gachaApi: GachaApi
        private set
    lateinit var gachaStore: GachaStore
        private set
    lateinit var cache: CacheStore
        private set
    lateinit var settings: SettingsStore
        private set
    lateinit var raw: RawStore
        private set
    lateinit var roleWeapons: RoleWeaponStore
        private set
    lateinit var weights: WeightStore
        private set
    lateinit var roleWeights: RoleWeightStore
        private set
    lateinit var roleWeightApi: RoleWeightApi
        private set
    lateinit var waves: WavesApi
        private set
    lateinit var scoreEcho: ScoreEchoApi
        private set

    lateinit var appContext: Context
        private set

    @Volatile
    private var initialized = false

    fun init(context: Context) {
        if (initialized) return
        synchronized(this) {
            if (initialized) return
            initLocked(context)
            initialized = true
        }
    }

    private fun initLocked(context: Context) {
        appContext = context.applicationContext
        store = SecureStore(appContext)
        kuro = KuroClient(store)
        auth = AuthRepository(kuro, store)
        gachaApi = GachaApi()
        gachaStore = GachaStore(appContext)
        cache = CacheStore(appContext)
        settings = SettingsStore(appContext)
        raw = RawStore(cache)
        roleWeapons = RoleWeaponStore(cache)
        weights = WeightStore(appContext)
        roleWeights = RoleWeightStore(appContext)
        roleWeightApi = RoleWeightApi()
        waves = WavesApi(raw)
        scoreEcho = ScoreEchoApi(raw)
        kuro.rawSink = raw
        kuro.cache = cache
    }
}
