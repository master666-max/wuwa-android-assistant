package cn.local.waves.data

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Matrix
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import java.io.ByteArrayOutputStream

/**
 * 识图评分用的图片压缩：长边 ≤ [MAX_EDGE]，JPEG 质量阶梯降到 ≤ [MAX_BYTES]。
 *
 * scoreecho 的二次开发约束（README）：单图 ≤1MB、速率 ≤10fps。这里用进程内 [Mutex] +
 * 最小间隔把请求串行化并限速，避免连点把第三方打到限流。
 */
object ImageCompress {
    const val MAX_EDGE = 1600
    const val MAX_BYTES = 1_000_000
    private val MIN_INTERVAL_MS = 5_000L

    private val mutex = Mutex()
    private var lastAt = 0L

    /** 把任意来源的字节压成合规 JPEG，返回 (bytes, width, height)。 */
    suspend fun compress(source: ByteArray): Result = withContext(Dispatchers.IO) {
        var bitmap = decodeScaled(source)
        try {
            var quality = 90
            var bytes = encodeJpeg(bitmap, quality)
            while (bytes.size > MAX_BYTES && quality > 40) {
                quality -= 10
                bytes = encodeJpeg(bitmap, quality)
            }
            // 质量到底还超标，就再缩一半尺寸
            while (bytes.size > MAX_BYTES && (bitmap.width > 600 || bitmap.height > 600)) {
                bitmap = scaleBy(bitmap, 0.7f)
                bytes = encodeJpeg(bitmap, quality)
            }
            Result(bytes, bitmap.width, bitmap.height)
        } finally {
            bitmap.recycle()
        }
    }

    /** 串行 + 限速地执行一次上传动作，回调整真正要发的请求。 */
    suspend fun <T> throttled(block: suspend () -> T): T = mutex.withLock {
        val wait = MIN_INTERVAL_MS - (System.currentTimeMillis() - lastAt)
        if (wait > 0) kotlinx.coroutines.delay(wait)
        try {
            block()
        } finally {
            lastAt = System.currentTimeMillis()
        }
    }

    private fun decodeScaled(source: ByteArray): Bitmap {
        val opts = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeByteArray(source, 0, source.size, opts)
        val longest = maxOf(opts.outWidth, opts.outHeight).coerceAtLeast(1)
        var sample = 1
        while (longest / sample > MAX_EDGE) sample *= 2
        val decode = BitmapFactory.Options().apply { inSampleSize = sample }
        val base = BitmapFactory.decodeByteArray(source, 0, source.size, decode)
            ?: error("无法解码图片")
        return if (maxOf(base.width, base.height) > MAX_EDGE) scaleTo(base, MAX_EDGE) else base
    }

    private fun scaleTo(bmp: Bitmap, edge: Int): Bitmap {
        val ratio = edge.toFloat() / maxOf(bmp.width, bmp.height)
        return scaleBy(bmp, ratio)
    }

    private fun scaleBy(bmp: Bitmap, ratio: Float): Bitmap {
        val w = (bmp.width * ratio).toInt().coerceAtLeast(1)
        val h = (bmp.height * ratio).toInt().coerceAtLeast(1)
        val m = Matrix().apply { setScale(ratio, ratio) }
        return Bitmap.createBitmap(bmp, 0, 0, bmp.width, bmp.height, m, true)
    }

    private fun encodeJpeg(bmp: Bitmap, quality: Int): ByteArray {
        val out = ByteArrayOutputStream()
        bmp.compress(Bitmap.CompressFormat.JPEG, quality, out)
        return out.toByteArray()
    }

    data class Result(val bytes: ByteArray, val width: Int, val height: Int) {
        val sizeKb: Int get() = bytes.size / 1024
    }
}
