package cn.local.waves.worker

import android.content.Context
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import cn.local.waves.core.Graph
import cn.local.waves.data.AuthState
import cn.local.waves.notify.Channels
import cn.local.waves.notify.Notifier
import java.util.concurrent.TimeUnit

/**
 * 赛季提醒：读深塔 endAt，在 T-7 / T-1 各提醒一次（按天去重，靠 WorkManager 周期触发即可）。
 */
class SeasonWorker(context: Context, params: WorkerParameters) : CoroutineWorker(context, params) {

    override suspend fun doWork(): Result {
        val state = Graph.auth.state.value as? AuthState.LoggedIn ?: return Result.success()
        return try {
            val tower = Graph.auth.withBat { bat -> Graph.kuro.tower(state.session.token, state.current, bat) }
            if (!tower.unlocked || tower.endAt <= 0) return Result.success()
            val daysLeft = TimeUnit.MILLISECONDS.toDays(tower.endAt - System.currentTimeMillis())
            when {
                daysLeft in 1..1 -> Notifier.notify(applicationContext, Channels.ACCOUNT, NOTIF_ID, "深塔即将结束", "还剩约 1 天，记得清层")
                daysLeft in 6..7 -> Notifier.notify(applicationContext, Channels.ACCOUNT, NOTIF_ID, "深塔进入最后一周", "还剩约 $daysLeft 天")
            }
            Result.success()
        } catch (_: Exception) {
            Result.failure()
        }
    }

    companion object {
        const val UNIQUE = "waves_season"
        const val NOTIF_ID = 1004
    }
}
