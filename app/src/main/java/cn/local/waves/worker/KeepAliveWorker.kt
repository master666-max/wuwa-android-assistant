package cn.local.waves.worker

import android.content.Context
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import cn.local.waves.core.Graph
import cn.local.waves.data.AuthState
import cn.local.waves.data.KuroException
import cn.local.waves.notify.Channels
import cn.local.waves.notify.Notifier

/**
 * 探活：周期性（约 72h）打一个轻量接口确认 token 是否还有效。
 * 失效就登出并提醒，避免用户到用时才发现登录掉了。
 */
class KeepAliveWorker(context: Context, params: WorkerParameters) : CoroutineWorker(context, params) {

    override suspend fun doWork(): Result {
        val state = Graph.auth.state.value as? AuthState.LoggedIn ?: return Result.success()
        return try {
            Graph.auth.withBat { bat -> Graph.kuro.baseInfo(state.session.token, state.current, bat) }
            Result.success()
        } catch (e: KuroException) {
            if (e.tokenExpired) {
                Graph.auth.logout()
                Notifier.notify(applicationContext, Channels.ACCOUNT, NOTIF_ID, "登录已失效", "后台探活发现 token 过期，请重新登录")
            }
            Result.success()
        } catch (_: Exception) {
            Result.failure()
        }
    }

    companion object {
        const val UNIQUE = "waves_keepalive"
        const val NOTIF_ID = 1002
    }
}
