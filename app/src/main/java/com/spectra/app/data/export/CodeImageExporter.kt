package com.spectra.app.data.export

import android.content.ClipData
import android.content.ContentValues
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import androidx.core.content.FileProvider
import com.spectra.app.data.barcode.CodeBitmapGenerator
import com.spectra.app.domain.model.CodeItem
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream

object CodeImageExporter {

    private const val SHARED_DIR = "shared_codes"
    private const val EXPORT_2D_SIZE = 1024
    private const val EXPORT_1D_WIDTH = 1200
    private const val EXPORT_1D_HEIGHT = 480
    private const val EXPORT_QUIET_ZONE = 48

    suspend fun savePngToGallery(context: Context, item: CodeItem): Result<Uri> =
        withContext(Dispatchers.IO) {
            runCatching {
                val bitmap = renderExportBitmap(item)
                    ?: error("Failed to render barcode bitmap")
                try {
                    val fileName = buildFileName(item)
                    val resolver = context.contentResolver

                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                        val values = ContentValues().apply {
                            put(MediaStore.Images.Media.DISPLAY_NAME, fileName)
                            put(MediaStore.Images.Media.MIME_TYPE, "image/png")
                            put(MediaStore.Images.Media.RELATIVE_PATH, "${Environment.DIRECTORY_PICTURES}/Spectra")
                            put(MediaStore.Images.Media.IS_PENDING, 1)
                        }
                        val uri = resolver.insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, values)
                            ?: error("MediaStore insert returned null")
                        try {
                            resolver.openOutputStream(uri)?.use { stream ->
                                if (!bitmap.compress(Bitmap.CompressFormat.PNG, 100, stream)) {
                                    error("PNG compression failed")
                                }
                            } ?: error("Unable to open MediaStore output stream")
                            val publishValues = ContentValues().apply {
                                put(MediaStore.Images.Media.IS_PENDING, 0)
                            }
                            resolver.update(uri, publishValues, null, null)
                            uri
                        } catch (t: Throwable) {
                            resolver.delete(uri, null, null)
                            throw t
                        }
                    } else {
                        // API 26-28: save to app-scoped Pictures/Spectra without legacy storage permissions.
                        val dir = File(
                            context.getExternalFilesDir(Environment.DIRECTORY_PICTURES) ?: context.filesDir,
                            "Spectra",
                        ).apply { mkdirs() }
                        val outFile = File(dir, fileName)
                        FileOutputStream(outFile).use { stream ->
                            if (!bitmap.compress(Bitmap.CompressFormat.PNG, 100, stream)) {
                                error("PNG compression failed")
                            }
                        }
                        Uri.fromFile(outFile)
                    }
                } finally {
                    bitmap.recycle()
                }
            }
        }

    suspend fun createSharePngIntent(
        context: Context,
        item: CodeItem,
        chooserTitle: String,
    ): Result<Intent> = withContext(Dispatchers.IO) {
        runCatching {
            val bitmap = renderExportBitmap(item)
                ?: error("Failed to render barcode bitmap")
            try {
                val sharedDir = File(context.cacheDir, SHARED_DIR).apply { mkdirs() }
                pruneOldCacheFiles(sharedDir)

                val outFile = File(sharedDir, buildFileName(item))
                FileOutputStream(outFile).use { stream ->
                    if (!bitmap.compress(Bitmap.CompressFormat.PNG, 100, stream)) {
                        error("PNG compression failed")
                    }
                }

                val authority = "${context.packageName}.fileprovider"
                val contentUri = FileProvider.getUriForFile(context, authority, outFile)

                val sendIntent = Intent(Intent.ACTION_SEND).apply {
                    type = "image/png"
                    putExtra(Intent.EXTRA_STREAM, contentUri)
                    putExtra(Intent.EXTRA_TITLE, item.displayTitle)
                    clipData = ClipData.newRawUri(item.displayTitle, contentUri)
                    addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                }
                Intent.createChooser(sendIntent, chooserTitle).apply {
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                }
            } finally {
                bitmap.recycle()
            }
        }
    }

    private fun renderExportBitmap(item: CodeItem): Bitmap? {
        val width = if (item.format.is2D) EXPORT_2D_SIZE else EXPORT_1D_WIDTH
        val height = if (item.format.is2D) EXPORT_2D_SIZE else EXPORT_1D_HEIGHT
        return CodeBitmapGenerator.generate(
            rawValue = item.rawValue,
            format = item.format,
            widthPx = width,
            heightPx = height,
            fgColorArgb = item.fgColorArgb,
            bgColorArgb = item.bgColorArgb,
            quietZonePx = EXPORT_QUIET_ZONE,
        )
    }

    private fun buildFileName(item: CodeItem): String {
        val safeTitle = item.displayTitle
            .lowercase()
            .replace(Regex("""[^a-z0-9]+"""), "_")
            .trim('_')
            .take(24)
            .ifBlank { "code" }
        return "spectra_${safeTitle}_${System.currentTimeMillis()}.png"
    }

    private fun pruneOldCacheFiles(dir: File) {
        val files = dir.listFiles()?.sortedByDescending { it.lastModified() } ?: return
        files.drop(15).forEach { runCatching { it.delete() } }
    }
}
