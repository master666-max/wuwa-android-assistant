package cn.local.waves.ui.common

import android.content.Context
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.graphics.layer.GraphicsLayer
import androidx.compose.ui.graphics.layer.drawLayer
import androidx.compose.ui.graphics.rememberGraphicsLayer
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.toIntSize
import cn.local.waves.core.Share
import java.io.File
import java.io.FileOutputStream
import android.graphics.Bitmap

/**
 * 原生页面截图分享：把包住的 Composable 录进一个 [GraphicsLayer]，需要时导出 PNG 走 FileProvider。
 *
 * 用法：
 *   val capture = rememberCapture()
 *   Column(Modifier.then(capture.modifier)) { ... }
 *   Button(onClick = { scope.launch { capture.share(context, "panel") } })
 */
class CaptureController internal constructor(private val layer: GraphicsLayer) {

    /** 套在要截取的容器上；正常渲染 + 同时录制到 layer。 */
    val modifier: Modifier = Modifier.drawWithContent {
        layer.record(Density(density, fontScale), layoutDirection, size.toIntSize()) {
            this@drawWithContent.drawContent()
        }
        drawLayer(layer)
    }

    /** 录当前节点为 PNG 写入 cache/share，返回文件；失败返回 null。 */
    suspend fun savePng(context: Context, name: String): File? = runCatching {
        val image: ImageBitmap = layer.toImageBitmap()
        val bitmap: Bitmap = image.asAndroidBitmap()
        val scaled = capWidth(bitmap, MAX_WIDTH)
        val file = File(Share.shareDir(context), "${name.sanitize()}_${System.currentTimeMillis()}.png")
        FileOutputStream(file).use { scaled.compress(Bitmap.CompressFormat.PNG, 100, it) }
        if (scaled !== bitmap) scaled.recycle()
        bitmap.recycle()
        file
    }.getOrNull()

    /** 截图并拉起系统分享面板。 */
    suspend fun share(context: Context, name: String): Boolean {
        val file = savePng(context, name) ?: return false
        Share.shareImage(context, file)
        return true
    }

    private fun capWidth(bmp: Bitmap, maxW: Int): Bitmap =
        if (bmp.width <= maxW) bmp else Bitmap.createScaledBitmap(bmp, maxW, (bmp.height * maxW.toFloat() / bmp.width).toInt(), true)

    private fun String.sanitize(): String = replace(Regex("[^A-Za-z0-9_\\u4e00-\\u9fa5]"), "_")

    private companion object {
        const val MAX_WIDTH = 1080
    }
}

@Composable
fun rememberCapture(): CaptureController {
    val layer = rememberGraphicsLayer()
    return remember(layer) { CaptureController(layer) }
}
