package org.umn.lensspent

import androidx.camera.core.ImageAnalysis
import androidx.camera.core.ImageProxy
import android.os.SystemClock

/** A coarse, local luminance hint suggests centering without blocking capture or storing frames. */
internal class ReceiptFramingGuide(private val onCentered: (Boolean) -> Unit) : ImageAnalysis.Analyzer {
    private var lastSample = 0L
    private var centered = false

    override fun analyze(image: ImageProxy) {
        try {
            val now = SystemClock.elapsedRealtime()
            if (now - lastSample < 240L) return
            lastSample = now
            val plane = image.planes.firstOrNull() ?: return
            val pixels = plane.buffer
            val stride = plane.rowStride
            val pixelStride = plane.pixelStride
            fun sample(x: Int, y: Int): Int {
                val offset = image.height * y / 10 * stride + image.width * x / 10 * pixelStride
                return if (offset in 0 until pixels.limit()) pixels.get(offset).toInt() and 0xff else 0
            }

            val middle = (sample(4, 4) + sample(6, 4) + sample(4, 6) + sample(6, 6)) / 4
            val outside = (sample(1, 5) + sample(9, 5) + sample(5, 1) + sample(5, 9)) / 4
            val next = middle >= 135 && middle - outside >= if (centered) 18 else 32
            if (next != centered) {
                centered = next
                onCentered(next)
            }
        } finally {
            image.close()
        }
    }
}
