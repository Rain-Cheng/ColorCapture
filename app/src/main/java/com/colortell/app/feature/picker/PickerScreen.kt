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
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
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
    val photoPicker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null) vm.onImageSelected(uri)
    }
    Column {
        Button(onClick = { photoPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) }) {
            Text("选择图片")
        }
        Spacer(Modifier.height(12.dp))
        vm.imageUri?.let { uri ->
            AsyncImage(
                model = uri,
                contentDescription = null,
                contentScale = ContentScale.Fit,
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
                    .pointerInput(uri) {
                        detectTapGestures { offset ->
                            // ContentScale.Fit 下先换算出图片实际绘制区域，再映射为内容分数
                            fitTapFraction(
                                containerWidth = size.width.toFloat(),
                                containerHeight = size.height.toFloat(),
                                imageWidth = vm.imageWidth.toFloat(),
                                imageHeight = vm.imageHeight.toFloat(),
                                offsetX = offset.x,
                                offsetY = offset.y,
                            )?.let { (fx, fy) -> vm.pickAt(fx, fy) }
                        }
                    }
            )
        }
        vm.pickedColor?.let { PickedColorCard(it) }
        if (vm.dominantPalette.isNotEmpty()) {
            Text("主色板", style = MaterialTheme.typography.titleSmall, modifier = Modifier.padding(top = 12.dp))
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.padding(top = 8.dp)) {
                items(vm.dominantPalette) { rgb ->
                    ColorChip(rgb.toHex(), size = 52.dp, onClick = { vm.useColor(rgb) })
                }
            }
        }
    }
}

@Composable
private fun PickedColorCard(rgb: Rgb) {
    Card(modifier = Modifier.fillMaxWidth().padding(top = 12.dp)) {
        Row(Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
            ColorChip(rgb.toHex())
            Spacer(Modifier.width(12.dp))
            Column {
                Text(rgb.toHex(), style = MaterialTheme.typography.titleMedium)
                Text("RGB ${rgb.r}, ${rgb.g}, ${rgb.b}", style = MaterialTheme.typography.bodySmall)
            }
        }
    }
}

@Composable
private fun CameraPickerSection(vm: PickerViewModel) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    var hasPermission by remember {
        mutableStateOf(
            ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED
        )
    }
    val permissionLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        hasPermission = granted
        vm.cameraDenied = !granted
    }

    // 从系统设置授权后返回，ON_RESUME 重新校验权限
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                val granted = ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) ==
                    PackageManager.PERMISSION_GRANTED
                hasPermission = granted
                vm.cameraDenied = !granted
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    if (!hasPermission) {
        // 未授权时不组合 AndroidView，避免 CameraX 在无权限时绑定进入错误态
        DisposableEffect(Unit) {
            permissionLauncher.launch(Manifest.permission.CAMERA)
            onDispose { }
        }
        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            Text("需要相机权限才能使用实时取色\n请在系统设置中允许后重启应用")
        }
        return
    }

    val analysisExecutor = remember { Executors.newSingleThreadExecutor() }
    val cameraProviderRef = remember { mutableStateOf<ProcessCameraProvider?>(null) }
    // 页面离开标记：provider future 可能在离开后才完成，需防止迟到的绑定泄漏相机
    val disposedFlag = remember { BooleanArray(1) }
    DisposableEffect(Unit) {
        onDispose {
            // 离开页面时释放相机会话，避免后台持续占用相机
            disposedFlag[0] = true
            cameraProviderRef.value?.unbindAll()
            analysisExecutor.shutdown()
        }
    }

    Box(Modifier.fillMaxSize().clickable { vm.cameraColor?.let(vm::useColor) }) {
        AndroidView(
            factory = { ctx ->
                val previewView = PreviewView(ctx)
                val providerFuture = ProcessCameraProvider.getInstance(ctx)
                providerFuture.addListener({
                    val provider = providerFuture.get()
                    // 页面已离开才拿到 provider：不再绑定，直接解绑释放
                    if (disposedFlag[0]) {
                        provider.unbindAll()
                        return@addListener
                    }
                    cameraProviderRef.value = provider
                    val preview = Preview.Builder().build().also { it.setSurfaceProvider(previewView.surfaceProvider) }
                    val analysis = ImageAnalysis.Builder()
                        .setBackpressureStrategy(ImageAnalysis.STRATEGY_KEEP_ONLY_LATEST)
                        .build()
                        .also { a ->
                            // 去抖缓存局限在本次绑定的闭包内，避免跨会话共享
                            var lastRgb: Rgb? = null
                            a.setAnalyzer(analysisExecutor) { image ->
                                analyzeCenterPixel(image) { rgb ->
                                    if (lastRgb != rgb) {
                                        lastRgb = rgb
                                        vm.onCameraFrame(rgb)
                                    }
                                }
                            }
                        }
                    provider.unbindAll()
                    provider.bindToLifecycle(
                        lifecycleOwner,
                        CameraSelector.DEFAULT_BACK_CAMERA,
                        preview,
                        analysis,
                    )
                }, ContextCompat.getMainExecutor(ctx))
                previewView
            },
            modifier = Modifier.fillMaxSize(),
        )
        // 中心取色环 + 实时色卡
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

/** 读取预览帧中心像素的近似 RGB（YUV_420_888 → RGB，BT.601 limited-range） */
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
        // 多数相机流输出 limited-range（Y∈16..235），先做 1.164*(y-16) 缩放
        val yScaled = 1.164 * (y - 16)
        val r = (yScaled + 1.596 * (v - 128)).roundToInt().coerceIn(0, 255)
        val g = (yScaled - 0.813 * (v - 128) - 0.391 * (u - 128)).roundToInt().coerceIn(0, 255)
        val b = (yScaled + 2.018 * (u - 128)).roundToInt().coerceIn(0, 255)
        onColor(Rgb(r, g, b))
    } finally {
        image.close()
    }
}
