package cn.local.waves.ui.common

import java.util.concurrent.TimeUnit

fun countdownText(targetSeconds: Long, nowMillis: Long): String {
    if (targetSeconds <= 0L) return "—"
    val remain = targetSeconds * 1000 - nowMillis
    if (remain <= 0) return "已结束"
    val total = remain / 1000
    val h = total / 3600
    val m = total % 3600 / 60
    val s = total % 60
    return if (h > 0) "%d:%02d:%02d".format(h, m, s) else "%02d:%02d".format(m, s)
}

fun remainingText(targetSeconds: Long, nowMillis: Long = System.currentTimeMillis()): String {
    if (targetSeconds <= 0L) return "—"
    val remain = targetSeconds * 1000 - nowMillis
    if (remain <= 0) return "已结束"
    val days = TimeUnit.MILLISECONDS.toDays(remain)
    val hours = TimeUnit.MILLISECONDS.toHours(remain) % 24
    return if (days > 0) "${days}天${hours}小时" else "${hours}小时"
}

fun formatDuration(ms: Long): String {
    if (ms <= 0) return "—"
    val total = ms / 1000
    return "%d:%02d".format(total / 60, total % 60)
}
