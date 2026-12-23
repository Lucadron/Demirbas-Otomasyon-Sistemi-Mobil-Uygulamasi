package com.dosayim.app.ui.camera

import com.dosayim.app.ui.components.RecordText
import android.Manifest
import android.content.Context
import android.util.Log
import android.util.Size
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.camera.core.*
import androidx.camera.core.resolutionselector.ResolutionSelector
import androidx.camera.core.resolutionselector.ResolutionStrategy
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.view.PreviewView
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.FlashOff
import androidx.compose.material.icons.rounded.FlashOn
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLifecycleOwner
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import com.google.mlkit.vision.barcode.BarcodeScanner
import com.google.mlkit.vision.barcode.BarcodeScannerOptions
import com.google.mlkit.vision.barcode.BarcodeScanning
import com.google.mlkit.vision.barcode.ZoomSuggestionOptions
import com.google.mlkit.vision.barcode.common.Barcode
import com.google.mlkit.vision.common.InputImage
import java.util.concurrent.Executors

/**
 * Tarama çerçevesinin (ve dolayısıyla okuma bölgesinin) genişliğinin ekrana oranı.
 * Hem ekrandaki kare çerçeve hem de görüntü analizindeki ROI bu oranı kullanır.
 */
private const val RETICLE_WIDTH_FRACTION = 0.7f

/**
 * Barkod okuma ekranı
 *
 * ML Kit + CameraX ile gelişmiş barkod tarama. Elektronik cihazların (notebook,
 * monitör, modem, sunucu, access point) üzerindeki küçük seri numarası
 * barkodlarını da okuyabilmek için şu özellikler eklenmiştir:
 *  - Otomatik yakınlaştırma (ML Kit auto-zoom): küçük/uzak barkodlara otomatik zoom
 *  - Dokunarak odaklama (tap-to-focus)
 *  - El feneri (torch) desteği
 *  - Elle yakınlaştırma (pinch-to-zoom ve zoom kaydırıcısı)
 *  - Yüksek çözünürlüklü analiz (1280x720 hedefli)
 *  - Tüm yaygın barkod türleri (Code39, Code128, EAN-13, QR, DataMatrix, PDF417 vb.)
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BarcodeScannerScreen(
    onBarcodeDetected: (String) -> Unit,
    onClose: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current

    var hasCameraPermission by remember {
        mutableStateOf(
            ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.CAMERA
            ) == android.content.pm.PackageManager.PERMISSION_GRANTED
        )
    }

    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { isGranted ->
        hasCameraPermission = isGranted
    }

    LaunchedEffect(Unit) {
        if (!hasCameraPermission) {
            permissionLauncher.launch(Manifest.permission.CAMERA)
        }
    }

    // Kamera kontrol durumu
    var camera by remember { mutableStateOf<Camera?>(null) }
    var torchEnabled by remember { mutableStateOf(false) }
    var zoomRatio by remember { mutableStateOf(1f) }
    var minZoom by remember { mutableStateOf(1f) }
    var maxZoom by remember { mutableStateOf(1f) }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { RecordText("Barkod Okut") },
                navigationIcon = {
                    IconButton(onClick = onClose) {
                        Icon(
                            imageVector = Icons.Rounded.Close,
                            contentDescription = "Kapat"
                        )
                    }
                },
                actions = {
                    if (hasCameraPermission) {
                        IconButton(
                            onClick = {
                                val target = !torchEnabled
                                camera?.cameraControl?.enableTorch(target)
                                torchEnabled = target
                            }
                        ) {
                            Icon(
                                imageVector = if (torchEnabled) Icons.Rounded.FlashOn else Icons.Rounded.FlashOff,
                                contentDescription = if (torchEnabled) "El fenerini kapat" else "El fenerini aç"
                            )
                        }
                    }
                }
            )
        }
    ) { paddingValues ->
        Box(
            modifier = modifier
                .fillMaxSize()
                .padding(paddingValues)
        ) {
            if (hasCameraPermission) {
                CameraPreview(
                    onBarcodeDetected = { barcode ->
                        onBarcodeDetected(barcode)
                        onClose()
                    },
                    onCameraReady = { boundCamera ->
                        camera = boundCamera
                        val zoomState = boundCamera.cameraInfo.zoomState.value
                        if (zoomState != null) {
                            minZoom = zoomState.minZoomRatio
                            maxZoom = zoomState.maxZoomRatio
                            zoomRatio = zoomState.zoomRatio
                        }
                    },
                    onZoomChanged = { ratio -> zoomRatio = ratio },
                    lifecycleOwner = lifecycleOwner,
                    context = context
                )

                // Tarama çerçevesi (reticle) - yalnızca bu karenin içindeki barkod okunur
                Box(
                    modifier = Modifier
                        .align(Alignment.Center)
                        .fillMaxWidth(RETICLE_WIDTH_FRACTION)
                        .aspectRatio(1f)
                        .border(
                            width = 2.dp,
                            color = Color.White.copy(alpha = 0.9f),
                            shape = MaterialTheme.shapes.medium
                        )
                )

                // Alt kontrol paneli: yardım metni + zoom kaydırıcısı
                Column(
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .fillMaxWidth()
                        .padding(24.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    if (maxZoom > minZoom) {
                        Card(
                            colors = CardDefaults.cardColors(
                                containerColor = MaterialTheme.colorScheme.surface.copy(alpha = 0.9f)
                            )
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 16.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                RecordText(
                                    text = "Zoom",
                                    style = MaterialTheme.typography.labelMedium
                                )
                                Slider(
                                    value = zoomRatio.coerceIn(minZoom, maxZoom),
                                    onValueChange = { value ->
                                        zoomRatio = value
                                        camera?.cameraControl?.setZoomRatio(value)
                                    },
                                    valueRange = minZoom..maxZoom,
                                    modifier = Modifier
                                        .weight(1f)
                                        .padding(horizontal = 12.dp)
                                )
                                RecordText(
                                    text = String.format("%.1fx", zoomRatio),
                                    style = MaterialTheme.typography.labelMedium
                                )
                            }
                        }
                        Spacer(modifier = Modifier.height(12.dp))
                    }

                    Card(
                        colors = CardDefaults.cardColors(
                            containerColor = MaterialTheme.colorScheme.surface.copy(alpha = 0.9f)
                        )
                    ) {
                        RecordText(
                            text = "Barkodu çerçeveye getirin • odaklamak için ekrana dokunun",
                            style = MaterialTheme.typography.bodyMedium,
                            modifier = Modifier.padding(16.dp)
                        )
                    }
                }
            } else {
                // İzin verilmedi
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(16.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center
                ) {
                    RecordText(
                        text = "Kamera İzni Gerekli",
                        style = MaterialTheme.typography.headlineSmall
                    )
                    Spacer(modifier = Modifier.height(16.dp))
                    RecordText(
                        text = "Barkod okumak için kamera izni vermelisiniz",
                        style = MaterialTheme.typography.bodyLarge
                    )
                    Spacer(modifier = Modifier.height(16.dp))
                    Button(onClick = { permissionLauncher.launch(Manifest.permission.CAMERA) }) {
                        RecordText("İzin Ver")
                    }
                }
            }
        }
    }
}

/**
 * CameraX ile kamera önizleme ve ML Kit barkod tarama.
 *
 * Auto-zoom, dokunarak odaklama ve elle yakınlaştırma (pinch) kontrollerini kurar.
 */
@Composable
private fun CameraPreview(
    onBarcodeDetected: (String) -> Unit,
    onCameraReady: (Camera) -> Unit,
    onZoomChanged: (Float) -> Unit,
    lifecycleOwner: androidx.lifecycle.LifecycleOwner,
    context: Context
) {
    val cameraProviderFuture = remember { ProcessCameraProvider.getInstance(context) }

    AndroidView(
        factory = { ctx ->
            val previewView = PreviewView(ctx)
            val executor = ContextCompat.getMainExecutor(ctx)

            cameraProviderFuture.addListener({
                val cameraProvider = cameraProviderFuture.get()

                // Preview use case
                val preview = Preview.Builder().build().also {
                    it.setSurfaceProvider(previewView.surfaceProvider)
                }

                // ML Kit auto-zoom: barkod algılandı ama çok küçük/uzaksa otomatik yakınlaştırır
                val cameraControlHolder = CameraControlHolder()
                val barcodeScanner = createBarcodeScanner(cameraControlHolder)

                // Yüksek çözünürlüklü analiz -> küçük barkodların okunabilirliği artar
                val resolutionSelector = ResolutionSelector.Builder()
                    .setResolutionStrategy(
                        ResolutionStrategy(
                            Size(1280, 720),
                            ResolutionStrategy.FALLBACK_RULE_CLOSEST_HIGHER_THEN_LOWER
                        )
                    )
                    .build()

                val imageAnalysis = ImageAnalysis.Builder()
                    .setBackpressureStrategy(ImageAnalysis.STRATEGY_KEEP_ONLY_LATEST)
                    .setResolutionSelector(resolutionSelector)
                    .build()
                    .also {
                        it.setAnalyzer(
                            Executors.newSingleThreadExecutor(),
                            BarcodeAnalyzer(barcodeScanner, RETICLE_WIDTH_FRACTION, onBarcodeDetected)
                        )
                    }

                // Arka kamera (odak/zoom yetenekleri daha iyi)
                val cameraSelector = CameraSelector.DEFAULT_BACK_CAMERA

                try {
                    cameraProvider.unbindAll()
                    val camera = cameraProvider.bindToLifecycle(
                        lifecycleOwner,
                        cameraSelector,
                        preview,
                        imageAnalysis
                    )
                    cameraControlHolder.cameraControl = camera.cameraControl
                    onCameraReady(camera)

                    setupTouchControls(previewView, camera, onZoomChanged)
                } catch (e: Exception) {
                    Log.e("BarcodeScannerScreen", "Camera binding failed", e)
                }
            }, executor)

            previewView
        },
        modifier = Modifier.fillMaxSize()
    )
}

/**
 * Dokunarak odaklama (tap-to-focus) ve iki parmakla yakınlaştırma (pinch-to-zoom).
 */
private fun setupTouchControls(
    previewView: PreviewView,
    camera: Camera,
    onZoomChanged: (Float) -> Unit
) {
    val scaleGestureDetector = android.view.ScaleGestureDetector(
        previewView.context,
        object : android.view.ScaleGestureDetector.SimpleOnScaleGestureListener() {
            override fun onScale(detector: android.view.ScaleGestureDetector): Boolean {
                val currentZoom = camera.cameraInfo.zoomState.value?.zoomRatio ?: 1f
                val newZoom = currentZoom * detector.scaleFactor
                camera.cameraControl.setZoomRatio(newZoom)
                val applied = camera.cameraInfo.zoomState.value?.zoomRatio ?: newZoom
                onZoomChanged(applied)
                return true
            }
        }
    )

    previewView.setOnTouchListener { view, event ->
        scaleGestureDetector.onTouchEvent(event)

        if (event.action == android.view.MotionEvent.ACTION_UP &&
            event.pointerCount == 1
        ) {
            view.performClick()
            val factory = previewView.meteringPointFactory
            val point = factory.createPoint(event.x, event.y)
            val action = FocusMeteringAction.Builder(point, FocusMeteringAction.FLAG_AF)
                .setAutoCancelDuration(3, java.util.concurrent.TimeUnit.SECONDS)
                .build()
            camera.cameraControl.startFocusAndMetering(action)
        }
        true
    }
}

/**
 * ML Kit'e verilecek zoom önerilerini uygulayabilmek için CameraControl'ü tutan sarmalayıcı.
 * Tarayıcı, kamera bağlanmadan önce oluşturulduğundan referans sonradan doldurulur.
 */
private class CameraControlHolder {
    @Volatile
    var cameraControl: CameraControl? = null
}

/**
 * ML Kit barkod tarayıcı oluşturur.
 *
 * Tüm yaygın 1D ve 2D barkod türlerini okur ve küçük/uzak barkodlar için
 * ML Kit auto-zoom özelliğini etkinleştirir.
 */
private fun createBarcodeScanner(cameraControlHolder: CameraControlHolder): BarcodeScanner {
    val zoomCallback = ZoomSuggestionOptions.ZoomCallback { zoomRatio ->
        val control = cameraControlHolder.cameraControl ?: return@ZoomCallback false
        control.setZoomRatio(zoomRatio)
        true
    }

    val options = BarcodeScannerOptions.Builder()
        .setBarcodeFormats(
            Barcode.FORMAT_QR_CODE,
            Barcode.FORMAT_CODE_128,
            Barcode.FORMAT_CODE_39,
            Barcode.FORMAT_CODE_93,
            Barcode.FORMAT_CODABAR,
            Barcode.FORMAT_EAN_8,
            Barcode.FORMAT_EAN_13,
            Barcode.FORMAT_UPC_A,
            Barcode.FORMAT_UPC_E,
            Barcode.FORMAT_ITF,
            Barcode.FORMAT_AZTEC,
            Barcode.FORMAT_DATA_MATRIX,
            Barcode.FORMAT_PDF417
        )
        .setZoomSuggestionOptions(
            ZoomSuggestionOptions.Builder(zoomCallback)
                .setMaxSupportedZoomRatio(5.0f)
                .build()
        )
        .build()

    return BarcodeScanning.getClient(options)
}

/**
 * Image analyzer for barcode detection.
 *
 * Her kareyi (KEEP_ONLY_LATEST sayesinde yalnızca en güncelini) analiz eder;
 * yapay bir gecikme uygulamaz, böylece algılama mümkün olduğunca hızlıdır.
 */
private class BarcodeAnalyzer(
    private val barcodeScanner: BarcodeScanner,
    private val roiWidthFraction: Float,
    private val onBarcodeDetected: (String) -> Unit
) : ImageAnalysis.Analyzer {

    @Volatile
    private var isProcessing = false

    @Volatile
    private var detected = false

    @androidx.camera.core.ExperimentalGetImage
    override fun analyze(imageProxy: ImageProxy) {
        if (isProcessing || detected) {
            imageProxy.close()
            return
        }

        isProcessing = true

        val mediaImage = imageProxy.image
        if (mediaImage != null) {
            val rotation = imageProxy.imageInfo.rotationDegrees

            // ML Kit, döndürme uygulandıktan sonraki (dik) koordinatları döndürür.
            val uprightWidth = if (rotation == 90 || rotation == 270) imageProxy.height else imageProxy.width
            val uprightHeight = if (rotation == 90 || rotation == 270) imageProxy.width else imageProxy.height

            // Ekrandaki kare çerçeveye karşılık gelen, görüntünün ortasındaki kare okuma bölgesi (ROI)
            val side = roiWidthFraction * uprightWidth
            val roiLeft = (uprightWidth - side) / 2f
            val roiTop = (uprightHeight - side) / 2f
            val roiRight = roiLeft + side
            val roiBottom = roiTop + side

            val image = InputImage.fromMediaImage(mediaImage, rotation)

            barcodeScanner.process(image)
                .addOnSuccessListener { barcodes ->
                    for (barcode in barcodes) {
                        if (detected) break

                        // Yalnızca çerçeve (ROI) içindeki barkodları kabul et.
                        // Böylece cihaz üzerinde birden fazla barkod varsa, kullanıcının
                        // kareye hizaladığı barkod okunur.
                        val box = barcode.boundingBox ?: continue
                        val centerX = box.exactCenterX()
                        val centerY = box.exactCenterY()
                        if (centerX < roiLeft || centerX > roiRight ||
                            centerY < roiTop || centerY > roiBottom
                        ) {
                            continue
                        }

                        barcode.rawValue?.let { value ->
                            if (value.isNotBlank() && !detected) {
                                detected = true
                                onBarcodeDetected(value)
                                return@addOnSuccessListener
                            }
                        }
                    }
                }
                .addOnFailureListener { e ->
                    Log.e("BarcodeAnalyzer", "Barcode detection failed", e)
                }
                .addOnCompleteListener {
                    isProcessing = false
                    imageProxy.close()
                }
        } else {
            isProcessing = false
            imageProxy.close()
        }
    }
}
