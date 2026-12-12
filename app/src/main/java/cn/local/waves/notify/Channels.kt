package cn.local.waves.notify

import android.app.NotificationChannel
import android.app.NotificationManager
import android.content.Context
import android.os.Build
import androidx.core.content.getSystemService

/** 四个后台通知渠道，一次性建好。 */
object Channels {
    const val SIGN_IN = "sign_in"
    const val ENERGY = "energy"
    const val ACCOUNT = "account"
    const val CARD = "card"

    fun ensure(context: Context) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return
        val manager = context.getSystemService<NotificationManager>() ?: return
        val specs = listOf(
            SIGN_IN to "签到提醒",
            ENERGY to "体力提醒",
            ACCOUNT to "账号与数据",
            CARD to "卡片与结果",
        )
        specs.forEach { (id, name) ->
            if (manager.getNotificationChannel(id) == null) {
                val channel = NotificationChannel(id, name, NotificationManager.IMPORTANCE_DEFAULT)
                manager.createNotificationChannel(channel)
            }
        }
    }
}
