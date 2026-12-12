package cn.local.waves.worker

import android.content.Context
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import cn.local.waves.core.Graph
import cn.local.waves.data.AuthState
import cn.local.waves.notify.Channels
import cn.local.waves.notify.Notifier

/**
 * 体力检查：读一次 widget，够阈值就提醒。
 * 由 [Workers] 按 energyFullAt 排一次性任务，触发时点即「预计回满」时刻。
 */
class EnergyWorker(context: Context, params: WorkerParameters) : CoroutineWorker(context, params) {

    override suspend fun doWork(): Result {
        val state = Graph.auth.state.value as? AuthState.LoggedIn ?: return Result.success()
        return try {
            val daily = Graph.auth.withBat { bat ->
                Graph.kuro.widget(state.session.token, state.current, bat)
            }
            val full = daily.energyCur >= daily.energyTotal
            val remainMin = ((daily.energyFullAt * 1000 - System.currentTimeMillis()) / 60_000)
                .coerceAtLeast(0)
            Notifier.notify(
                applicationContext,
                Channels.ENERGY,
                NOTIF_ID,
                if (full) "体力已回满" else "体力即将回满",
                "${daily.energyCur} / ${daily.energyTotal}" +
                    if (!full && remainMin > 0) " · 约 $remainMin 分钟后" else "",
            )
            Result.success()
        } catch (_: Exception) {
            if (runAttemptCount < 1) Result.retry() else Result.failure()
        }
    }

    companion object {
        const val UNIQUE = "waves_energy"
        const val NOTIF_ID = 1003
    }
}
