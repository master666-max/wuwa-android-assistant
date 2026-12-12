package cn.local.waves.worker

import android.content.Context
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import cn.local.waves.core.Graph
import cn.local.waves.data.AuthState
import cn.local.waves.data.KuroException
import cn.local.waves.notify.Channels
import cn.local.waves.notify.Notifier
import java.time.LocalDate
import java.time.ZoneId

/** 每日签到：对齐 08:05 之后触发；未登录直接跳过，token 失效则登出并提示。 */
class SignInWorker(context: Context, params: WorkerParameters) : CoroutineWorker(context, params) {

    override suspend fun doWork(): Result {
        val state = Graph.auth.state.value as? AuthState.LoggedIn ?: return Result.success()
        val zone = ZoneId.of("Asia/Shanghai")
        val month = "%02d".format(LocalDate.now(zone).monthValue)
        return try {
            Graph.auth.withBat { bat ->
                Graph.kuro.signIn(state.session.token, state.current, bat, month)
            }
            Notifier.notify(applicationContext, Channels.SIGN_IN, NOTIF_SIGN_IN, "签到完成", "本期已自动签到")
            Result.success()
        } catch (e: KuroException) {
            if (e.tokenExpired) {
                Graph.auth.logout()
                Notifier.notify(applicationContext, Channels.ACCOUNT, NOTIF_ACCOUNT, "登录已失效", "请重新登录：${e.message}")
                Result.success()
            } else {
                if (runAttemptCount < 2) Result.retry() else Result.failure()
            }
        } catch (_: Exception) {
            if (runAttemptCount < 2) Result.retry() else Result.failure()
        }
    }

    companion object {
        const val UNIQUE = "waves_sign_in"
        const val NOTIF_SIGN_IN = 1001
        const val NOTIF_ACCOUNT = 1002
    }
}
