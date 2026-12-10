package com.spectra.app.data.barcode

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Paint
import com.google.zxing.BarcodeFormat
import com.google.zxing.EncodeHintType
import com.google.zxing.MultiFormatWriter
import com.google.zxing.common.BitMatrix
import com.spectra.app.domain.model.CodeFormat
import com.spectra.app.domain.model.CodeItem

object CodeBitmapGenerator {

    fun generate(
        rawValue: String,
        format: CodeFormat,
        widthPx: Int = if (format.is2D) 512 else 720,
        heightPx: Int = if (format.is2D) 512 else 280,
        fgColorArgb: Int = CodeItem.DEFAULT_FG_ARGB,
        bgColorArgb: Int = CodeItem.DEFAULT_BG_ARGB,
        quietZonePx: Int = 24,
    ): Bitmap? {
        if (rawValue.isBlank()) return null

        val innerWidth = (widthPx - quietZonePx * 2).coerceAtLeast(64)
        val innerHeight = (heightPx - quietZonePx * 2).coerceAtLeast(64)
        val matrix = encodeWithFallback(rawValue, format, innerWidth, innerHeight) ?: return null

        val rawBitmap = matrixToBitmap(matrix, fgColorArgb, bgColorArgb)
        if (quietZonePx <= 0) return rawBitmap

        val output = Bitmap.createBitmap(widthPx, heightPx, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(output)
        canvas.drawColor(bgColorArgb)
        val left = (widthPx - rawBitmap.width) / 2f
        val top = (heightPx - rawBitmap.height) / 2f
        canvas.drawBitmap(rawBitmap, left, top, Paint(Paint.FILTER_BITMAP_FLAG))
        rawBitmap.recycle()
        return output
    }

    private fun encodeWithFallback(
        rawValue: String,
        format: CodeFormat,
        width: Int,
        height: Int,
    ): BitMatrix? {
        val writer = MultiFormatWriter()
        val preferred = format.toZxingFormat()
        val candidates = buildList {
            add(preferred)
            if (preferred != BarcodeFormat.CODE_128 && !format.is2D) add(BarcodeFormat.CODE_128)
            if (preferred != BarcodeFormat.QR_CODE) add(BarcodeFormat.QR_CODE)
        }

        val hints = mapOf(
            EncodeHintType.CHARACTER_SET to "UTF-8",
            EncodeHintType.MARGIN to 1,
        )

        for (candidate in candidates) {
            val encoded = runCatching {
                val targetW = if (candidate == BarcodeFormat.QR_CODE && width > height) height else width
                val targetH = if (candidate == BarcodeFormat.QR_CODE && width > height) height else height
                writer.encode(rawValue, candidate, targetW, targetH, hints)
            }.getOrNull()
            if (encoded != null) return encoded
        }
        return null
    }

    private fun matrixToBitmap(matrix: BitMatrix, fgColor: Int, bgColor: Int): Bitmap {
        val w = matrix.width
        val h = matrix.height
        val pixels = IntArray(w * h)
        for (y in 0 until h) {
            val rowOffset = y * w
            for (x in 0 until w) {
                pixels[rowOffset + x] = if (matrix.get(x, y)) fgColor else bgColor
            }
        }
        return Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888).apply {
            setPixels(pixels, 0, w, 0, 0, w, h)
        }
    }

    private fun CodeFormat.toZxingFormat(): BarcodeFormat = when (this) {
        CodeFormat.QR_CODE -> BarcodeFormat.QR_CODE
        CodeFormat.EAN_13 -> BarcodeFormat.EAN_13
        CodeFormat.EAN_8 -> BarcodeFormat.EAN_8
        CodeFormat.UPC_A -> BarcodeFormat.UPC_A
        CodeFormat.CODE_128 -> BarcodeFormat.CODE_128
        CodeFormat.PDF_417 -> BarcodeFormat.PDF_417
        CodeFormat.DATA_MATRIX -> BarcodeFormat.DATA_MATRIX
        CodeFormat.AZTEC -> BarcodeFormat.AZTEC
    }
}
