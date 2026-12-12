package cn.local.waves.worker

import android.content.Context
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.ExistingWorkPolicy
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.workDataOf
import cn.local.waves.data.Settings
import java.time.Duration
import java.time.LocalTime
import java.time.ZoneId
import java.util.concurrent.TimeUnit

/**
 * 后台任务的统一入口。所有排期先读 [Settings] 开关，关掉的直接取消。
 *
 * 周期任务用 [ExistingPeriodicWorkPolicy.KEEP]，避免每次进 App 把用户的既有排期打乱；
 * 体力是「预计回满」的一次性提醒，用 [ExistingWorkPolicy.REPLACE]（新值覆盖旧排期）。
 */
object Workers {

    private val zone = ZoneId.of("Asia/Shanghai")
    private val signInTime = LocalTime.of(8, 5)

    /** 依据设置开/关四类后台任务。 */
    fun sync(context: Context, settings: Settings) {
        val wm = WorkManager.getInstance(context)

        if (settings.bgSignIn) {
            PeriodicWorkRequestBuilder<SignInWorker>(1, TimeUnit.DAYS)
                .setInitialDelay(nextSignInDelayMillis(System.currentTimeMillis()), TimeUnit.MILLISECONDS)
                .build()
                .let { wm.enqueueUniquePeriodicWork(SignInWorker.UNIQUE, ExistingPeriodicWorkPolicy.KEEP, it) }
        } else {
            wm.cancelUniqueWork(SignInWorker.UNIQUE)
        }

        if (settings.bgKeepAlive) {
            PeriodicWorkRequestBuilder<KeepAliveWorker>(72, TimeUnit.HOURS)
                .build()
                .let { wm.enqueueUniquePeriodicWork(KeepAliveWorker.UNIQUE, ExistingPeriodicWorkPolicy.KEEP, it) }
            PeriodicWorkRequestBuilder<SeasonWorker>(1, TimeUnit.DAYS)
                .build()
                .let { wm.enqueueUniquePeriodicWork(SeasonWorker.UNIQUE, ExistingPeriodicWorkPolicy.KEEP, it) }
        } else {
            wm.cancelUniqueWork(KeepAliveWorker.UNIQUE)
            wm.cancelUniqueWork(SeasonWorker.UNIQUE)
        }

        if (!settings.bgEnergy) wm.cancelUniqueWork(EnergyWorker.UNIQUE)
    }

    /** 体力回满提醒：按 energyFullAt 排一次性；energyFullAt 已过则不排。 */
    fun scheduleEnergy(context: Context, settings: Settings, energyFullAtMs: Long) {
        val wm = WorkManager.getInstance(context)
        if (!settings.bgEnergy || energyFullAtMs <= System.currentTimeMillis()) {
            wm.cancelUniqueWork(EnergyWorker.UNIQUE)
            return
        }
        val delay = energyFullAtMs - System.currentTimeMillis()
        OneTimeWorkRequestBuilder<EnergyWorker>()
            .setInputData(workDataOf(EnergyWorker.KEY_THRESHOLD to settings.energyThresholdMin))
            .setInitialDelay(delay, TimeUnit.MILLISECONDS)
            .build()
            .let { wm.enqueueUniqueWork(EnergyWorker.UNIQUE, ExistingWorkPolicy.REPLACE, it) }
    }

    fun cancelAll(context: Context) {
        WorkManager.getInstance(context).cancelAllWork()
    }

    /** 下一次 08:05（Asia/Shanghai）距 [nowMs] 的毫秒数。纯函数，供单测。 */
    fun nextSignInDelayMillis(nowMs: Long): Long {
        val now = java.time.Instant.ofEpochMilli(nowMs).atZone(zone)
        val today = now.toLocalDate()
        val next = today.atTime(signInTime).atZone(zone)
        val target = if (next.isAfter(now)) next else today.plusDays(1).atTime(signInTime).atZone(zone)
        return Duration.between(now, target).toMillis().coerceAtLeast(0)
    }
}
