package cn.local.waves.ui.common

fun maskTail(value: String, keep: Int = 4): String {
    if (value.isBlank()) return "—"
    if (value.length <= keep) return value
    return "…" + value.takeLast(keep)
}

fun maskMiddle(value: String, head: Int = 3, tail: Int = 4): String {
    if (value.isBlank()) return "—"
    if (value.length <= head + tail) return value
    return value.take(head) + "…" + value.takeLast(tail)
}
