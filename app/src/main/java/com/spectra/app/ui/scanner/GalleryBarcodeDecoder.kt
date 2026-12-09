package com.spectra.app.ui.scanner

import android.content.Context
import android.net.Uri
import com.google.mlkit.vision.common.InputImage
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import kotlin.coroutines.resume

sealed interface GalleryScanResult {
    data class Found(val barcode: DetectedBarcode) : GalleryScanResult
    data object NotFound : GalleryScanResult
    data class Error(val cause: Throwable) : GalleryScanResult
}

object GalleryBarcodeDecoder {
    suspend fun decode(context: Context, uri: Uri): GalleryScanResult = withContext(Dispatchers.IO) {
        val inputImage = try {
            InputImage.fromFilePath(context, uri)
        } catch (t: Throwable) {
            return@withContext GalleryScanResult.Error(t)
        }

        val client = MlKitBarcodeConfig.createClient()
        try {
            suspendCancellableCoroutine<GalleryScanResult> { cont ->
                client.process(inputImage)
                    .addOnSuccessListener { barcodes ->
                        val first = barcodes.firstOrNull { !it.rawValue.isNullOrBlank() }
                        val raw = first?.rawValue
                        if (first != null && raw != null) {
                            cont.resume(
                                GalleryScanResult.Found(
                                    DetectedBarcode(
                                        rawValue = raw,
                                        format = MlKitBarcodeConfig.mapFormat(first.format),
                                    ),
                                ),
                            )
                        } else {
                            cont.resume(GalleryScanResult.NotFound)
                        }
                    }
                    .addOnFailureListener { err ->
                        cont.resume(GalleryScanResult.Error(err))
                    }
            }
        } finally {
            runCatching { client.close() }
        }
    }
}
