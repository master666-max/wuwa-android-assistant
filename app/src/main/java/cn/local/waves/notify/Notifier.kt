package cn.local.waves.notify

import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.getSystemService
import cn.local.waves.MainActivity
import cn.local.waves.R

/** 统一发通知的小封装，渠道由 [Channels] 建好。 */
object Notifier {

    fun notify(context: Context, channelId: String, id: Int, title: String, body: String) {
        Channels.ensure(context)
        val intent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val pending = PendingIntent.getActivity(
            context,
            id,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
        val builder = NotificationCompat.Builder(context, channelId)
            .setSmallIcon(R.mipmap.ic_launcher)
            .setContentTitle(title)
            .setContentText(body)
            .setStyle(NotificationCompat.BigTextStyle().bigText(body))
            .setContentIntent(pending)
            .setAutoCancel(true)

        val manager = NotificationManagerCompat.from(context)
        if (!manager.areNotificationsEnabled()) return
        // POST_NOTIFICATIONS 未授予时这里会抛 SecurityException，后台任务不应因此崩溃
        runCatching { manager.notify(id, builder.build()) }
    }

    fun cancelAll(context: Context) = NotificationManagerCompat.from(context).cancelAll()
}
