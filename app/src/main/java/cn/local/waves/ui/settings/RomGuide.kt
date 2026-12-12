package cn.local.waves.ui.settings

import android.Manifest
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.provider.Settings as AndroidSettings
import androidx.core.content.ContextCompat
import android.content.pm.PackageManager

/**
 * 按厂商给「自启动 / 省电策略」引导。ROM 千差万别，这里只给已知入口 + 通用兜底，
 * 每个 Intent 都 try/catch，跳不动就退回应用详情页。
 */
object RomGuide {

    data class Step(val title: String, val desc: String)

    fun steps(): List<Step> {
        val maker = Build.MANUFACTURER.lowercase()
        val base = listOf(
            Step("关闭电池优化", "设置 → 应用 → 鸣潮助手 → 电池 → 无限制"),
            Step("允许自启动", "手机管家 / 安全中心 → 自启动管理 → 允许鸣潮助手"),
        )
        val extra = when {
            "xiaomi" in maker || "redmi" in maker -> listOf(Step("MIUI 后台", "应用信息 → 省电策略 → 无限制；锁定后台"))
            "huawei" in maker || "honor" in maker -> listOf(Step("华为/荣耀", "手机管家 → 启动管理 → 手动管理，全开"))
            "oppo" in maker || "realme" in maker || "oneplus" in maker -> listOf(Step("OPPO 系", "设置 → 应用 → 允许自动启动 + 关闭智能省电"))
            "vivo" in maker -> listOf(Step("vivo", "i管家 → 应用管理 → 允许后台高耗电"))
            else -> emptyList()
        }
        return base + extra
    }

    fun openBatterySettings(context: Context) = runCatching {
        context.startActivity(Intent(AndroidSettings.ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
    }.recoverCatching {
        openAppDetails(context)
    }

    fun openAppDetails(context: Context) = runCatching {
        val intent = Intent(AndroidSettings.ACTION_APPLICATION_DETAILS_SETTINGS)
            .setData(Uri.fromParts("package", context.packageName, null))
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        context.startActivity(intent)
    }

    fun hasNotificationPermission(context: Context): Boolean =
        Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU ||
            ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED
}
