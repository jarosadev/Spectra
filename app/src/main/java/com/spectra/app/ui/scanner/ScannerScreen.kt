package com.spectra.app.ui.scanner

import android.Manifest
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.provider.Settings
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.camera.core.Camera
import androidx.camera.core.CameraSelector
import androidx.camera.core.FocusMeteringAction
import androidx.camera.core.ImageAnalysis
import androidx.camera.core.Preview
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.view.PreviewView
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.DynamicFeed
import androidx.compose.material.icons.rounded.FlashOff
import androidx.compose.material.icons.rounded.FlashOn
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.PhotoLibrary
import androidx.compose.material.icons.rounded.QrCodeScanner
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.spectra.app.R
import com.spectra.app.domain.model.CodeFormat
import com.spectra.app.domain.model.CodeItem
import com.spectra.app.ui.components.LiquidGlassCard
import com.spectra.app.ui.components.LiquidGlassPill
import com.spectra.app.ui.theme.SpectraTheme
import dev.chrisbanes.haze.HazeState
import dev.chrisbanes.haze.hazeSource
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.util.concurrent.Executors
import java.util.concurrent.TimeUnit
import kotlin.math.abs

@Composable
fun ScannerScreen(
    hazeState: HazeState,
    viewModel: ScannerViewModel,
    onOpenCodeDetails: ((CodeItem) -> Unit)? = null,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val uiState by viewModel.uiState.collectAsState()
    val scope = rememberCoroutineScope()
    val noCodeMsg = stringResource(R.string.scanner_gallery_no_code)
    val galleryErrorMsg = stringResource(R.string.scanner_gallery_error)
    val copiedMsg = stringResource(R.string.scanner_copied_notice)
    val appName = stringResource(R.string.app_name)
    val latestOpenDetails by rememberUpdatedState(onOpenCodeDetails)

    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission(),
    ) { granted ->
        viewModel.onPermissionStatusChanged(granted = granted, fromUserRequest = true)
    }

    val photoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia(),
    ) { uri ->
        if (uri == null) return@rememberLauncherForActivityResult
        scope.launch {
            when (val result = GalleryBarcodeDecoder.decode(context, uri)) {
                is GalleryScanResult.Found -> {
                    viewModel.onGalleryBarcodeDetected(result.barcode.rawValue, result.barcode.format)
                }
                GalleryScanResult.NotFound -> {
                    Toast.makeText(context, noCodeMsg, Toast.LENGTH_SHORT).show()
                }
                is GalleryScanResult.Error -> {
                    Toast.makeText(context, galleryErrorMsg, Toast.LENGTH_SHORT).show()
                }
            }
        }
    }

    LaunchedEffect(Unit) {
        viewModel.onPermissionStatusChanged(hasCameraPermission(context))
    }

    LaunchedEffect(Unit) {
        viewModel.events.collect { event ->
            when (event) {
                is ScannerEvent.CodeSaved -> {
                    if (event.haptic) ScannerFeedback.triggerHaptic(context)
                    if (event.autoCopy) {
                        ScannerFeedback.copyToClipboard(context, appName, event.item.rawValue)
                        Toast.makeText(context, copiedMsg, Toast.LENGTH_SHORT).show()
                    }
                    if (event.openDetailsImmediately) {
                        latestOpenDetails?.invoke(event.item)
                    }
                }
            }
        }
    }

    // Re-check camera permission when returning from App Settings.
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                viewModel.onPermissionStatusChanged(hasCameraPermission(context))
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    val onPickFromGallery = {
        photoPickerLauncher.launch(
            PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly),
        )
    }

    Box(modifier = modifier.fillMaxSize()) {
        if (uiState.hasCameraPermission) {
            LiveCameraScannerContent(
                hazeState = hazeState,
                uiState = uiState,
                hasExternalDetailsHandler = onOpenCodeDetails != null,
                onCameraCapabilities = viewModel::onCameraCapabilities,
                onZoomRatioUpdated = viewModel::onZoomRatioUpdated,
                onToggleTorch = viewModel::toggleTorch,
                onTorchReset = { viewModel.setTorchEnabled(false) },
                onToggleBatchMode = viewModel::toggleBatchMode,
                onBarcodeDetected = viewModel::onBarcodeDetected,
                onDismissSingleItem = viewModel::dismissActiveSingleItem,
                onOpenCodeDetails = { item -> onOpenCodeDetails?.invoke(item) },
                onCameraError = viewModel::onCameraError,
                onPickFromGallery = onPickFromGallery,
            )
        } else {
            CameraPermissionOverlay(
                hazeState = hazeState,
                showSettingsCta = uiState.permissionRequestedOnce,
                onRequestPermission = { permissionLauncher.launch(Manifest.permission.CAMERA) },
                onOpenSettings = { openAppSettings(context) },
                onScanFromGallery = onPickFromGallery,
                modifier = Modifier
                    .fillMaxSize()
                    .statusBarsPadding()
                    .padding(horizontal = 20.dp, vertical = 12.dp),
            )
        }
    }
}

@Composable
private fun LiveCameraScannerContent(
    hazeState: HazeState,
    uiState: ScannerUiState,
    hasExternalDetailsHandler: Boolean,
    onCameraCapabilities: (flashAvailable: Boolean, currentZoom: Float, minZoom: Float, maxZoom: Float) -> Unit,
    onZoomRatioUpdated: (Float) -> Unit,
    onToggleTorch: () -> Boolean,
    onTorchReset: () -> Unit,
    onToggleBatchMode: () -> Unit,
    onBarcodeDetected: (String, CodeFormat) -> Unit,
    onDismissSingleItem: () -> Unit,
    onOpenCodeDetails: (CodeItem) -> Unit,
    onCameraError: (String?) -> Unit,
    onPickFromGallery: () -> Unit,
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val cameraErrorFallback = stringResource(R.string.scanner_camera_error)
    val latestOnDetected by rememberUpdatedState(onBarcodeDetected)
    val latestPaused by rememberUpdatedState(uiState.isAnalysisPaused)
    val currentZoomState by rememberUpdatedState(uiState.zoomRatio)
    val minZoomState by rememberUpdatedState(uiState.minZoomRatio)
    val maxZoomState by rememberUpdatedState(uiState.maxZoomRatio)

    var boundCamera by remember { mutableStateOf<Camera?>(null) }
    var focusTapOffset by remember { mutableStateOf<Offset?>(null) }
    var focusTapSequence by remember { mutableStateOf(0) }

    val previewView = remember {
        PreviewView(context).apply {
            // COMPATIBLE uses TextureView so Haze can sample and refract live camera frames.
            implementationMode = PreviewView.ImplementationMode.COMPATIBLE
            scaleType = PreviewView.ScaleType.FILL_CENTER
        }
    }

    DisposableEffect(lifecycleOwner, previewView) {
        val providerFuture = ProcessCameraProvider.getInstance(context)
        val mainExecutor = ContextCompat.getMainExecutor(context)
        val analysisExecutor = Executors.newSingleThreadExecutor()
        val analyzer = MlKitBarcodeAnalyzer(
            isPaused = { latestPaused },
            onDetected = { detected ->
                mainExecutor.execute {
                    latestOnDetected(detected.rawValue, detected.format)
                }
            },
        )
        var boundProvider: ProcessCameraProvider? = null
        var disposed = false

        providerFuture.addListener(
            {
                if (disposed) return@addListener
                runCatching {
                    val cameraProvider = providerFuture.get()
                    boundProvider = cameraProvider
                    val preview = Preview.Builder().build().also {
                        it.surfaceProvider = previewView.surfaceProvider
                    }
                    val imageAnalysis = ImageAnalysis.Builder()
                        .setBackpressureStrategy(ImageAnalysis.STRATEGY_KEEP_ONLY_LATEST)
                        .build()
                        .also { it.setAnalyzer(analysisExecutor, analyzer) }

                    cameraProvider.unbindAll()
                    val camera = cameraProvider.bindToLifecycle(
                        lifecycleOwner,
                        CameraSelector.DEFAULT_BACK_CAMERA,
                        preview,
                        imageAnalysis,
                    )
                    boundCamera = camera
                    val zoom = camera.cameraInfo.zoomState.value
                    onCameraCapabilities(
                        camera.cameraInfo.hasFlashUnit(),
                        zoom?.zoomRatio ?: 1f,
                        zoom?.minZoomRatio ?: 1f,
                        zoom?.maxZoomRatio ?: 4f,
                    )
                    onCameraError(null)
                }.onFailure { err ->
                    onCameraError(err.localizedMessage ?: cameraErrorFallback)
                }
            },
            mainExecutor,
        )

        onDispose {
            disposed = true
            boundCamera = null
            onTorchReset()
            boundProvider?.unbindAll()
            analyzer.close()
            analysisExecutor.shutdown()
        }
    }

    val applyZoom: (Float) -> Unit = { target ->
        val clamped = target.coerceIn(minZoomState, maxZoomState)
        boundCamera?.cameraControl?.setZoomRatio(clamped)
        onZoomRatioUpdated(clamped)
    }

    val bottomInset = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()

    Box(
        modifier = Modifier
            .fillMaxSize()
            .pointerInput(boundCamera) {
                detectTransformGestures { _, _, zoomChange, _ ->
                    if (abs(zoomChange - 1f) > 0.005f) {
                        applyZoom(currentZoomState * zoomChange)
                    }
                }
            }
            .pointerInput(boundCamera, previewView) {
                detectTapGestures { offset ->
                    focusTapOffset = offset
                    focusTapSequence += 1
                    val point = previewView.meteringPointFactory.createPoint(offset.x, offset.y)
                    val action = FocusMeteringAction.Builder(point, FocusMeteringAction.FLAG_AF or FocusMeteringAction.FLAG_AE)
                        .setAutoCancelDuration(3, TimeUnit.SECONDS)
                        .build()
                    boundCamera?.cameraControl?.startFocusAndMetering(action)
                }
            },
    ) {
        AndroidView(
            factory = { previewView },
            modifier = Modifier
                .fillMaxSize()
                .hazeSource(hazeState),
        )

        ScannerLaserReticle(
            paused = uiState.isAnalysisPaused,
            modifier = Modifier
                .align(Alignment.Center)
                .padding(horizontal = 44.dp)
                .fillMaxWidth()
                .aspectRatio(1f),
        )

        FocusRingOverlay(
            tapOffset = focusTapOffset,
            tapKey = focusTapSequence,
            onFinished = { focusTapOffset = null },
        )

        ScannerTopBar(
            hazeState = hazeState,
            batchModeEnabled = uiState.batchModeEnabled,
            batchCount = uiState.batchCount,
            onToggleBatchMode = onToggleBatchMode,
            modifier = Modifier
                .align(Alignment.TopCenter)
                .fillMaxWidth()
                .statusBarsPadding()
                .padding(horizontal = 20.dp, vertical = 12.dp),
        )

        Column(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .padding(start = 20.dp, end = 20.dp, bottom = bottomInset + 104.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            // Non-blocking floating glass card for latest code in batch mode
            AnimatedVisibility(
                visible = uiState.batchModeEnabled && uiState.batchLatestItem != null,
                enter = fadeIn(),
                exit = fadeOut(),
            ) {
                uiState.batchLatestItem?.let { item ->
                    BatchLatestCard(
                        hazeState = hazeState,
                        item = item,
                        batchCount = uiState.batchCount,
                        onClick = { onOpenCodeDetails(item) },
                    )
                }
            }

            // Inline fallback card when in single-scan mode without an external sheet wired
            AnimatedVisibility(
                visible = !hasExternalDetailsHandler && !uiState.batchModeEnabled && uiState.activeSingleItem != null,
                enter = fadeIn(),
                exit = fadeOut(),
            ) {
                uiState.activeSingleItem?.let { item ->
                    SingleScanPausedCard(
                        hazeState = hazeState,
                        item = item,
                        onResume = onDismissSingleItem,
                    )
                }
            }

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                ZoomPillsRow(
                    hazeState = hazeState,
                    currentZoom = uiState.zoomRatio,
                    minZoom = uiState.minZoomRatio,
                    maxZoom = uiState.maxZoomRatio,
                    onSelectZoom = applyZoom,
                )

                if (uiState.hasFlashUnit) {
                    val torchTint = if (uiState.torchEnabled) {
                        SpectraTheme.colors.accent.copy(alpha = 0.35f)
                    } else {
                        SpectraTheme.colors.glassTintStrong
                    }
                    LiquidGlassPill(
                        hazeState = hazeState,
                        tint = torchTint,
                        onClick = {
                            val enabled = onToggleTorch()
                            boundCamera?.cameraControl?.enableTorch(enabled)
                        },
                    ) {
                        Icon(
                            imageVector = if (uiState.torchEnabled) Icons.Rounded.FlashOn else Icons.Rounded.FlashOff,
                            contentDescription = stringResource(R.string.cd_torch_toggle),
                            tint = if (uiState.torchEnabled) SpectraTheme.colors.accent else SpectraTheme.colors.textPrimary,
                            modifier = Modifier.padding(12.dp).size(22.dp),
                        )
                    }
                }

                LiquidGlassPill(
                    hazeState = hazeState,
                    tint = SpectraTheme.colors.glassTintStrong,
                    onClick = onPickFromGallery,
                ) {
                    Icon(
                        imageVector = Icons.Rounded.PhotoLibrary,
                        contentDescription = stringResource(R.string.cd_gallery_scan),
                        tint = SpectraTheme.colors.textPrimary,
                        modifier = Modifier.padding(12.dp).size(22.dp),
                    )
                }
            }
        }

        uiState.cameraError?.let { errorMsg ->
            LiquidGlassCard(
                hazeState = hazeState,
                modifier = Modifier
                    .align(Alignment.Center)
                    .padding(horizontal = 24.dp),
            ) {
                Text(
                    text = errorMsg,
                    color = SpectraTheme.colors.textPrimary,
                    style = MaterialTheme.typography.bodyMedium,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.padding(20.dp),
                )
            }
        }
    }
}

@Composable
private fun ZoomPillsRow(
    hazeState: HazeState,
    currentZoom: Float,
    minZoom: Float,
    maxZoom: Float,
    onSelectZoom: (Float) -> Unit,
) {
    val colors = SpectraTheme.colors
    val steps = buildList {
        if (minZoom <= 0.6f) add(0.5f to stringResource(R.string.scanner_zoom_05))
        add(1f to stringResource(R.string.scanner_zoom_1))
        if (maxZoom >= 1.9f) add(2f to stringResource(R.string.scanner_zoom_2))
    }

    LiquidGlassPill(hazeState = hazeState, tint = colors.glassTintStrong) {
        Row(
            modifier = Modifier.padding(4.dp),
            horizontalArrangement = Arrangement.spacedBy(2.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            steps.forEach { (ratio, label) ->
                val selected = abs(currentZoom - ratio) < 0.25f
                Box(
                    modifier = Modifier
                        .clip(CircleShape)
                        .background(if (selected) colors.accent else Color.Transparent)
                        .clickable { onSelectZoom(ratio) }
                        .padding(horizontal = 12.dp, vertical = 7.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = label,
                        color = if (selected) colors.onAccent else colors.textPrimary,
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                    )
                }
            }
        }
    }
}

@Composable
private fun BatchLatestCard(
    hazeState: HazeState,
    item: CodeItem,
    batchCount: Int,
    onClick: () -> Unit,
) {
    val colors = SpectraTheme.colors
    LiquidGlassCard(
        hazeState = hazeState,
        shape = RoundedCornerShape(24.dp),
        tint = colors.glassTintStrong,
        onClick = onClick,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Box(
                modifier = Modifier.size(36.dp).clip(CircleShape).background(colors.accent),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = batchCount.toString(),
                    color = colors.onAccent,
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Bold,
                )
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "${stringResource(R.string.scanner_batch_latest)} · ${item.format.displayName}",
                    color = colors.accent,
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                )
                Text(
                    text = item.displayTitle,
                    color = colors.textPrimary,
                    style = MaterialTheme.typography.titleMedium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = item.rawValue,
                    color = colors.textSecondary,
                    style = MaterialTheme.typography.labelMedium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}

@Composable
private fun SingleScanPausedCard(
    hazeState: HazeState,
    item: CodeItem,
    onResume: () -> Unit,
) {
    val colors = SpectraTheme.colors
    LiquidGlassCard(
        hazeState = hazeState,
        shape = RoundedCornerShape(24.dp),
        tint = colors.glassTintStrong,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = item.displayTitle,
                    color = colors.textPrimary,
                    style = MaterialTheme.typography.titleMedium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = item.rawValue,
                    color = colors.textSecondary,
                    style = MaterialTheme.typography.labelMedium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            Text(
                text = stringResource(R.string.scanner_single_resume),
                color = colors.onAccent,
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.SemiBold,
                modifier = Modifier
                    .clip(CircleShape)
                    .background(colors.accent)
                    .clickable(onClick = onResume)
                    .padding(horizontal = 14.dp, vertical = 8.dp),
            )
        }
    }
}

@Composable
private fun ScannerLaserReticle(
    paused: Boolean,
    modifier: Modifier = Modifier,
) {
    val accent = SpectraTheme.colors.accent
    val transition = rememberInfiniteTransition(label = "laserReticle")
    val lineProgress by transition.animateFloat(
        initialValue = 0.08f,
        targetValue = 0.92f,
        animationSpec = infiniteRepeatable(tween(2_200, easing = LinearEasing), RepeatMode.Reverse),
        label = "laserY",
    )

    Canvas(modifier = modifier) {
        val arm = size.minDimension * 0.16f
        val strokePx = 4.dp.toPx()
        val w = size.width
        val h = size.height

        fun drawCorner(x: Float, y: Float, dx: Float, dy: Float) {
            drawLine(accent, Offset(x, y), Offset(x + dx * arm, y), strokePx, StrokeCap.Round)
            drawLine(accent, Offset(x, y), Offset(x, y + dy * arm), strokePx, StrokeCap.Round)
        }

        drawCorner(0f, 0f, 1f, 1f)
        drawCorner(w, 0f, -1f, 1f)
        drawCorner(0f, h, 1f, -1f)
        drawCorner(w, h, -1f, -1f)

        if (!paused) {
            val y = h * lineProgress
            drawRoundRect(
                brush = Brush.horizontalGradient(listOf(Color.Transparent, accent, Color.Transparent)),
                topLeft = Offset(w * 0.06f, y),
                size = Size(w * 0.88f, 3.dp.toPx()),
                cornerRadius = CornerRadius(2.dp.toPx()),
            )
        }
    }
}

@Composable
private fun FocusRingOverlay(
    tapOffset: Offset?,
    tapKey: Int,
    onFinished: () -> Unit,
) {
    if (tapOffset == null) return
    val accent = SpectraTheme.colors.accent
    val scale = remember(tapKey) { Animatable(1.4f) }
    val alpha = remember(tapKey) { Animatable(1f) }

    LaunchedEffect(tapKey) {
        scale.animateTo(1f, animationSpec = tween(220))
        delay(550)
        alpha.animateTo(0f, animationSpec = tween(250))
        onFinished()
    }

    Canvas(modifier = Modifier.fillMaxSize()) {
        val radius = 32.dp.toPx() * scale.value
        drawCircle(
            color = accent.copy(alpha = alpha.value),
            radius = radius,
            center = tapOffset,
            style = Stroke(width = 2.dp.toPx()),
        )
    }
}

@Composable
private fun ScannerTopBar(
    hazeState: HazeState,
    batchModeEnabled: Boolean,
    batchCount: Int,
    onToggleBatchMode: (() -> Unit)?,
    modifier: Modifier = Modifier,
) {
    val colors = SpectraTheme.colors
    Row(
        modifier = modifier,
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        LiquidGlassPill(hazeState = hazeState) {
            Row(
                modifier = Modifier.padding(horizontal = 14.dp, vertical = 9.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                Icon(Icons.Rounded.Lock, contentDescription = null, tint = colors.accent, modifier = Modifier.size(16.dp))
                Text(
                    text = stringResource(R.string.scanner_badge_offline),
                    color = colors.textPrimary,
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.SemiBold,
                )
            }
        }

        if (onToggleBatchMode != null) {
            val pillTint = if (batchModeEnabled) {
                colors.accent.copy(alpha = 0.28f)
            } else {
                colors.glassTint
            }
            LiquidGlassPill(
                hazeState = hazeState,
                tint = pillTint,
                onClick = onToggleBatchMode,
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.DynamicFeed,
                        contentDescription = null,
                        tint = if (batchModeEnabled) colors.accent else colors.textPrimary,
                        modifier = Modifier.size(18.dp),
                    )
                    Text(
                        text = stringResource(R.string.scanner_batch_mode),
                        color = colors.textPrimary,
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = if (batchModeEnabled) FontWeight.Bold else FontWeight.Medium,
                    )
                    if (batchModeEnabled && batchCount > 0) {
                        Box(
                            modifier = Modifier
                                .clip(CircleShape)
                                .background(colors.accent)
                                .padding(horizontal = 7.dp, vertical = 2.dp),
                            contentAlignment = Alignment.Center,
                        ) {
                            Text(
                                text = batchCount.toString(),
                                color = colors.onAccent,
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold,
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun CameraPermissionOverlay(
    hazeState: HazeState,
    showSettingsCta: Boolean,
    onRequestPermission: () -> Unit,
    onOpenSettings: () -> Unit,
    onScanFromGallery: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = SpectraTheme.colors
    Column(
        modifier = modifier,
        verticalArrangement = Arrangement.SpaceBetween,
    ) {
        ScannerTopBar(
            hazeState = hazeState,
            batchModeEnabled = false,
            batchCount = 0,
            onToggleBatchMode = null,
            modifier = Modifier.fillMaxWidth(),
        )

        LiquidGlassCard(
            hazeState = hazeState,
            shape = RoundedCornerShape(32.dp),
            tint = colors.glassTintStrong,
            modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = 112.dp),
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                Box(
                    modifier = Modifier
                        .size(64.dp)
                        .clip(CircleShape)
                        .background(colors.accent.copy(alpha = 0.2f)),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = Icons.Rounded.QrCodeScanner,
                        contentDescription = null,
                        tint = colors.accent,
                        modifier = Modifier.size(32.dp),
                    )
                }

                Text(
                    text = stringResource(R.string.scanner_perm_title),
                    color = colors.textPrimary,
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                    textAlign = TextAlign.Center,
                )

                Text(
                    text = stringResource(R.string.scanner_perm_body),
                    color = colors.textSecondary,
                    style = MaterialTheme.typography.bodyMedium,
                    textAlign = TextAlign.Center,
                )

                Spacer(Modifier.height(4.dp))

                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(CircleShape)
                        .background(colors.accent)
                        .clickable(onClick = onRequestPermission)
                        .padding(vertical = 14.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = stringResource(R.string.scanner_perm_grant),
                        color = colors.onAccent,
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.SemiBold,
                    )
                }

                if (showSettingsCta) {
                    LiquidGlassPill(
                        hazeState = hazeState,
                        onClick = onOpenSettings,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 18.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Icon(Icons.Rounded.Settings, contentDescription = null, tint = colors.textPrimary, modifier = Modifier.size(18.dp))
                            Text(
                                text = stringResource(R.string.scanner_perm_settings),
                                color = colors.textPrimary,
                                style = MaterialTheme.typography.labelLarge,
                            )
                        }
                    }
                }

                LiquidGlassPill(
                    hazeState = hazeState,
                    onClick = onScanFromGallery,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 18.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Icon(Icons.Rounded.PhotoLibrary, contentDescription = null, tint = colors.accent, modifier = Modifier.size(18.dp))
                        Text(
                            text = stringResource(R.string.scanner_gallery_action),
                            color = colors.textPrimary,
                            style = MaterialTheme.typography.labelLarge,
                        )
                    }
                }
            }
        }
    }
}

private fun hasCameraPermission(context: Context): Boolean =
    ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED

private fun openAppSettings(context: Context) {
    val intent = Intent(
        Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
        Uri.fromParts("package", context.packageName, null),
    ).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    runCatching { context.startActivity(intent) }
}
