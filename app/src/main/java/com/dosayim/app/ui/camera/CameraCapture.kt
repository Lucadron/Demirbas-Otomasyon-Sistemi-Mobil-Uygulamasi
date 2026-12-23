package com.dosayim.app.ui.camera

import com.dosayim.app.ui.components.RecordText
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.rounded.PhotoLibrary
import androidx.compose.ui.graphics.Color
import android.graphics.Bitmap
import android.net.Uri
import androidx.camera.core.*
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.view.PreviewView
import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CameraAlt
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLifecycleOwner
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import java.io.File
import java.util.*

@Composable
fun CameraCapture(
    onImageCaptured: (Uri, Bitmap?) -> Unit,
    onError: (ImageCaptureException) -> Unit,
    onClose: () -> Unit = {},
    onGallery: (() -> Unit)? = null,
    highResolution: Boolean = false,
    captureButtonText: String? = null
) {
    val reportError by rememberUpdatedState(onError)
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current

    var imageCapture: ImageCapture? by remember { mutableStateOf(null) }
    val executor = remember { ContextCompat.getMainExecutor(context) }

    var taking by remember { mutableStateOf(false) }
    var provider by remember { mutableStateOf<ProcessCameraProvider?>(null) }
    var active by remember { mutableStateOf(true) }
    DisposableEffect(Unit) {
        onDispose {
            active = false
            provider?.unbindAll()
        }
    }

    Box(modifier = Modifier.fillMaxSize().background(Color.Black)) {
        AndroidView(
            factory = { ctx ->
                val previewView = PreviewView(ctx)
                val cameraProviderFuture = ProcessCameraProvider.getInstance(ctx)

                cameraProviderFuture.addListener({
                    if (!active) return@addListener
                    val cameraProvider = try {
                        cameraProviderFuture.get()
                    } catch (e: Exception) {
                        onError(ImageCaptureException(ImageCapture.ERROR_UNKNOWN, "KAMERA AÇILAMADI", e))
                        return@addListener
                    }
                    provider = cameraProvider

                    val preview = Preview.Builder().build().also {
                        it.setSurfaceProvider(previewView.surfaceProvider)
                    }

                    imageCapture = if (highResolution) {
                        // AI analizi için yüksek çözünürlüklü, okunabilir kare
                        ImageCapture.Builder()
                            .setCaptureMode(ImageCapture.CAPTURE_MODE_MAXIMIZE_QUALITY)
                            .setTargetResolution(android.util.Size(1280, 960))
                            .setJpegQuality(85)
                            .build()
                    } else {
                        // Thumbnail: düşük çözünürlük, maksimum sıkıştırma
                        ImageCapture.Builder()
                            .setCaptureMode(ImageCapture.CAPTURE_MODE_MINIMIZE_LATENCY)
                            .setTargetResolution(android.util.Size(320, 240)) // iPhone Small boyutu
                            .setJpegQuality(30) // Minimum kalite - maksimum sıkıştırma
                            .build()
                    }

                    val cameraSelector = CameraSelector.DEFAULT_BACK_CAMERA

                    try {
                        cameraProvider.unbindAll()
                        cameraProvider.bindToLifecycle(
                            lifecycleOwner,
                            cameraSelector,
                            preview,
                            imageCapture
                        )
                    } catch (e: Exception) {
                        onError(ImageCaptureException(ImageCapture.ERROR_UNKNOWN, "KAMERA AÇILAMADI", e))
                    }
                }, executor)

                previewView
            },
            modifier = Modifier.fillMaxSize()
        )

        // Close button
        IconButton(
            onClick = onClose,
            modifier = Modifier
                .align(Alignment.TopEnd)
                .padding(16.dp)
                .background(Color.Black.copy(alpha = 0.5f), CircleShape)
        ) {
            Icon(
                imageVector = Icons.Rounded.Close,
                contentDescription = "Kapat",
                tint = Color.White,
                modifier = Modifier.size(32.dp)
            )
        }

        // Bilgi metni (örn. AI tanımlama için)
        if (captureButtonText != null) {
            Surface(
                color = MaterialTheme.colorScheme.surface.copy(alpha = 0.85f),
                shape = MaterialTheme.shapes.medium,
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .padding(top = 16.dp, start = 12.dp, end = 72.dp)
            ) {
                RecordText(
                    text = captureButtonText,
                    style = MaterialTheme.typography.bodyMedium,
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)
                )
            }
        }

        if (onGallery != null) {
            FilledTonalIconButton(
                onClick = onGallery,
                enabled = !taking,
                modifier = Modifier.align(Alignment.BottomStart).padding(start = 26.dp, bottom = 42.dp).size(52.dp)
            ) {
                Icon(Icons.Rounded.PhotoLibrary, "GALERİDEN SEÇ")
            }
        }

        IconButton(
            enabled = imageCapture != null && !taking,
            onClick = {
                taking = true
                val photoFile = try {
                    File.createTempFile("TEMP_CAMERA_", ".jpg", context.cacheDir)
                } catch (e: java.io.IOException) {
                    taking = false
                    reportError(ImageCaptureException(ImageCapture.ERROR_FILE_IO, "FOTOĞRAF KAYDEDİLEMEDİ", e))
                    return@IconButton
                }
                val outputOptions = ImageCapture.OutputFileOptions.Builder(photoFile).build()

                imageCapture?.takePicture(
                    outputOptions,
                    executor,
                    object : ImageCapture.OnImageSavedCallback {
                        override fun onImageSaved(output: ImageCapture.OutputFileResults) {
                            if (!active) {
                                photoFile.delete()
                                return
                            }
                            val savedUri = Uri.fromFile(photoFile)
                            onImageCaptured(savedUri, null)
                        }

                        override fun onError(exception: ImageCaptureException) {
                            photoFile.delete()
                            if (active) reportError(exception)
                        }
                    }
                )
            },
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(bottom = 32.dp)
                .size(72.dp)
                .border(3.dp, Color.White, CircleShape)
                .padding(6.dp)
                .background(Color.White, CircleShape)
        ) {
            if (taking) CircularProgressIndicator(Modifier.size(26.dp))
            else Icon(Icons.Rounded.CameraAlt, "FOTOĞRAF ÇEK", Modifier.size(28.dp), tint = Color(0xFF0B3543))
        }
    }
}
