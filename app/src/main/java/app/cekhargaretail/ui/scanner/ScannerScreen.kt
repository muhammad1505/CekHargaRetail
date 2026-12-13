@file:OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class)

package app.cekhargaretail.ui.scanner

import android.Manifest
import android.content.Context
import android.content.Intent
import android.media.AudioManager
import android.media.ToneGenerator
import android.net.Uri
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.provider.Settings
import android.view.ViewGroup
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.camera.core.Camera
import androidx.camera.core.CameraSelector
import androidx.camera.core.FocusMeteringAction
import androidx.camera.core.ImageAnalysis
import androidx.camera.core.ImageProxy
import androidx.camera.core.Preview
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.view.PreviewView
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.calculateZoom
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ArrowBack
import androidx.compose.material.icons.rounded.ArrowForward
import androidx.compose.material.icons.rounded.FlashOff
import androidx.compose.material.icons.rounded.FlashOn
import androidx.compose.material.icons.rounded.QrCodeScanner
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.positionChange
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLifecycleOwner
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import app.cekhargaretail.domain.BarcodeValidation
import app.cekhargaretail.domain.BarcodeValidator
import app.cekhargaretail.domain.model.AppSettings
import com.google.mlkit.vision.barcode.BarcodeScannerOptions
import com.google.mlkit.vision.barcode.BarcodeScanning
import com.google.mlkit.vision.barcode.common.Barcode
import com.google.mlkit.vision.common.InputImage
import java.util.concurrent.Executor
import java.util.concurrent.Executors
import java.util.concurrent.TimeUnit

private val RETAIL_FORMATS = intArrayOf(
    Barcode.FORMAT_EAN_13,
    Barcode.FORMAT_EAN_8,
    Barcode.FORMAT_UPC_A,
    Barcode.FORMAT_UPC_E,
    Barcode.FORMAT_CODE_39,
    Barcode.FORMAT_CODE_93,
    Barcode.FORMAT_CODE_128,
    Barcode.FORMAT_ITF,
    Barcode.FORMAT_CODABAR,
    Barcode.FORMAT_QR_CODE,
)

@Composable
fun ScannerScreen(
    settings: AppSettings,
    onBack: () -> Unit,
    onBarcode: (String) -> Unit,
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val keyboardController = LocalSoftwareKeyboardController.current
    val currentSettings by rememberUpdatedState(settings)
    val currentOnBarcode by rememberUpdatedState(onBarcode)

    var hasPermission by remember {
        mutableStateOf(
            ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) ==
                android.content.pm.PackageManager.PERMISSION_GRANTED,
        )
    }
    var permissionRequested by remember { mutableStateOf(false) }
    var cameraError by remember { mutableStateOf<String?>(null) }
    var torchOn by remember { mutableStateOf(false) }
    var camera by remember { mutableStateOf<Camera?>(null) }
    var maxZoom by remember { mutableFloatStateOf(1f) }
    var zoomRatio by remember { mutableFloatStateOf(1f) }
    var manualValue by remember { mutableStateOf("") }
    var manualError by remember { mutableStateOf<String?>(null) }
    var recentScans by remember { mutableStateOf<List<String>>(emptyList()) }
    var lastBarcode by remember { mutableStateOf<String?>(null) }
    var scanError by remember { mutableStateOf<String?>(null) }
    val lastHandledAt = remember { longArrayOf(0L) }

    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission(),
    ) { granted ->
        permissionRequested = true
        hasPermission = granted
    }

    val toneGenerator = remember {
        runCatching { ToneGenerator(AudioManager.STREAM_MUSIC, 75) }.getOrNull()
    }
    DisposableEffect(Unit) {
        onDispose {
            runCatching { toneGenerator?.release() }
        }
    }

    fun feedback() {
        if (currentSettings.soundEnabled) {
            runCatching {
                toneGenerator?.startTone(ToneGenerator.TONE_PROP_BEEP, 110)
            }
        }
        if (currentSettings.hapticsEnabled) {
            runCatching {
                val vibrator = context.getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
                if (vibrator?.hasVibrator() == true) {
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                        vibrator.vibrate(
                            VibrationEffect.createOneShot(
                                55L,
                                VibrationEffect.DEFAULT_AMPLITUDE,
                            ),
                        )
                    } else {
                        @Suppress("DEPRECATION")
                        vibrator.vibrate(55L)
                    }
                }
            }
        }
    }

    fun handleBarcode(rawValue: String) {
        val validation = BarcodeValidator.validate(rawValue)
        if (validation is BarcodeValidation.Invalid) {
            scanError = "Barcode tidak dikenali: ${validation.message}"
            return
        }
        val value = (validation as BarcodeValidation.Valid).barcode
        val now = System.currentTimeMillis()
        if (now - lastHandledAt[0] < 700L) return
        lastHandledAt[0] = now
        scanError = null
        lastBarcode = value
        feedback()
        if (currentSettings.continuousScan) {
            recentScans = (listOf(value) + recentScans).distinct().take(6)
        } else {
            currentOnBarcode(value)
        }
    }

    val previewView = remember {
        PreviewView(context).apply {
            layoutParams = ViewGroup.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.MATCH_PARENT,
            )
            scaleType = PreviewView.ScaleType.FILL_CENTER
            implementationMode = PreviewView.ImplementationMode.COMPATIBLE
        }
    }

    DisposableEffect(hasPermission) {
        if (!hasPermission) return@DisposableEffect onDispose { }
        val providerFuture = ProcessCameraProvider.getInstance(context)
        val mainExecutor = ContextCompat.getMainExecutor(context)
        val analysisExecutor = Executors.newSingleThreadExecutor()
        val scanner = BarcodeScanning.getClient(
            BarcodeScannerOptions.Builder()
                .setBarcodeFormats(RETAIL_FORMATS[0], *RETAIL_FORMATS.copyOfRange(1, RETAIL_FORMATS.size))
                .build(),
        )
        var provider: ProcessCameraProvider? = null

        val listener = Runnable {
            runCatching {
                provider = providerFuture.get()
                val preview = Preview.Builder()
                    .build()
                    .also { it.setSurfaceProvider(previewView.surfaceProvider) }
                val analysis = ImageAnalysis.Builder()
                    .setBackpressureStrategy(ImageAnalysis.STRATEGY_KEEP_ONLY_LATEST)
                    .build()
                analysis.setAnalyzer(
                    analysisExecutor,
                    BarcodeAnalyzer(
                        scanner = scanner,
                        mainExecutor = mainExecutor,
                        onBarcode = ::handleBarcode,
                    ),
                )
                provider?.unbindAll()
                val bound = provider?.bindToLifecycle(
                    lifecycleOwner,
                    CameraSelector.DEFAULT_BACK_CAMERA,
                    preview,
                    analysis,
                )
                camera = bound
                maxZoom = bound?.cameraInfo?.zoomState?.value?.maxZoomRatio?.coerceAtLeast(1f) ?: 1f
                zoomRatio = 1f
                cameraError = null
            }.onFailure {
                cameraError = "Kamera tidak dapat dibuka. Gunakan input manual di bawah."
            }
        }
        providerFuture.addListener(listener, mainExecutor)

        onDispose {
            runCatching { provider?.unbindAll() }
            provider = null
            camera = null
            torchOn = false
            analysisExecutor.shutdown()
            scanner.close()
        }
    }

    LaunchedEffect(camera, torchOn) {
        camera?.cameraControl?.enableTorch(torchOn)
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xFF07120E)),
    ) {
        if (hasPermission) {
            AndroidView(
                factory = { previewView },
                modifier = Modifier.fillMaxSize(),
            )
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .pointerInput(camera, maxZoom) {
                        awaitEachGesture {
                            val down = awaitFirstDown(requireUnconsumed = false)
                            var moved = false
                            while (true) {
                                val event = awaitPointerEvent()
                                val change = event.changes.firstOrNull { it.id == down.id }
                                    ?: break
                                if (event.calculateZoom() != 1f) {
                                    moved = true
                                    val cam = camera ?: continue
                                    val next = (zoomRatio * event.calculateZoom())
                                        .coerceIn(1f, maxZoom.coerceAtLeast(1f))
                                    zoomRatio = next
                                    cam.cameraControl.setZoomRatio(next)
                                }
                                if (change.positionChange().getDistance() > 10f) moved = true
                                if (!change.pressed) break
                            }
                            if (!moved) {
                                val cam = camera ?: return@awaitEachGesture
                                val point = previewView.meteringPointFactory.createPoint(
                                    down.position.x,
                                    down.position.y,
                                )
                                runCatching {
                                    cam.cameraControl.startFocusAndMetering(
                                        FocusMeteringAction.Builder(
                                            point,
                                            FocusMeteringAction.FLAG_AF or
                                                FocusMeteringAction.FLAG_AE,
                                        )
                                            .setAutoCancelDuration(3, TimeUnit.SECONDS)
                                            .build(),
                                    )
                                }
                            }
                        }
                    },
            )
        } else {
            PermissionContent(
                asked = permissionRequested,
                onRequest = { permissionLauncher.launch(Manifest.permission.CAMERA) },
                onOpenSettings = {
                    context.startActivity(
                        Intent(
                            Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
                            Uri.parse("package:${context.packageName}"),
                        ).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
                    )
                },
            )
        }

        Column(modifier = Modifier.fillMaxSize()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 10.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                OverlayIconButton(onClick = onBack) {
                    Icon(Icons.Rounded.ArrowBack, contentDescription = "Kembali")
                }
                Spacer(Modifier.weight(1f))
                Text(
                    text = "Scan barcode",
                    color = Color.White,
                    style = MaterialTheme.typography.titleMedium,
                )
                Spacer(Modifier.weight(1f))
                OverlayIconButton(
                    onClick = { torchOn = !torchOn },
                    enabled = hasPermission,
                ) {
                    Icon(
                        imageVector = if (torchOn) Icons.Rounded.FlashOn else Icons.Rounded.FlashOff,
                        contentDescription = if (torchOn) "Matikan lampu" else "Nyalakan lampu",
                    )
                }
            }

            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
                contentAlignment = Alignment.Center,
            ) {
                if (hasPermission) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth(0.78f)
                            .height(190.dp)
                            .border(
                                width = 2.dp,
                                color = Color.White.copy(alpha = 0.85f),
                                shape = RoundedCornerShape(26.dp),
                            ),
                    )
                    Column(
                        modifier = Modifier
                            .align(Alignment.Center)
                            .padding(top = 230.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        Text(
                            text = lastBarcode?.let { "Terbaca: $it" }
                                ?: "Arahkan kamera ke barcode produk",
                            color = Color.White,
                            style = MaterialTheme.typography.bodyMedium,
                            textAlign = TextAlign.Center,
                        )
                        Spacer(Modifier.height(4.dp))
                        Text(
                            text = "${"%.1f".format(zoomRatio)}× · pinch untuk zoom, " +
                                "sentuh untuk fokus",
                            color = Color.White.copy(alpha = 0.7f),
                            style = MaterialTheme.typography.labelSmall,
                        )
                        scanError?.let { message ->
                            Spacer(Modifier.height(6.dp))
                            Text(
                                text = message,
                                color = Color(0xFFFFB4AB),
                                style = MaterialTheme.typography.labelSmall,
                                textAlign = TextAlign.Center,
                            )
                        }
                    }
                }
                cameraError?.let { error ->
                    Surface(
                        modifier = Modifier.padding(20.dp),
                        shape = RoundedCornerShape(18.dp),
                        color = MaterialTheme.colorScheme.errorContainer,
                        contentColor = MaterialTheme.colorScheme.onErrorContainer,
                    ) {
                        Text(
                            text = error,
                            modifier = Modifier.padding(14.dp),
                            style = MaterialTheme.typography.bodySmall,
                        )
                    }
                }
            }

            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(topStart = 26.dp, topEnd = 26.dp),
                color = MaterialTheme.colorScheme.surface,
            ) {
                Column(
                    modifier = Modifier.padding(start = 16.dp, end = 16.dp, top = 14.dp, bottom = 18.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    if (settings.continuousScan) {
                        Text(
                            text = "Mode berkelanjutan aktif. Barcode baru masuk ke daftar tanpa " +
                                "meninggalkan kamera.",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        OutlinedTextField(
                            value = manualValue,
                            onValueChange = { input ->
                                manualValue = input.filter(Char::isLetterOrDigit).take(32)
                                manualError = null
                            },
                            modifier = Modifier.weight(1f),
                            singleLine = true,
                            label = { Text("Input barcode manual") },
                            placeholder = { Text("Contoh: 8998866200012") },
                            isError = manualError != null,
                            supportingText = {
                                if (manualError != null) {
                                    Text(manualError.orEmpty())
                                }
                            },
                            keyboardOptions = KeyboardOptions(
                                keyboardType = KeyboardType.Ascii,
                                imeAction = ImeAction.Search,
                            ),
                            keyboardActions = KeyboardActions(
                                onSearch = {
                                    val validation = BarcodeValidator.validate(manualValue)
                                    if (validation is BarcodeValidation.Invalid) {
                                        manualError = validation.message
                                    } else {
                                        keyboardController?.hide()
                                        val value = (validation as BarcodeValidation.Valid).barcode
                                        manualValue = ""
                                        currentOnBarcode(value)
                                    }
                                },
                            ),
                            trailingIcon = {
                                IconButton(
                                    onClick = {
                                        val validation = BarcodeValidator.validate(manualValue)
                                        if (validation is BarcodeValidation.Invalid) {
                                            manualError = validation.message
                                        } else {
                                            keyboardController?.hide()
                                            val value =
                                                (validation as BarcodeValidation.Valid).barcode
                                            manualValue = ""
                                            currentOnBarcode(value)
                                        }
                                    },
                                ) {
                                    Icon(
                                        Icons.Rounded.ArrowForward,
                                        contentDescription = "Cari barcode",
                                    )
                                }
                            },
                        )
                    }
                    if (recentScans.isNotEmpty()) {
                        Text(
                            text = "Terbaca di sesi ini",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        LazyRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            contentPadding = PaddingValues(end = 8.dp),
                        ) {
                            items(recentScans, key = { "scan-$it" }) { code ->
                                Surface(
                                    onClick = { currentOnBarcode(code) },
                                    shape = RoundedCornerShape(100.dp),
                                    color = MaterialTheme.colorScheme.primaryContainer,
                                    contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                    ) {
                                        Icon(
                                            Icons.Rounded.QrCodeScanner,
                                            contentDescription = null,
                                            modifier = Modifier.size(16.dp),
                                        )
                                        Spacer(Modifier.width(6.dp))
                                        Text(
                                            text = code,
                                            style = MaterialTheme.typography.labelMedium,
                                        )
                                    }
                                }
                            }
                        }
                    } else {
                        Text(
                            text = "Barcode diproses di perangkat dan tidak diunggah. " +
                                "Setelah terbaca, produk dibuka dengan sumber harga yang transparan.",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun OverlayIconButton(
    onClick: () -> Unit,
    enabled: Boolean = true,
    content: @Composable () -> Unit,
) {
    Surface(
        shape = CircleShape,
        color = Color.Black.copy(alpha = if (enabled) 0.42f else 0.2f),
        contentColor = Color.White,
    ) {
        IconButton(onClick = onClick, enabled = enabled) { content() }
    }
}

@Composable
private fun PermissionContent(
    asked: Boolean,
    onRequest: () -> Unit,
    onOpenSettings: () -> Unit,
) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .padding(24.dp),
        contentAlignment = Alignment.Center,
    ) {
        Surface(
            shape = RoundedCornerShape(26.dp),
            color = MaterialTheme.colorScheme.surface,
        ) {
            Column(
                modifier = Modifier.padding(22.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Icon(
                    Icons.Rounded.QrCodeScanner,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(44.dp),
                )
                Text(
                    text = "Izin kamera diperlukan",
                    style = MaterialTheme.typography.titleLarge,
                    textAlign = TextAlign.Center,
                )
                Text(
                    text = "Kamera dipakai hanya untuk membaca barcode secara lokal. " +
                        "Tidak ada foto yang diunggah otomatis.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center,
                )
                Spacer(Modifier.height(4.dp))
                Button(onClick = onRequest) { Text("Izinkan kamera") }
                if (asked) {
                    TextButton(onClick = onOpenSettings) {
                        Text("Buka pengaturan aplikasi")
                    }
                }
                Text(
                    text = "Anda tetap dapat mengetik barcode manual di bawah.",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center,
                )
            }
        }
    }
}

private class BarcodeAnalyzer(
    private val scanner: com.google.mlkit.vision.barcode.BarcodeScanner,
    private val mainExecutor: Executor,
    private val onBarcode: (String) -> Unit,
) : ImageAnalysis.Analyzer {
    private var lastValue: String? = null
    private var lastAt: Long = 0L

    override fun analyze(imageProxy: ImageProxy) {
        val mediaImage = imageProxy.image
        if (mediaImage == null) {
            imageProxy.close()
            return
        }
        val input = InputImage.fromMediaImage(mediaImage, imageProxy.imageInfo.rotationDegrees)
        scanner.process(input)
            .addOnSuccessListener(mainExecutor) { barcodes ->
                val now = System.currentTimeMillis()
                val value = barcodes.asSequence()
                    .mapNotNull { barcode -> barcode.rawValue?.trim() }
                    .firstOrNull { it.isNotEmpty() }
                    ?: return@addOnSuccessListener
                if (value != lastValue || now - lastAt > 2500L) {
                    lastValue = value
                    lastAt = now
                    onBarcode(value)
                }
            }
            .addOnCompleteListener { imageProxy.close() }
    }
}
