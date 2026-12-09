package com.spectra.app.ui.scanner

import androidx.annotation.OptIn
import androidx.camera.core.ExperimentalGetImage
import androidx.camera.core.ImageAnalysis
import androidx.camera.core.ImageProxy
import com.google.mlkit.vision.barcode.BarcodeScanner
import com.google.mlkit.vision.barcode.BarcodeScannerOptions
import com.google.mlkit.vision.barcode.BarcodeScanning
import com.google.mlkit.vision.barcode.common.Barcode
import com.google.mlkit.vision.common.InputImage
import com.spectra.app.domain.model.CodeFormat
import java.io.Closeable
import java.util.concurrent.atomic.AtomicBoolean

data class DetectedBarcode(
    val rawValue: String,
    val format: CodeFormat,
)

object MlKitBarcodeConfig {
    val scannerOptions: BarcodeScannerOptions = BarcodeScannerOptions.Builder()
        .setBarcodeFormats(
            Barcode.FORMAT_QR_CODE,
            Barcode.FORMAT_EAN_13,
            Barcode.FORMAT_EAN_8,
            Barcode.FORMAT_UPC_A,
            Barcode.FORMAT_CODE_128,
            Barcode.FORMAT_PDF417,
            Barcode.FORMAT_DATA_MATRIX,
            Barcode.FORMAT_AZTEC,
        )
        .build()

    fun createClient(): BarcodeScanner = BarcodeScanning.getClient(scannerOptions)

    fun mapFormat(mlKitFormat: Int): CodeFormat = when (mlKitFormat) {
        Barcode.FORMAT_QR_CODE -> CodeFormat.QR_CODE
        Barcode.FORMAT_EAN_13 -> CodeFormat.EAN_13
        Barcode.FORMAT_EAN_8 -> CodeFormat.EAN_8
        Barcode.FORMAT_UPC_A -> CodeFormat.UPC_A
        Barcode.FORMAT_CODE_128 -> CodeFormat.CODE_128
        Barcode.FORMAT_PDF417 -> CodeFormat.PDF_417
        Barcode.FORMAT_DATA_MATRIX -> CodeFormat.DATA_MATRIX
        Barcode.FORMAT_AZTEC -> CodeFormat.AZTEC
        else -> CodeFormat.QR_CODE
    }
}

class MlKitBarcodeAnalyzer(
    private val isPaused: () -> Boolean,
    private val onDetected: (DetectedBarcode) -> Unit,
) : ImageAnalysis.Analyzer, Closeable {

    private val scanner: BarcodeScanner = MlKitBarcodeConfig.createClient()
    private val closed = AtomicBoolean(false)

    @OptIn(ExperimentalGetImage::class)
    override fun analyze(imageProxy: ImageProxy) {
        if (closed.get() || isPaused()) {
            imageProxy.close()
            return
        }
        val mediaImage = imageProxy.image
        if (mediaImage == null) {
            imageProxy.close()
            return
        }
        val inputImage = InputImage.fromMediaImage(mediaImage, imageProxy.imageInfo.rotationDegrees)
        scanner.process(inputImage)
            .addOnSuccessListener { barcodes ->
                if (closed.get() || isPaused()) return@addOnSuccessListener
                val first = barcodes.firstOrNull { !it.rawValue.isNullOrBlank() } ?: return@addOnSuccessListener
                val raw = first.rawValue ?: return@addOnSuccessListener
                onDetected(DetectedBarcode(rawValue = raw, format = MlKitBarcodeConfig.mapFormat(first.format)))
            }
            .addOnCompleteListener {
                imageProxy.close()
            }
    }

    override fun close() {
        if (closed.compareAndSet(false, true)) {
            runCatching { scanner.close() }
        }
    }
}
