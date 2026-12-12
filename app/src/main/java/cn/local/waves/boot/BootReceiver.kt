package cn.local.waves.boot

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import cn.local.waves.core.Graph
import cn.local.waves.worker.Workers
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

/**
 * 开机后只做一件事：按已保存的开关把后台任务补排回去（WorkManager 重启后周期任务其实会保留，
 * 这里兜底 ROM 清任务的情况）。不做任何网络请求、不弹界面。
 */
class BootReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action != Intent.ACTION_BOOT_COMPLETED) return
        val pending = goAsync()
        CoroutineScope(SupervisorJob() + Dispatchers.Default).launch {
            try {
                Graph.init(context.applicationContext)
                val settings = Graph.settings.settings.first()
                Workers.sync(context.applicationContext, settings)
            } finally {
                pending.finish()
            }
        }
    }
}
