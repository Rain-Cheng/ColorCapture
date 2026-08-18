package com.colortell.app.feature.picker

import android.Manifest
import android.content.pm.PackageManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.camera.core.CameraSelector
import androidx.camera.core.ImageAnalysis
import androidx.camera.core.ImageProxy
import androidx.camera.core.Preview
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.view.PreviewView
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import androidx.lifecycle.viewmodel.compose.viewModel
import coil.compose.AsyncImage
import com.colortell.app.core.color.Rgb
import com.colortell.app.ui.components.ColorChip
import java.util.concurrent.Executors
import kotlin.math.roundToInt

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PickerScreen(onNavigate: (String) -> Unit = {}) {
    val vm: PickerViewModel = viewModel()
    var tab by remember { mutableIntStateOf(0) }

    Column(Modifier.fillMaxSize().padding(16.dp)) {
        TabRow(selectedTabIndex = tab) {
            Tab(selected = tab == 0, onClick = { tab = 0 }, text = { Text("图片取色") })
            Tab(selected = tab == 1, onClick = { tab = 1 }, text = { Text("相机取色") })
        }
        Spacer(Modifier.height(12.dp))
        if (tab == 0) ImagePickerSection(vm) else CameraPickerSection(vm)
    }
}

@Composable
private fun ImagePickerSection(vm: PickerViewModel) {
    val context = LocalContext.current
    val photoPicker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null) vm.loadImageFromPicker(uri.toString())
    }
    Column {
        Button(onClick = { photoPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) }) {
            Text("选择图片")
        }
        Spacer(Modifier.height(12.dp))
        vm.uiState.value.previewImageUri?.let { uriString ->
            AsyncImage(
                model = uriString,
                contentDescription = null,
                contentScale = ContentScale.Fit,
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
                    .pointerInput(uriString) {
                        detectTapGestures { offset ->
                            vm.pickColorAt(offset.x / size.width, offset.y / size.height, uriString)
                        }
                    }
            )
        }
        vm.uiState.value.selectedPixelColor.let { PickedColorCard(it) }
        if (vm.uiState.value.dominantColors.isNotEmpty()) {
            Text("主色板", style = MaterialTheme.typography.titleSmall, modifier = Modifier.padding(top = 12.dp))
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.padding(top = 8.dp)) {
                items(vm.uiState.value.dominantColors) { hex ->
                    ColorChip(hex, size = 52.dp, onClick = { vm.useColor(hex) })
                }
            }
        }
    }
}

@Composable
private fun PickedColorCard(hex: String) {
    Card(modifier = Modifier.fillMaxWidth().padding(top = 12.dp)) {
        Row(Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
            ColorChip(hex)
            Spacer(Modifier.width(12.dp))
            Column {
                Text(hex, style = MaterialTheme.typography.titleMedium)
            }
        }
    }
}

@Composable
private fun CameraPickerSection(vm: PickerViewModel) {
    val context = LocalContext.current
    val analysisExecutor = remember { Executors.newSingleThreadExecutor() }
    val permissionLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        vm.cameraDenied = !granted
    }
    DisposableEffect(Unit) {
        if (ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) != PackageManager.PERMISSION_GRANTED) {
            permissionLauncher.launch(Manifest.permission.CAMERA)
        }
        onDispose { analysisExecutor.shutdown() }
    }

    if (vm.cameraDenied) {
        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            Text("需要相机权限才能使用实时取色\n请在系统设置中允许后重启应用")
        }
        return
    }

    Box(Modifier.fillMaxSize()) {
        AndroidView(
            factory = { ctx ->
                val previewView = PreviewView(ctx)
                val providerFuture = ProcessCameraProvider.getInstance(ctx)
                providerFuture.addListener({
                    val provider = providerFuture.get()
                    val preview = Preview.Builder().build().also { it.setSurfaceProvider(previewView.surfaceProvider) }
                    val analysis = ImageAnalysis.Builder()
                        .setBackpressureStrategy(ImageAnalysis.STRATEGY_KEEP_ONLY_LATEST)
                        .build()
                        .also { a -> a.setAnalyzer(analysisExecutor) { image -> analyzeCenterPixel(image, vm::onCameraFrame) } }
                    provider.unbindAll()
                    provider.bindToLifecycle(
                        context as androidx.lifecycle.LifecycleOwner,
                        CameraSelector.DEFAULT_BACK_CAMERA,
                        preview,
                        analysis,
                    )
                }, ContextCompat.getMainExecutor(ctx))
                previewView
            },
            modifier = Modifier.fillMaxSize(),
        )
        // Center color ring + real-time color card
        vm.cameraColor?.let { rgb ->
            Column(Modifier.align(Alignment.BottomCenter).padding(24.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                ColorChip(rgb.toHex(), size = 72.dp)
                Spacer(Modifier.height(8.dp))
                Surface(shape = RoundedCornerShape(12.dp)) {
                    Text(rgb.toHex(), modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp))
                }
            }
        }
    }
}

/** Read approximate RGB of the center pixel of the preview frame (YUV_420_888 to RGB) */
private var lastRgb: Rgb? = null
private fun analyzeCenterPixel(image: ImageProxy, onColor: (Rgb) -> Unit) {
    try {
        val yPlane = image.planes[0]
        val uPlane = image.planes[1]
        val vPlane = image.planes[2]
        val cx = image.width / 2
        val cy = image.height / 2
        val yuvIndex = cy * yPlane.rowStride + cx * yPlane.pixelStride
        val y = yPlane.buffer.get(yuvIndex).toInt() and 0xFF
        val uvIndex = (cy / 2) * uPlane.rowStride + (cx / 2) * uPlane.pixelStride
        val u = uPlane.buffer.get(uvIndex).toInt() and 0xFF
        val v = vPlane.buffer.get(uvIndex).toInt() and 0xFF
        val r = (y + 1.402 * (v - 128)).roundToInt().coerceIn(0, 255)
        val g = (y - 0.344 * (u - 128) - 0.714 * (v - 128)).roundToInt().coerceIn(0, 255)
        val b = (y + 1.772 * (u - 128)).roundToInt().coerceIn(0, 255)
        val rgb = Rgb(r, g, b)
        if (lastRgb != rgb) {
            lastRgb = rgb
            onColor(rgb)
        }
    } finally {
        image.close()
    }
}
