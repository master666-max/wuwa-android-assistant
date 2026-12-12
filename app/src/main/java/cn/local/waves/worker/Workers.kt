package cn.local.waves.worker

import android.content.Context
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.ExistingWorkPolicy
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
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

        if (!settings.bgEnergy) {
            wm.cancelUniqueWork(EnergyWorker.UNIQUE)
            context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
                .edit().remove(KEY_ENERGY_FULL_AT).apply()
        }
    }

    /** 体力回满提醒：按 energyFullAt 排一次性；同一个回满时刻只排一次，避免反复进首页重复提醒。 */
    fun scheduleEnergy(context: Context, settings: Settings, energyFullAtMs: Long) {
        val wm = WorkManager.getInstance(context)
        val prefs = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        if (!settings.bgEnergy || energyFullAtMs <= System.currentTimeMillis()) {
            wm.cancelUniqueWork(EnergyWorker.UNIQUE)
            prefs.edit().remove(KEY_ENERGY_FULL_AT).apply()
            return
        }
        if (prefs.getLong(KEY_ENERGY_FULL_AT, 0L) == energyFullAtMs) return
        prefs.edit().putLong(KEY_ENERGY_FULL_AT, energyFullAtMs).apply()

        // 「回满前 N 分钟」提醒：在回满时刻提前 energyThresholdMin 触发。
        val leadMs = settings.energyThresholdMin.coerceAtLeast(0) * 60_000L
        val delay = (energyFullAtMs - leadMs - System.currentTimeMillis()).coerceAtLeast(0)
        OneTimeWorkRequestBuilder<EnergyWorker>()
            .setInitialDelay(delay, TimeUnit.MILLISECONDS)
            .build()
            .let { wm.enqueueUniqueWork(EnergyWorker.UNIQUE, ExistingWorkPolicy.REPLACE, it) }
    }

    fun cancelAll(context: Context) {
        WorkManager.getInstance(context).cancelAllWork()
    }

    private const val PREFS = "waves_workers"
    private const val KEY_ENERGY_FULL_AT = "energy_full_at"

    /** 下一次 08:05（Asia/Shanghai）距 [nowMs] 的毫秒数。纯函数，供单测。 */
    fun nextSignInDelayMillis(nowMs: Long): Long {
        val now = java.time.Instant.ofEpochMilli(nowMs).atZone(zone)
        val today = now.toLocalDate()
        val next = today.atTime(signInTime).atZone(zone)
        val target = if (next.isAfter(now)) next else today.plusDays(1).atTime(signInTime).atZone(zone)
        return Duration.between(now, target).toMillis().coerceAtLeast(0)
    }
}
