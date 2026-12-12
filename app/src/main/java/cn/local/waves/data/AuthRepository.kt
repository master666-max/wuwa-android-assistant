package cn.local.waves.data

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

sealed interface AuthState {
    data object Loading : AuthState
    data class LoggedOut(val message: String? = null) : AuthState
    data class LoggedIn(
        val session: SecureStore.Session,
        val roles: List<Role>,
        val current: Role,
    ) : AuthState
}

class AuthRepository(
    private val kuro: KuroClient,
    private val store: SecureStore,
) {
    private val _state = MutableStateFlow<AuthState>(AuthState.Loading)
    val state: StateFlow<AuthState> = _state.asStateFlow()

    private val batMutex = Mutex()

    fun currentOrThrow(): AuthState.LoggedIn =
        _state.value as? AuthState.LoggedIn ?: throw KuroException(220, "请先登录")

    suspend fun <T> withBat(block: suspend (String) -> T): T {
        val current = currentOrThrow()
        var bat = ensureBat()
        return try {
            block(bat)
        } catch (e: KuroException) {
            if (!e.batExpired) throw e
            bat = refreshBat(force = true)
            block(bat)
        }
    }

    suspend fun restore() {
        val saved = store.load()
        if (saved == null) {
            _state.value = AuthState.LoggedOut()
            return
        }
        try {
            val roles = kuro.roles(saved.token)
            enter(saved, roles)
        } catch (e: KuroException) {
            if (e.tokenExpired) {
                store.clear()
                _state.value = AuthState.LoggedOut("登录已过期，请重新登录")
            } else {
                _state.value = AuthState.LoggedOut("读取账号失败：${e.message}")
            }
        } catch (e: Exception) {
            _state.value = AuthState.LoggedOut("网络不可用：${e.message}")
        }
    }

    suspend fun login(mobile: String, code: String) {
        val token = kuro.login(mobile, code)
        val roles = kuro.roles(token)
        if (roles.isEmpty()) throw KuroException(-3, "该账号下没有鸣潮角色")
        enter(SecureStore.Session(token, "库街区账号", "", "", ""), roles)
    }

    suspend fun importToken(token: String) {
        val clean = token.trim()
        if (clean.isEmpty()) throw KuroException(-3, "请粘贴 token")
        val roles = kuro.roles(clean)
        if (roles.isEmpty()) throw KuroException(-3, "token 无效或账号下没有鸣潮角色")
        enter(SecureStore.Session(clean, "导入账号", "", "", ""), roles)
    }

    suspend fun selectRole(role: Role) {
        val current = _state.value as? AuthState.LoggedIn ?: return
        val session = current.session.copy(
            roleId = role.roleId,
            serverId = role.serverId,
            bat = "",
        )
        store.save(session)
        _state.value = current.copy(session = session, current = role)
    }

    suspend fun ensureBat(): String {
        val current = currentOrThrow()
        if (current.session.bat.isNotBlank()) return current.session.bat
        return refreshBat()
    }

    suspend fun refreshBat(force: Boolean = false): String = batMutex.withLock {
        val current = currentOrThrow()
        if (!force && current.session.bat.isNotBlank()) return@withLock current.session.bat
        val bat = kuro.requestToken(current.session.token, current.current)
        val session = current.session.copy(bat = bat)
        store.save(session)
        _state.value = current.copy(session = session)
        bat
    }

    fun logout() {
        store.clear()
        _state.value = AuthState.LoggedOut()
    }

    private fun enter(base: SecureStore.Session, roles: List<Role>) {
        if (roles.isEmpty()) throw KuroException(-3, "该账号下没有鸣潮角色")
        val role = roles.firstOrNull { it.roleId == base.roleId } ?: roles.first()
        val session = base.copy(
            roleId = role.roleId,
            serverId = role.serverId,
            bat = if (role.roleId == base.roleId) base.bat else "",
        )
        store.save(session)
        _state.value = AuthState.LoggedIn(session, roles, role)
    }
}
