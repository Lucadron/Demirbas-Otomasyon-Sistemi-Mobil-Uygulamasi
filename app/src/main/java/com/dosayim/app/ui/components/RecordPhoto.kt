package com.dosayim.app.ui.components

import android.Manifest
import android.content.pm.PackageManager
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.core.content.ContextCompat
import coil.compose.AsyncImage
import com.dosayim.app.ui.camera.CameraCapture
import com.dosayim.app.ui.screens.FullScreenImageViewer
import com.dosayim.app.utils.ImageUtils
import java.io.File
import kotlinx.coroutines.*

@Composable
fun RecordPhoto(
    imagePath: String,
    onSelected: (String) -> Unit,
    onRemove: () -> Unit,
    onIdentify: (() -> Unit)? = null,
    enabled: Boolean = true
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var camera by remember { mutableStateOf(false) }
    var preview by remember { mutableStateOf(false) }
    var importing by remember { mutableStateOf(false) }
    val selected by rememberUpdatedState(onSelected)

    fun notifyUser(message: String) = Toast.makeText(context, message, Toast.LENGTH_LONG).show()
    val permission = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        if (granted) camera = true else notifyUser("KAMERA İZNİ VERİLMEDİ. GALERİDEN SEÇEBİLİRSİNİZ.")
    }
    val picker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null) scope.launch {
            importing = true
            try {
                val path = withContext(Dispatchers.IO) { ImageUtils.copyPickedPhoto(context, uri) }
                selected(path)
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
                notifyUser("FOTOĞRAF OKUNAMADI. BAŞKA BİR GÖRSEL SEÇİN.")
            } finally {
                importing = false
            }
        }
    }
    val openGallery = {
        camera = false
        picker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
    }
    val colors = MaterialTheme.colorScheme
    Surface(shape = MaterialTheme.shapes.large, border = BorderStroke(1.dp, colors.outlineVariant)) {
        Column(Modifier.fillMaxWidth().padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Rounded.Image, null, tint = colors.primary)
                RecordText("FOTOĞRAF", Modifier.padding(start = 8.dp).weight(1f),
                    style = MaterialTheme.typography.titleSmall)
                if (imagePath.isNotEmpty()) {
                    IconButton(onClick = onRemove, enabled = enabled) {
                        Icon(Icons.Rounded.DeleteOutline, "FOTOĞRAFI KALDIR", tint = colors.error)
                    }
                }
            }
            if (imagePath.isNotEmpty()) {
                Box(Modifier.fillMaxWidth().height(176.dp).clip(MaterialTheme.shapes.medium)
                    .background(colors.surfaceVariant).clickable { preview = true }) {
                    AsyncImage(model = File(imagePath), contentDescription = "FOTOĞRAFI BÜYÜT",
                        contentScale = ContentScale.Fit, modifier = Modifier.fillMaxSize())
                    Icon(Icons.Rounded.OpenInFull, null, Modifier.align(Alignment.BottomEnd).padding(8.dp)
                        .background(Color.Black.copy(alpha = 0.5f), CircleShape).padding(8.dp).size(18.dp), Color.White)
                }
            }
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FilledTonalButton(
                    modifier = Modifier.weight(1f).heightIn(min = 48.dp),
                    enabled = enabled, contentPadding = PaddingValues(6.dp),
                    onClick = {
                        if (ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) ==
                            PackageManager.PERMISSION_GRANTED) camera = true
                        else permission.launch(Manifest.permission.CAMERA)
                    }
                ) {
                    Icon(Icons.Rounded.PhotoCamera, null, Modifier.size(19.dp))
                    RecordText(" KAMERA", style = MaterialTheme.typography.labelMedium)
                }
                OutlinedButton(
                    modifier = Modifier.weight(1.35f).heightIn(min = 48.dp),
                    enabled = enabled, contentPadding = PaddingValues(6.dp),
                    onClick = openGallery
                ) {
                    Icon(Icons.Rounded.PhotoLibrary, "GALERİDEN SEÇ", Modifier.size(19.dp))
                    RecordText(" GALERİ", style = MaterialTheme.typography.labelMedium)
                }
            }
            if (onIdentify != null) {
                TextButton(onClick = onIdentify, enabled = enabled, modifier = Modifier.fillMaxWidth()) {
                    Icon(Icons.Rounded.AutoAwesome, null, Modifier.size(18.dp))
                    RecordText(" CİHAZI TANIMLA")
                }
            }
        }
    }

    if (camera) Dialog(onDismissRequest = { camera = false },
        properties = DialogProperties(usePlatformDefaultWidth = false, dismissOnClickOutside = false)) {
        CameraCapture(
            onImageCaptured = { uri, _ ->
                camera = false
                uri.path?.let { selected(it) }
            },
            onGallery = openGallery,
            onClose = { camera = false },
            onError = {
                camera = false
                notifyUser(if (it.imageCaptureError == androidx.camera.core.ImageCapture.ERROR_FILE_IO)
                    "FOTOĞRAF KAYDEDİLEMEDİ" else "KAMERA AÇILAMADI")
            }
        )
    }
    if (importing) Dialog(onDismissRequest = {}) {
        Surface(shape = MaterialTheme.shapes.large) {
            Row(Modifier.padding(20.dp), verticalAlignment = Alignment.CenterVertically) {
                CircularProgressIndicator(Modifier.size(24.dp))
                RecordText(" FOTOĞRAF HAZIRLANIYOR", style = MaterialTheme.typography.labelMedium)
            }
        }
    }
    if (preview && imagePath.isNotEmpty()) FullScreenImageViewer(imagePath) { preview = false }
}
