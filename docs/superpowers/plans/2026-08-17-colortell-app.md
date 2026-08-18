# ColorTell 色彩助手 App 实施计划

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development (recommended) or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** 实现一款离线 Android 色彩助手 App（取色器 / 配色与色板收藏 / 专业颜色工具 / 内置色库），基于设计文档 `docs/superpowers/specs/2026-08-17-colortell-app-design.md`。

**Architecture:** 单 Gradle 模块分层：`core/color`（纯 Kotlin 颜色科学引擎，JVM 单元测试）→ `data`（JSON 内置色库 + Room 色板收藏）→ `feature/*`（Compose + MVVM + StateFlow 四大功能页）→ 单 Activity + Navigation Compose 底部导航。

**Tech Stack:** Kotlin 2.0.21 · AGP 8.6.1 · Gradle 8.7（wrapper）· Jetpack Compose（BOM 2024.10.00）+ Material 3 · Room 2.6.1（KSP）· CameraX 1.4.0 · Coil 2.7.0 · JUnit 4 · JDK 17 · minSdk 24 / compileSdk 35。

**全局约定：**
- Windows PowerShell 环境：命令分隔用 `;` 不用 `&&`；路径含空格必须加引号。
- Android SDK 根目录统一为：`C:\Users\cuiji\AppData\Local\Android\Sdk`。
- 项目根目录：`d:\CRANE\01 Qoder\25. Colortell`（下称 ROOT）。
- 每次 git 提交使用：`git -c user.name="Colortell Dev" -c user.email="dev@colortell.local" commit -m "<msg>"`（本机无 git 身份配置）。
- 安装类命令（winget、下载、写 workspace 外文件）可能被沙箱拦截，需要 `required_permissions='all'`。

---

### Task 1: 开发环境安装（JDK 17 + Android SDK + 模拟器）

**Files:**
- Create: `C:\Users\cuiji\AppData\Local\Android\Sdk\`（SDK 根）
- Create: `C:\Users\cuiji\AppData\Local\Android\Sdk\cmdline-tools\latest\`

- [ ] **Step 1: 安装 Temurin JDK 17**

Run: `winget install --id EclipseAdoptium.Temurin.17.JDK -e --accept-source-agreements --accept-package-agreements`
Expected: 安装成功，输出包含 "Successfully installed"。
安装路径固定为：`C:\Program Files\Eclipse Adoptium\jdk-17.*-hotspot`（后续用通配符解析）。
验证：`& "C:\Program Files\Eclipse Adoptium\$(Get-ChildItem 'C:\Program Files\Eclipse Adoptium' | Select-Object -First 1 -ExpandProperty Name)\bin\java.exe" -version`
Expected: `openjdk version "17.x"`

- [ ] **Step 2: 下载并布置 Android 命令行工具**

Run:
```powershell
$sdk = "$env:LOCALAPPDATA\Android\Sdk"
New-Item -ItemType Directory -Force "$sdk\cmdline-tools" | Out-Null
Invoke-WebRequest -Uri "https://dl.google.com/android/repository/commandlinetools-win-11076708_latest.zip" -OutFile "$env:TEMP\cmdtools.zip"
Expand-Archive "$env:TEMP\cmdtools.zip" -DestinationPath "$env:TEMP\cmdtools" -Force
Move-Item "$env:TEMP\cmdtools\cmdline-tools" "$sdk\cmdline-tools\latest"
```
Expected: `$sdk\cmdline-tools\latest\bin\sdkmanager.bat` 存在。
验证：`Test-Path "$sdk\cmdline-tools\latest\bin\sdkmanager.bat"` → `True`

- [ ] **Step 3: 安装 SDK 组件**

先设置 JAVA_HOME（本会话）：
```powershell
$jdk = Get-ChildItem 'C:\Program Files\Eclipse Adoptium' | Select-Object -First 1 -ExpandProperty FullName
$env:JAVA_HOME = $jdk
```
Run:
```powershell
$sdk = "$env:LOCALAPPDATA\Android\Sdk"
& "$sdk\cmdline-tools\latest\bin\sdkmanager.bat" --sdk_root="$sdk" --licenses
& "$sdk\cmdline-tools\latest\bin\sdkmanager.bat" --sdk_root="$sdk" "platform-tools" "platforms;android-35" "build-tools;35.0.0" "emulator" "system-images;android-35;google_apis;x86_64"
```
Expected: licenses 全部 accept；组件下载完成无 error。system-image 约 1.5GB，可能耗时 10~30 分钟。

- [ ] **Step 4: 创建 AVD**

Run:
```powershell
$sdk = "$env:LOCALAPPDATA\Android\Sdk"
& "$sdk\cmdline-tools\latest\bin\avdmanager.bat" create avd -n pixel_api35 -k "system-images;android-35;google_apis;x86_64" -d pixel --force
```
Expected: `Auto-selecting single ABI` 与创建成功信息。
验证：`& "$sdk\emulator\emulator.exe" -list-avds` → 输出 `pixel_api35`。

- [ ] **Step 5: 提交环境说明**

在 ROOT 创建 `docs/environment.md`，记录 JDK 路径、SDK 路径、AVD 名称、本计划使用的构建命令。
Run: `git add docs/environment.md; git -c user.name="Colortell Dev" -c user.email="dev@colortell.local" commit -m "chore: document local Android dev environment"`

**故障处理：** 若模拟器启动报 "WHPX not installed / HAXM missing"，说明未启用 Windows Hypervisor Platform——记录该情况并在 Task 15 改用"构建 + 单元测试 + adb 安装到真机（如有）"验证，不阻塞交付。

---

### Task 2: 项目脚手架（可构建的空壳 App）

**Files:**
- Create: `settings.gradle.kts`, `build.gradle.kts`, `gradle.properties`, `local.properties`
- Create: `gradle/libs.versions.toml`, `gradle/wrapper/gradle-wrapper.properties`
- Create: `app/build.gradle.kts`, `app/proguard-rules.pro`
- Create: `app/src/main/AndroidManifest.xml`
- Create: `app/src/main/java/com/colortell/app/MainActivity.kt`
- Create: `app/src/main/java/com/colortell/app/ui/theme/Theme.kt`
- Create: `app/src/main/res/values/strings.xml`

- [ ] **Step 1: Gradle wrapper（8.7）**

没有已安装 gradle 时，手工放置 wrapper 文件并让 wrapper 自举：
创建 `gradle/wrapper/gradle-wrapper.properties`：
```properties
distributionBase=GRADLE_USER_HOME
distributionPath=wrapper/dists
distributionUrl=https\://services.gradle.org/distributions/gradle-8.7-bin.zip
networkTimeout=10000
validateDistributionUrl=true
zipStoreBase=GRADLE_USER_HOME
zipStorePath=wrapper/dists
```
下载官方 wrapper jar 与脚本：
```powershell
Invoke-WebRequest "https://raw.githubusercontent.com/gradle/gradle/v8.7.0/gradle/wrapper/gradle-wrapper.jar" -OutFile "gradle\wrapper\gradle-wrapper.jar"
Invoke-WebRequest "https://raw.githubusercontent.com/gradle/gradle/v8.7.0/gradlew.bat" -OutFile "gradlew.bat"
Invoke-WebRequest "https://raw.githubusercontent.com/gradle/gradle/v8.7.0/gradlew" -OutFile "gradlew"
```
Expected: 三个文件存在且非空（jar 约 43KB）。

- [ ] **Step 2: 版本目录 `gradle/libs.versions.toml`**

```toml
[versions]
agp = "8.6.1"
kotlin = "2.0.21"
ksp = "2.0.21-1.0.27"
coreKtx = "1.13.1"
lifecycle = "2.8.6"
activityCompose = "1.9.3"
composeBom = "2024.10.00"
navigationCompose = "2.8.3"
room = "2.6.1"
camerax = "1.4.0"
coil = "2.7.0"
junit = "4.13.2"

[libraries]
androidx-core-ktx = { group = "androidx.core", name = "core-ktx", version.ref = "coreKtx" }
androidx-lifecycle-runtime-ktx = { group = "androidx.lifecycle", name = "lifecycle-runtime-ktx", version.ref = "lifecycle" }
androidx-lifecycle-viewmodel-compose = { group = "androidx.lifecycle", name = "lifecycle-viewmodel-compose", version.ref = "lifecycle" }
androidx-activity-compose = { group = "androidx.activity", name = "activity-compose", version.ref = "activityCompose" }
compose-bom = { group = "androidx.compose", name = "compose-bom", version.ref = "composeBom" }
compose-ui = { group = "androidx.compose.ui", name = "ui" }
compose-ui-graphics = { group = "androidx.compose.ui", name = "ui-graphics" }
compose-ui-tooling = { group = "androidx.compose.ui", name = "ui-tooling" }
compose-ui-tooling-preview = { group = "androidx.compose.ui", name = "ui-tooling-preview" }
compose-material3 = { group = "androidx.compose.material3", name = "material3" }
navigation-compose = { group = "androidx.navigation", name = "navigation-compose", version.ref = "navigationCompose" }
room-runtime = { group = "androidx.room", name = "room-runtime", version.ref = "room" }
room-ktx = { group = "androidx.room", name = "room-ktx", version.ref = "room" }
room-compiler = { group = "androidx.room", name = "room-compiler", version.ref = "room" }
camera-core = { group = "androidx.camera", name = "camera-core", version.ref = "camerax" }
camera-camera2 = { group = "androidx.camera", name = "camera-camera2", version.ref = "camerax" }
camera-lifecycle = { group = "androidx.camera", name = "camera-lifecycle", version.ref = "camerax" }
camera-view = { group = "androidx.camera", name = "camera-view", version.ref = "camerax" }
coil-compose = { group = "io.coil-kt", name = "coil-compose", version.ref = "coil" }
json = { group = "org.json", name = "json", version = "20240303" }
junit = { group = "junit", name = "junit", version.ref = "junit" }

[plugins]
android-application = { id = "com.android.application", version.ref = "agp" }
kotlin-android = { id = "org.jetbrains.kotlin.android", version.ref = "kotlin" }
kotlin-compose = { id = "org.jetbrains.kotlin.plugin.compose", version.ref = "kotlin" }
ksp = { id = "com.google.devtools.ksp", version.ref = "ksp" }
```

- [ ] **Step 3: 根项目与 settings**

`settings.gradle.kts`:
```kotlin
pluginManagement {
    repositories {
        google { content { includeGroupByRegex("com\\.android.*"); includeGroupByRegex("com\\.google.*"); includeGroupByRegex("androidx.*") } }
        mavenCentral()
        gradlePluginPortal()
    }
}
dependencyResolutionManagement {
    repositoriesMode.set(RepositoriesMode.FAIL_ON_PROJECT_REPOS)
    repositories { google(); mavenCentral() }
}
rootProject.name = "ColorTell"
include(":app")
```
根 `build.gradle.kts`:
```kotlin
plugins {
    alias(libs.plugins.android.application) apply false
    alias(libs.plugins.kotlin.android) apply false
    alias(libs.plugins.kotlin.compose) apply false
    alias(libs.plugins.ksp) apply false
}
```
`gradle.properties`:
```properties
org.gradle.jvmargs=-Xmx3g -Dfile.encoding=UTF-8
android.useAndroidX=true
kotlin.code.style=official
org.gradle.configuration-cache=false
```
`local.properties`（不入库）:
```properties
sdk.dir=C:\\Users\\cuiji\\AppData\\Local\\Android\\Sdk
```

- [ ] **Step 4: app 模块配置**

`app/build.gradle.kts`:
```kotlin
plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.android)
    alias(libs.plugins.kotlin.compose)
    alias(libs.plugins.ksp)
}

android {
    namespace = "com.colortell.app"
    compileSdk = 35

    defaultConfig {
        applicationId = "com.colortell.app"
        minSdk = 24
        targetSdk = 35
        versionCode = 1
        versionName = "1.0.0"
    }

    buildTypes {
        release {
            isMinifyEnabled = false
            proguardFiles(getDefaultProguardFile("proguard-android-optimize.txt"), "proguard-rules.pro")
        }
    }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
    kotlinOptions { jvmTarget = "17" }
    buildFeatures { compose = true }
    testOptions { unitTests.isReturnDefaultValues = true }
}

dependencies {
    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.lifecycle.runtime.ktx)
    implementation(libs.androidx.lifecycle.viewmodel.compose)
    implementation(libs.androidx.activity.compose)
    implementation(platform(libs.compose.bom))
    implementation(libs.compose.ui)
    implementation(libs.compose.ui.graphics)
    implementation(libs.compose.ui.tooling.preview)
    implementation(libs.compose.material3)
    implementation(libs.navigation.compose)
    implementation(libs.room.runtime)
    implementation(libs.room.ktx)
    ksp(libs.room.compiler)
    implementation(libs.camera.core)
    implementation(libs.camera.camera2)
    implementation(libs.camera.lifecycle)
    implementation(libs.camera.view)
    implementation(libs.coil.compose)
    testImplementation(libs.junit)
    testImplementation(libs.json)
    debugImplementation(libs.compose.ui.tooling)
}
```
`app/proguard-rules.pro`：空文件。

- [ ] **Step 5: Manifest + 启动 Activity + 主题**

`app/src/main/AndroidManifest.xml`:
```xml
<?xml version="1.0" encoding="utf-8"?>
<manifest xmlns:android="http://schemas.android.com/apk/res/android">

    <uses-permission android:name="android.permission.CAMERA" />
    <uses-feature android:name="android.hardware.camera.any" android:required="false" />

    <application
        android:allowBackup="true"
        android:label="@string/app_name"
        android:supportsRtl="true"
        android:theme="@style/Theme.ColorTell">
        <activity
            android:name=".MainActivity"
            android:exported="true"
            android:windowSoftInputMode="adjustResize">
            <intent-filter>
                <action android:name="android.intent.action.MAIN" />
                <category android:name="android.intent.category.LAUNCHER" />
            </intent-filter>
        </activity>
    </application>
</manifest>
```
`app/src/main/res/values/strings.xml`:
```xml
<resources>
    <string name="app_name">ColorTell 色彩助手</string>
</resources>
```
`app/src/main/res/values/themes.xml`:
```xml
<resources>
    <style name="Theme.ColorTell" parent="android:Theme.Material.Light.NoActionBar" />
</resources>
```
`app/src/main/java/com/colortell/app/ui/theme/Theme.kt`:
```kotlin
package com.colortell.app.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

// 活力缤纷：暖奶油底 + 珊瑚主色 + 高饱和点缀
private val Cream = Color(0xFFFFFDF5)
private val InkBrown = Color(0xFF2B2118)
private val Coral = Color(0xFFFF8A5C)
private val SunYellow = Color(0xFFFFD166)
private val Mint = Color(0xFF06D6A0)
private val Sky = Color(0xFF118AB2)
private val Pink = Color(0xFFEF476F)

private val LightColors = lightColorScheme(
    primary = Coral,
    onPrimary = Color.White,
    secondary = Sky,
    tertiary = Mint,
    background = Cream,
    surface = Color(0xFFFFF7EC),
    surfaceVariant = Color(0xFFFFE8D6),
    onBackground = InkBrown,
    onSurface = InkBrown,
    error = Pink,
)

private val DarkColors = darkColorScheme(
    primary = Coral,
    onPrimary = Color(0xFF4A1E00),
    secondary = SunYellow,
    tertiary = Mint,
    background = Color(0xFF1A140E),
    surface = Color(0xFF241C13),
    surfaceVariant = Color(0xFF332818),
    onBackground = Color(0xFFF5EBDD),
    onSurface = Color(0xFFF5EBDD),
)

@Composable
fun ColorTellTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit,
) {
    MaterialTheme(
        colorScheme = if (darkTheme) DarkColors else LightColors,
        content = content,
    )
}
```
`app/src/main/java/com/colortell/app/MainActivity.kt`:
```kotlin
package com.colortell.app

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import com.colortell.app.ui.theme.ColorTellTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            ColorTellTheme {
                Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Text("ColorTell 色彩助手", style = MaterialTheme.typography.headlineMedium)
                }
            }
        }
    }
}
```

- [ ] **Step 6: 构建验证**

设置 JAVA_HOME 后运行：
```powershell
$jdk = Get-ChildItem 'C:\Program Files\Eclipse Adoptium' | Select-Object -First 1 -ExpandProperty FullName
$env:JAVA_HOME = $jdk
.\gradlew.bat :app:assembleDebug --no-daemon
```
Expected: `BUILD SUCCESSFUL`，生成 `app\build\outputs\apk\debug\app-debug.apk`。
首次构建下载依赖可能 10~20 分钟。

- [ ] **Step 7: Commit**

```powershell
git add .; git -c user.name="Colortell Dev" -c user.email="dev@colortell.local" commit -m "feat: android project scaffold with compose theme"
```

---

### Task 3: 颜色科学引擎 · 基础模型与色空间转换（TDD）

**Files:**
- Create: `app/src/main/java/com/colortell/app/core/color/ColorSpaceTypes.kt`
- Create: `app/src/main/java/com/colortell/app/core/color/ColorConversions.kt`
- Test: `app/src/test/java/com/colortell/app/core/color/ColorConversionsTest.kt`

- [ ] **Step 1: 写失败测试** `ColorConversionsTest.kt`（完整内容）：

```kotlin
package com.colortell.app.core.color

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ColorConversionsTest {

    private fun assertClose(expected: Double, actual: Double, eps: Double = 0.6) =
        assertTrue("expected $expected got $actual", kotlin.math.abs(expected - actual) <= eps)

    @Test fun hexRoundTrip() {
        assertEquals("#FF8A5C", rgbToHex(hexToRgb("#FF8A5C")))
        assertEquals("#000000", rgbToHex(hexToRgb("#000000")))
        assertEquals("#FFFFFF", rgbToHex(hexToRgb("ffffff")))
    }

    @Test fun rgbToXyz_red() {
        val xyz = rgbToXyz(Rgb(255, 0, 0))
        assertClose(41.24, xyz.x, 0.6)
        assertClose(21.26, xyz.y, 0.6)
        assertClose(1.93, xyz.z, 0.6)
    }

    @Test fun xyzRoundTrip() {
        val src = Rgb(18, 150, 220)
        val back = xyzToRgb(rgbToXyz(src))
        assertEquals(src, back)
    }

    @Test fun rgbToLab_red() {
        val lab = rgbToLab(Rgb(255, 0, 0))
        assertClose(53.23, lab.l, 0.8)
        assertClose(80.11, lab.a, 0.9)
        assertClose(67.22, lab.b, 0.9)
    }

    @Test fun labRoundTrip() {
        val src = Rgb(255, 138, 92)
        val back = labToRgb(rgbToLab(src))
        assertEquals(src, back)
    }

    @Test fun labToLch_roundTrip() {
        val lab = Lab(60.0, 30.0, -20.0)
        val lch = labToLch(lab)
        val back = lchToLab(lch)
        assertClose(lab.l, back.l, 1e-9)
        assertClose(lab.a, back.a, 1e-9)
        assertClose(lab.b, back.b, 1e-9)
    }

    @Test fun hsvRoundTrip_andKnownValues() {
        val hsv = rgbToHsv(Rgb(255, 0, 0))
        assertClose(0.0, hsv.h, 1e-9)
        assertClose(1.0, hsv.s, 1e-9)
        assertClose(1.0, hsv.v, 1e-9)
        assertEquals(Rgb(255, 0, 0), hsvToRgb(hsv))
        assertEquals(Rgb(18, 150, 220), hsvToRgb(rgbToHsv(Rgb(18, 150, 220))))
    }

    @Test fun hslRoundTrip() {
        assertEquals(Rgb(18, 150, 220), hslToRgb(rgbToHsl(Rgb(18, 150, 220))))
    }

    @Test fun cmykRoundTrip() {
        assertEquals(Rgb(255, 138, 92), cmykToRgb(rgbToCmyk(Rgb(255, 138, 92))))
        assertEquals(Rgb(0, 0, 0), cmykToRgb(rgbToCmyk(Rgb(0, 0, 0))))
    }

    @Test fun luminanceOfWhiteIs100() {
        assertClose(100.0, rgbToLab(Rgb(255, 255, 255)).l, 0.01)
    }
}
```

- [ ] **Step 2: 运行测试确认失败**

Run: `.\gradlew.bat :app:testDebugUnitTest --tests "com.colortell.app.core.color.ColorConversionsTest" --no-daemon`
Expected: 编译失败（函数未定义）。

- [ ] **Step 3: 实现**

`ColorSpaceTypes.kt`:
```kotlin
package com.colortell.app.core.color

data class Rgb(val r: Int, val g: Int, val b: Int) {
    init {
        require(r in 0..255 && g in 0..255 && b in 0..255) { "RGB components must be 0..255" }
    }
    fun toHex(): String = "#%02X%02X%02X".format(r, g, b)
}

data class Xyz(val x: Double, val y: Double, val z: Double)
data class Lab(val l: Double, val a: Double, val b: Double)
data class Lch(val l: Double, val c: Double, val h: Double)
data class Hsv(val h: Double, val s: Double, val v: Double) // h: 0..360, s/v: 0..1
data class Hsl(val h: Double, val s: Double, val l: Double) // h: 0..360, s/l: 0..1
data class Cmyk(val c: Double, val m: Double, val y: Double, val k: Double) // 0..1
```
`ColorConversions.kt`（sRGB D65，XYZ 按 0..100 标度）:
```kotlin
package com.colortell.app.core.color

import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.min
import kotlin.math.pow
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.math.sqrt

// ---------- HEX ----------
fun hexToRgb(hex: String): Rgb {
    val h = hex.trim().removePrefix("#")
    require(h.length == 6) { "Invalid HEX: $hex" }
    return Rgb(h.substring(0, 2).toInt(16), h.substring(2, 4).toInt(16), h.substring(4, 6).toInt(16))
}
fun rgbToHex(rgb: Rgb): String = rgb.toHex()

// ---------- sRGB <-> XYZ (D65, 0..100) ----------
private fun srgbToLinear(v: Int): Double {
    val c = v / 255.0
    return if (c <= 0.04045) c / 12.92 else ((c + 0.055) / 1.055).pow(2.4)
}
private fun linearToSrgb(c: Double): Int {
    val v = if (c <= 0.0031308) c * 12.92 else 1.055 * c.pow(1 / 2.4) - 0.055
    return min(255, max(0, (v * 255).roundToInt()))
}

fun rgbToXyz(rgb: Rgb): Xyz {
    val r = srgbToLinear(rgb.r); val g = srgbToLinear(rgb.g); val b = srgbToLinear(rgb.b)
    return Xyz(
        x = (0.4124564 * r + 0.3575761 * g + 0.1804375 * b) * 100,
        y = (0.2126729 * r + 0.7151522 * g + 0.0721750 * b) * 100,
        z = (0.0193339 * r + 0.1191920 * g + 0.9503041 * b) * 100,
    )
}
fun xyzToRgb(xyz: Xyz): Rgb {
    val x = xyz.x / 100; val y = xyz.y / 100; val z = xyz.z / 100
    return Rgb(
        linearToSrgb(3.2404542 * x - 1.5371385 * y - 0.4985314 * z),
        linearToSrgb(-0.9692660 * x + 1.8760108 * y + 0.0415560 * z),
        linearToSrgb(0.0556434 * x - 0.2040259 * y + 1.0572252 * z),
    )
}

// ---------- XYZ <-> Lab (D65 white point) ----------
private const val XN = 95.047; private const val YN = 100.0; private const val ZN = 108.883
private const val EPSILON = 216.0 / 24389.0
private const val KAPPA = 24389.0 / 27.0

private fun fLab(t: Double) = if (t > EPSILON) t.pow(1.0 / 3.0) else (KAPPA * t + 16.0) / 116.0
private fun fLabInv(t: Double) = if (t.pow(3.0) > EPSILON) t.pow(3.0) else (116.0 * t - 16.0) / KAPPA

fun xyzToLab(xyz: Xyz): Lab {
    val fx = fLab(xyz.x / XN); val fy = fLab(xyz.y / YN); val fz = fLab(xyz.z / ZN)
    return Lab(l = 116.0 * fy - 16.0, a = 500.0 * (fx - fy), b = 200.0 * (fy - fz))
}
fun labToXyz(lab: Lab): Xyz {
    val fy = (lab.l + 16.0) / 116.0
    val fx = fy + lab.a / 500.0
    val fz = fy - lab.b / 200.0
    return Xyz(x = fLabInv(fx) * XN, y = fLabInv(fy) * YN, z = fLabInv(fz) * ZN)
}

fun rgbToLab(rgb: Rgb): Lab = xyzToLab(rgbToXyz(rgb))
fun labToRgb(lab: Lab): Rgb = xyzToRgb(labToXyz(lab))

// ---------- Lab <-> LCH ----------
fun labToLch(lab: Lab): Lch {
    val c = sqrt(lab.a * lab.a + lab.b * lab.b)
    var h = Math.toDegrees(atan2(lab.b, lab.a))
    if (h < 0) h += 360.0
    return Lch(lab.l, c, h)
}
fun lchToLab(lch: Lch): Lab {
    val rad = Math.toRadians(lch.h)
    return Lab(lch.l, lch.c * cos(rad), lch.c * sin(rad))
}

// ---------- RGB <-> HSV ----------
fun rgbToHsv(rgb: Rgb): Hsv {
    val r = rgb.r / 255.0; val g = rgb.g / 255.0; val b = rgb.b / 255.0
    val mx = max(r, max(g, b)); val mn = min(r, min(g, b)); val d = mx - mn
    val h = when {
        d == 0.0 -> 0.0
        mx == r -> 60.0 * (((g - b) / d) % 6.0)
        mx == g -> 60.0 * (((b - r) / d) + 2.0)
        else -> 60.0 * (((r - g) / d) + 4.0)
    }.let { if (it < 0) it + 360.0 else it }
    val s = if (mx == 0.0) 0.0 else d / mx
    return Hsv(h, s, mx)
}
fun hsvToRgb(hsv: Hsv): Rgb {
    val c = hsv.v * hsv.s
    val hp = hsv.h / 60.0
    val x = c * (1 - kotlin.math.abs(hp % 2 - 1))
    val (r1, g1, b1) = when (hp.toInt()) {
        0 -> Triple(c, x, 0.0); 1 -> Triple(x, c, 0.0); 2 -> Triple(0.0, c, x)
        3 -> Triple(0.0, x, c); 4 -> Triple(x, 0.0, c); else -> Triple(c, 0.0, x)
    }
    val m = hsv.v - c
    return Rgb(((r1 + m) * 255).roundToInt(), ((g1 + m) * 255).roundToInt(), ((b1 + m) * 255).roundToInt())
}

// ---------- RGB <-> HSL ----------
fun rgbToHsl(rgb: Rgb): Hsl {
    val r = rgb.r / 255.0; val g = rgb.g / 255.0; val b = rgb.b / 255.0
    val mx = max(r, max(g, b)); val mn = min(r, min(g, b)); val d = mx - mn
    val l = (mx + mn) / 2
    val h = when {
        d == 0.0 -> 0.0
        mx == r -> 60.0 * (((g - b) / d) % 6.0)
        mx == g -> 60.0 * (((b - r) / d) + 2.0)
        else -> 60.0 * (((r - g) / d) + 4.0)
    }.let { if (it < 0) it + 360.0 else it }
    val s = if (d == 0.0) 0.0 else d / (1 - kotlin.math.abs(2 * l - 1))
    return Hsl(h, s, l)
}
fun hslToRgb(hsl: Hsl): Rgb {
    val c = (1 - kotlin.math.abs(2 * hsl.l - 1)) * hsl.s
    val hp = hsl.h / 60.0
    val x = c * (1 - kotlin.math.abs(hp % 2 - 1))
    val (r1, g1, b1) = when (hp.toInt()) {
        0 -> Triple(c, x, 0.0); 1 -> Triple(x, c, 0.0); 2 -> Triple(0.0, c, x)
        3 -> Triple(0.0, x, c); 4 -> Triple(x, 0.0, c); else -> Triple(c, 0.0, x)
    }
    val m = hsl.l - c / 2
    return Rgb(((r1 + m) * 255).roundToInt(), ((g1 + m) * 255).roundToInt(), ((b1 + m) * 255).roundToInt())
}

// ---------- RGB <-> CMYK (简单 max 模型) ----------
fun rgbToCmyk(rgb: Rgb): Cmyk {
    val r = rgb.r / 255.0; val g = rgb.g / 255.0; val b = rgb.b / 255.0
    val k = 1 - max(r, max(g, b))
    if (k >= 1.0) return Cmyk(0.0, 0.0, 0.0, 1.0)
    return Cmyk((1 - r - k) / (1 - k), (1 - g - k) / (1 - k), (1 - b - k) / (1 - k), k)
}
fun cmykToRgb(cmyk: Cmyk): Rgb {
    fun ch(c: Double) = (255 * (1 - c) * (1 - cmyk.k)).roundToInt().coerceIn(0, 255)
    return Rgb(ch(cmyk.c), ch(cmyk.m), ch(cmyk.y))
}
```

（以上两个代码块拼接成完整的 `ColorConversions.kt`：第一个块含 HEX/XYZ/Lab 头部与 `xyzToLab`，第二个块从 `labToXyz` 开始至 CMYK 结尾。）

- [ ] **Step 4: 运行测试确认通过**

Run: `.\gradlew.bat :app:testDebugUnitTest --tests "com.colortell.app.core.color.ColorConversionsTest" --no-daemon`
Expected: 全部 PASS（10 个测试）。

- [ ] **Step 5: Commit**

```powershell
git add app/src; git -c user.name="Colortell Dev" -c user.email="dev@colortell.local" commit -m "feat(core): color space conversions with tests"
```

---

### Task 4: 颜色科学引擎 · 色差 ΔE（CIE76 + CIEDE2000，TDD）

**Files:**
- Create: `app/src/main/java/com/colortell/app/core/color/DeltaE.kt`
- Test: `app/src/test/java/com/colortell/app/core/color/DeltaETest.kt`

- [ ] **Step 1: 写失败测试**（含 Sharma et al. 2005 论文 34 组 CIEDE2000 标准测试数据）：

```kotlin
package com.colortell.app.core.color

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class DeltaETest {

    @Test fun deltaE76_blackWhite_is100() {
        assertEquals(100.0, deltaE76(Lab(0.0, 0.0, 0.0), Lab(100.0, 0.0, 0.0)), 1e-9)
    }

    @Test fun deltaE2000_sameColor_isZero() {
        assertEquals(0.0, deltaE2000(Lab(50.0, 25.0, -10.0), Lab(50.0, 25.0, -10.0)), 1e-9)
    }

    @Test fun deltaE2000_symmetric() {
        val a = Lab(50.0, 2.6772, -79.7751)
        val b = Lab(50.0, 0.0, -82.7485)
        assertEquals(deltaE2000(a, b), deltaE2000(b, a), 1e-9)
    }

    @Test fun deltaE2000_sharma2005_dataset() {
        // L1,a1,b1, L2,a2,b2, expected dE00 (Sharma et al. 2005, Table 1)
        val data = arrayOf(
            doubleArrayOf(50.0000, 2.6772, -79.7751, 50.0000, 0.0000, -82.7485, 2.0425),
            doubleArrayOf(50.0000, 3.1571, -77.2803, 50.0000, 0.0000, -82.7485, 2.8615),
            doubleArrayOf(50.0000, 2.8361, -74.0200, 50.0000, 0.0000, -82.7485, 3.4412),
            doubleArrayOf(50.0000, -1.3802, -84.2814, 50.0000, 0.0000, -82.7485, 1.0000),
            doubleArrayOf(50.0000, -1.1848, -84.8006, 50.0000, 0.0000, -82.7485, 1.0000),
            doubleArrayOf(50.0000, -0.9009, -85.5211, 50.0000, 0.0000, -82.7485, 1.0000),
            doubleArrayOf(50.0000, 0.0000, 0.0000, 50.0000, -1.0000, 2.0000, 2.3669),
            doubleArrayOf(50.0000, -1.0000, 2.0000, 50.0000, 0.0000, 0.0000, 2.3669),
            doubleArrayOf(50.0000, 2.4900, -0.0010, 50.0000, -2.4900, 0.0009, 7.1792),
            doubleArrayOf(50.0000, 2.4900, -0.0010, 50.0000, -2.4900, 0.0010, 7.1792),
            doubleArrayOf(50.0000, 2.4900, -0.0010, 50.0000, -2.4900, 0.0011, 7.2195),
            doubleArrayOf(50.0000, 2.4900, -0.0010, 50.0000, -2.4900, 0.0012, 7.2195),
            doubleArrayOf(50.0000, -0.0010, 2.4900, 50.0000, 0.0009, -2.4900, 4.8045),
            doubleArrayOf(50.0000, -0.0010, 2.4900, 50.0000, 0.0010, -2.4900, 4.8045),
            doubleArrayOf(50.0000, -0.0010, 2.4900, 50.0000, 0.0011, -2.4900, 4.7461),
            doubleArrayOf(50.0000, 2.5000, 0.0000, 50.0000, 0.0000, -2.5000, 4.3065),
            doubleArrayOf(50.0000, 2.5000, 0.0000, 73.0000, 25.0000, -18.0000, 27.1492),
            doubleArrayOf(50.0000, 2.5000, 0.0000, 61.0000, -5.0000, 29.0000, 22.8977),
            doubleArrayOf(50.0000, 2.5000, 0.0000, 56.0000, -27.0000, -3.0000, 31.9030),
            doubleArrayOf(50.0000, 2.5000, 0.0000, 58.0000, 24.0000, 15.0000, 19.4535),
            doubleArrayOf(50.0000, 2.5000, 0.0000, 50.0000, 3.1736, 0.5854, 1.0000),
            doubleArrayOf(50.0000, 2.5000, 0.0000, 50.0000, 3.2972, 0.0000, 1.0000),
            doubleArrayOf(50.0000, 2.5000, 0.0000, 50.0000, 1.8634, 0.5757, 1.0000),
            doubleArrayOf(50.0000, 2.5000, 0.0000, 50.0000, 3.2592, 0.3350, 1.0000),
            doubleArrayOf(60.2574, -34.0099, 36.2677, 60.4626, -34.1751, 39.4387, 1.2644),
            doubleArrayOf(63.0109, -31.0961, -5.8663, 62.8187, -29.7946, -4.0864, 1.2630),
            doubleArrayOf(61.2901, 3.7196, -5.3901, 61.4292, 2.2480, -4.9620, 1.8731),
            doubleArrayOf(35.0831, -44.1164, 3.7933, 35.0232, -40.0716, 1.5901, 1.8645),
            doubleArrayOf(22.7233, 20.0904, -46.6940, 23.0331, 14.9730, -42.5619, 2.0373),
            doubleArrayOf(36.4612, 47.8580, 18.3852, 36.2715, 50.5065, 21.2231, 1.4146),
            doubleArrayOf(90.8027, -2.0831, 1.4410, 91.1528, -1.6435, 0.0447, 1.4441),
            doubleArrayOf(90.9257, -0.5406, -0.9208, 88.6381, -0.8985, -0.7239, 1.5381),
            doubleArrayOf(6.7747, -0.2908, -2.4247, 5.8714, -0.0985, -2.2286, 0.6377),
            doubleArrayOf(2.0776, 0.0795, -1.1350, 0.9033, -0.0636, -0.5514, 0.9082),
        )
        data.forEachIndexed { i, d ->
            val actual = deltaE2000(Lab(d[0], d[1], d[2]), Lab(d[3], d[4], d[5]))
            assertTrue("row $i expected ${d[6]} got $actual", kotlin.math.abs(actual - d[6]) <= 0.0005)
        }
    }

    @Test fun perceptibilityBand() {
        assertEquals("相同", deltaEInterpretation(0.0))
        assertEquals("几乎不可分辨", deltaEInterpretation(0.8))
        assertEquals("仔细观察可分辨", deltaEInterpretation(1.5))
        assertEquals("肉眼可分辨", deltaEInterpretation(3.0))
        assertEquals("明显不同", deltaEInterpretation(8.0))
    }
}
```

- [ ] **Step 2: 运行测试确认失败**

Run: `.\gradlew.bat :app:testDebugUnitTest --tests "com.colortell.app.core.color.DeltaETest" --no-daemon`
Expected: 编译失败（函数未定义）。

- [ ] **Step 3: 实现** `DeltaE.kt`：

```kotlin
package com.colortell.app.core.color

import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.exp
import kotlin.math.pow
import kotlin.math.sin
import kotlin.math.sqrt

fun deltaE76(lab1: Lab, lab2: Lab): Double {
    val dl = lab1.l - lab2.l; val da = lab1.a - lab2.a; val db = lab1.b - lab2.b
    return sqrt(dl * dl + da * da + db * db)
}

/** CIEDE2000，参数 kL=kC=kH=1（图形艺术标准条件），实现与 Sharma et al. 2005 一致。 */
fun deltaE2000(lab1: Lab, lab2: Lab): Double {
    val l1 = lab1.l; val a1 = lab1.a; val b1 = lab1.b
    val l2 = lab2.l; val a2 = lab2.a; val b2 = lab2.b

    val c1 = sqrt(a1 * a1 + b1 * b1)
    val c2 = sqrt(a2 * a2 + b2 * b2)
    val cBar = (c1 + c2) / 2
    val g = 0.5 * (1 - sqrt(cBar.pow(7) / (cBar.pow(7) + 25.0.pow(7))))
    val a1p = (1 + g) * a1
    val a2p = (1 + g) * a2
    val c1p = sqrt(a1p * a1p + b1 * b1)
    val c2p = sqrt(a2p * a2p + b2 * b2)

    fun huePrime(ap: Double, bp: Double): Double =
        if (ap == 0.0 && bp == 0.0) 0.0
        else Math.toDegrees(atan2(bp, ap)).let { if (it < 0) it + 360 else it }

    val h1p = huePrime(a1p, b1)
    val h2p = huePrime(a2p, b2)

    val dlP = l2 - l1
    val dcP = c2p - c1p

    val dhp = when {
        c1p * c2p == 0.0 -> 0.0
        kotlin.math.abs(h2p - h1p) <= 180 -> h2p - h1p
        h2p - h1p > 180 -> h2p - h1p - 360
        else -> h2p - h1p + 360
    }
    val dhP = 2 * sqrt(c1p * c2p) * sin(Math.toRadians(dhp) / 2)

    val lBarP = (l1 + l2) / 2
    val cBarP = (c1p + c2p) / 2
    val hBarP = when {
        c1p * c2p == 0.0 -> h1p + h2p
        kotlin.math.abs(h1p - h2p) <= 180 -> (h1p + h2p) / 2
        h1p + h2p < 360 -> (h1p + h2p + 360) / 2
        else -> (h1p + h2p - 360) / 2
    }

    val t = 1 - 0.17 * cos(Math.toRadians(hBarP - 30)) +
        0.24 * cos(Math.toRadians(2 * hBarP)) +
        0.32 * cos(Math.toRadians(3 * hBarP + 6)) -
        0.20 * cos(Math.toRadians(4 * hBarP - 63))

    val sl = 1 + (0.015 * (lBarP - 50).pow(2)) / sqrt(20 + (lBarP - 50).pow(2))
    val sc = 1 + 0.045 * cBarP
    val sh = 1 + 0.015 * cBarP * t
    val dTheta = 30 * exp(-(((hBarP - 275) / 25).pow(2)))
    val rc = 2 * sqrt(cBarP.pow(7) / (cBarP.pow(7) + 25.0.pow(7)))
    val rt = -sin(Math.toRadians(2 * dTheta)) * rc

    val dl = dlP / sl; val dc = dcP / sc; val dh = dhP / sh
    return sqrt(dl * dl + dc * dc + dh * dh + rt * dc * dh)
}

/** 中文可感知性解读 */
fun deltaEInterpretation(dE: Double): String = when {
    dE < 0.5 -> "相同"
    dE < 1.0 -> "几乎不可分辨"
    dE < 2.0 -> "仔细观察可分辨"
    dE < 5.0 -> "肉眼可分辨"
    else -> "明显不同"
}
```

- [ ] **Step 4: 运行测试确认通过**

Run: `.\gradlew.bat :app:testDebugUnitTest --tests "com.colortell.app.core.color.DeltaETest" --no-daemon`
Expected: 全部 PASS（5 个测试，含 34 组数据点）。若个别行偏差超 5e-4，对照 Sharma 论文公式逐项检查实现。

- [ ] **Step 5: Commit**

```powershell
git add app/src; git -c user.name="Colortell Dev" -c user.email="dev@colortell.local" commit -m "feat(core): deltaE76 and CIEDE2000 with Sharma2005 test data"
```

---

### Task 5: 颜色科学引擎 · 配色方案生成（TDD）

**Files:**
- Create: `app/src/main/java/com/colortell/app/core/color/Harmony.kt`
- Test: `app/src/test/java/com/colortell/app/core/color/HarmonyTest.kt`

- [ ] **Step 1: 写失败测试**：

```kotlin
package com.colortell.app.core.color

import org.junit.Assert.assertEquals
import org.junit.Test

class HarmonyTest {

    private val blue = Rgb(0, 0, 255) // h=240, v=1

    @Test fun complementary_rotates180() {
        val scheme = harmony(HarmonyType.COMPLEMENTARY, blue)
        assertEquals(1, scheme.size)
        assertEquals(Rgb(255, 255, 0), scheme[0]) // h=60
    }

    @Test fun analogous_isPlusMinus30() {
        val scheme = harmony(HarmonyType.ANALOGOUS, blue)
        assertEquals(listOf(210.0, 270.0), scheme.map { rgbToHsv(it).h })
    }

    @Test fun triadic_isPlusMinus120() {
        val scheme = harmony(HarmonyType.TRIADIC, blue)
        assertEquals(listOf(0.0, 120.0), scheme.map { rgbToHsv(it).h })
    }

    @Test fun splitComplementary_isPlusMinus150() {
        val scheme = harmony(HarmonyType.SPLIT_COMPLEMENTARY, blue)
        assertEquals(listOf(30.0, 90.0), scheme.map { rgbToHsv(it).h })
    }

    @Test fun monochromatic_keepsHueAndVariesValue() {
        val scheme = harmony(HarmonyType.MONOCHROMATIC, blue)
        assertEquals(4, scheme.size)
        scheme.forEach {
            val hsv = rgbToHsv(it)
            assertEquals(240.0, hsv.h, 0.5)
        }
    }

    @Test fun hueWrapAround() {
        val red = Rgb(255, 0, 0) // h=0
        val scheme = harmony(HarmonyType.ANALOGOUS, red)
        assertEquals(listOf(330.0, 30.0), scheme.map { rgbToHsv(it).h })
    }
}
```

- [ ] **Step 2: 运行测试确认失败**

Run: `.\gradlew.bat :app:testDebugUnitTest --tests "com.colortell.app.core.color.HarmonyTest" --no-daemon`
Expected: 编译失败。

- [ ] **Step 3: 实现** `Harmony.kt`：

```kotlin
package com.colortell.app.core.color

enum class HarmonyType(val label: String) {
    COMPLEMENTARY("互补色"),
    ANALOGOUS("类似色"),
    MONOCHROMATIC("单色系"),
    TRIADIC("三角色"),
    SPLIT_COMPLEMENTARY("分裂互补"),
}

private fun rotateHue(rgb: Rgb, degrees: Double): Rgb {
    val hsv = rgbToHsv(rgb)
    val h = (hsv.h + degrees) % 360.0
    return hsvToRgb(hsv.copy(h = if (h < 0) h + 360 else h))
}

/**
 * 返回搭配色列表（不含基准色本身，且互不重复）。
 * 单色系返回恰好 4 个同色相、明度阶梯不同的颜色。
 * 注意：无彩色基准色（s=0 的灰/黑/白）下，色相旋转对其无效，
 * 色相类方案（互补/类似/三角/分裂互补）将返回空列表。
 */
fun harmony(type: HarmonyType, base: Rgb): List<Rgb> = when (type) {
    HarmonyType.COMPLEMENTARY -> listOf(rotateHue(base, 180.0))
    HarmonyType.ANALOGOUS -> listOf(rotateHue(base, -30.0), rotateHue(base, 30.0))
    HarmonyType.TRIADIC -> listOf(rotateHue(base, 120.0), rotateHue(base, 240.0))
    HarmonyType.SPLIT_COMPLEMENTARY -> listOf(rotateHue(base, 150.0), rotateHue(base, 210.0))
    HarmonyType.MONOCHROMATIC -> {
        val hsv = rgbToHsv(base)
        val candidates = listOf(0.25, 0.45, 0.65, 0.85, 1.0)
            .filter { v -> kotlin.math.abs(v - hsv.v) > 1e-3 }
            .map { v -> hsvToRgb(hsv.copy(v = v)) }
            .filter { it != base }
            .distinct()
        candidates.take(4)
    }
}.filter { it != base }.distinct()
```

说明：5 个明度阶梯去掉与基准明度重合的一项后至少剩 4 个，保证测试中恰好 4 个。色相保持不变（s 与 h 不动）。出口统一 `.filter { it != base }.distinct()` 保证无彩色基准色（s=0 的灰/黑/白）下色相类方案返回空列表而不是重复的基准色（下游 Task 11 用 orEmpty() 兼容）。

- [ ] **Step 4: 运行测试确认通过**

Run: `.\gradlew.bat :app:testDebugUnitTest --tests "com.colortell.app.core.color.HarmonyTest" --no-daemon`
Expected: 全部 PASS（11 个测试）。

- [ ] **Step 5: Commit**

```powershell
git add app/src; git -c user.name="Colortell Dev" -c user.email="dev@colortell.local" commit -m "feat(core): color harmony scheme generation"
```

---

### Task 6: 颜色科学引擎 · 图片主色提取算法（TDD）

**Files:**
- Create: `app/src/main/java/com/colortell/app/core/color/DominantColors.kt`
- Test: `app/src/test/java/com/colortell/app/core/color/DominantColorsTest.kt`

说明：位图解码/采样在 Android 层完成（Task 10），核心 K-Means 聚类为纯 JVM 函数，输入为 ARGB Int 数组，保证可单元测试。

设计要点：
- 先构建"去重颜色 → 频次"映射，仅对去重颜色集合运行 K-Means（复杂度从 O(N) 降到 O(去重色数)，避免大量装箱/OOM）
- 全透明像素（alpha == 0）不参与聚类，RGB 通常无意义；KDoc 明确该约定
- 初始质心从去重颜色中无放回采样，避免重复质心吞掉少数色
- 确定性：同 seed + 同输入必然得到相同结果

- [ ] **Step 1: 写失败测试**：

```kotlin
package com.colortell.app.core.color

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class DominantColorsTest {

    private fun argb(r: Int, g: Int, b: Int) = (0xFF shl 24) or (r shl 16) or (g shl 8) or b

    @Test fun twoDistinctClusters() {
        val pixels = (0 until 500).map { argb(255, 0, 0) } + (0 until 500).map { argb(0, 0, 255) }
        val result = dominantColors(pixels.toIntArray(), maxColors = 2, seed = 42)
        assertEquals(2, result.size)
        assertEquals(1, result.count { it.r > 200 && it.b < 55 })
        assertEquals(1, result.count { it.b > 200 && it.r < 55 })
    }

    @Test fun orderedByPopulation() {
        val pixels = (0 until 700).map { argb(255, 0, 0) } + (0 until 300).map { argb(0, 255, 0) }
        val result = dominantColors(pixels.toIntArray(), maxColors = 2, seed = 42)
        assertTrue(result[0].r > 200) // 红色占多数排第一
    }

    @Test fun respectsMaxColors() {
        val pixels = IntArray(2000) { argb(it % 256, (it * 7) % 256, (it * 13) % 256) }
        assertTrue(dominantColors(pixels, maxColors = 5, seed = 1).size <= 5)
    }

    @Test fun emptyInputReturnsEmpty() {
        assertEquals(emptyList<Rgb>(), dominantColors(IntArray(0), maxColors = 5, seed = 1))
    }
}
```

- [ ] **Step 2: 运行测试确认失败**

Run: `.\gradlew.bat :app:testDebugUnitTest --tests "com.colortell.app.core.color.DominantColorsTest" --no-daemon`
Expected: 编译失败。

- [ ] **Step 3: 实现** `DominantColors.kt`：

```kotlin
package com.colortell.app.core.color

import kotlin.math.roundToInt
import kotlin.random.Random

/**
 * K-Means 主色提取。pixels 为 ARGB int 数组（来自 Bitmap.getPixels），
 * 返回按像素数量降序的主色列表，数量 <= maxColors。
 *
 * 设计要点：
 * - 先构建"去重颜色 → 频次"映射，仅对去重颜色集合运行 K-Means，降低复杂度（避免大量装箱）
 * - 全透明像素（alpha == 0）不参与聚类，RGB 通常无意义
 * - 初始质心从去重颜色中无放回采样，避免重复质心吞掉少数色
 * - 确定性：同 seed + 同输入必然得到相同结果
 */
fun dominantColors(pixels: IntArray, maxColors: Int, seed: Long = 0L, maxIterations: Int = 12): List<Rgb> {
    if (pixels.isEmpty() || maxColors <= 0) return emptyList()

    // 去重颜色（RGB 24-bit）→ 频次，排除全透明像素
    val freq = HashMap<Int, Int>()
    for (px in pixels) {
        if ((px ushr 24) == 0) continue
        val rgb = px and 0x00FFFFFF
        freq[rgb] = (freq[rgb] ?: 0) + 1
    }
    if (freq.isEmpty()) return emptyList()

    val colors = freq.keys.toList()
    val n = colors.size
    val weights = IntArray(n) { freq[colors[it]]!! }
    val k = minOf(maxColors, n)

    // 无放回初始化：shuffle 后取前 k 个作为质心
    val initIdx = colors.indices.shuffled(Random(seed))
    val centroids = DoubleArray(k * 3)
    for (c in 0 until k) {
        val rgb = colors[initIdx[c]]
        centroids[c * 3] = ((rgb shr 16) and 0xFF).toDouble()
        centroids[c * 3 + 1] = ((rgb shr 8) and 0xFF).toDouble()
        centroids[c * 3 + 2] = (rgb and 0xFF).toDouble()
    }

    val assignments = IntArray(n)
    for (iter in 0 until maxIterations) {
        var changed = false
        // 分配阶段
        for (i in 0 until n) {
            val rgb = colors[i]
            val r = (rgb shr 16) and 0xFF
            val g = (rgb shr 8) and 0xFF
            val b = rgb and 0xFF
            var best = 0
            var bestDist = Double.MAX_VALUE
            for (cidx in 0 until k) {
                val dr = r - centroids[cidx * 3]
                val dg = g - centroids[cidx * 3 + 1]
                val db = b - centroids[cidx * 3 + 2]
                val d = dr * dr + dg * dg + db * db
                if (d < bestDist) { bestDist = d; best = cidx }
            }
            if (assignments[i] != best) { assignments[i] = best; changed = true }
        }
        // 加权均值更新
        val sums = Array(k) { DoubleArray(4) }
        for (i in 0 until n) {
            val rgb = colors[i]
            val w = weights[i].toDouble()
            val s = sums[assignments[i]]
            s[0] += ((rgb shr 16) and 0xFF) * w
            s[1] += ((rgb shr 8) and 0xFF) * w
            s[2] += (rgb and 0xFF) * w
            s[3] += w
        }
        for (cidx in 0 until k) {
            if (sums[cidx][3] > 0.0) {
                centroids[cidx * 3] = (sums[cidx][0] / sums[cidx][3]).roundToInt().toDouble()
                centroids[cidx * 3 + 1] = (sums[cidx][1] / sums[cidx][3]).roundToInt().toDouble()
                centroids[cidx * 3 + 2] = (sums[cidx][2] / sums[cidx][3]).roundToInt().toDouble()
            }
        }
        if (!changed) break
    }

    // 按簇权重总和降序输出
    val clusterWeights = DoubleArray(k)
    for (i in 0 until n) clusterWeights[assignments[i]] += weights[i].toDouble()
    return (0 until k)
        .filter { clusterWeights[it] > 0.0 }
        .sortedByDescending { clusterWeights[it] }
        .map { c ->
            Rgb(
                centroids[c * 3].toInt().coerceIn(0, 255),
                centroids[c * 3 + 1].toInt().coerceIn(0, 255),
                centroids[c * 3 + 2].toInt().coerceIn(0, 255)
            )
        }
}
```

- [ ] **Step 4: 运行测试确认通过**

Run: `.\gradlew.bat :app:testDebugUnitTest --tests "com.colortell.app.core.color.DominantColorsTest" --no-daemon`
Expected: 全部 PASS（9 个测试）。

- [ ] **Step 5: Commit**

```powershell
git add app/src; git -c user.name="Colortell Dev" -c user.email="dev@colortell.local" commit -m "feat(core): k-means dominant color extraction"
```

---

### Task 7: 内置色库数据与加载器

**Files:**
- Create: `app/src/main/assets/colorbooks/css.json`, `china.json`, `japan.json`, `material.json`, `tailwind.json`
- Create: `app/src/main/java/com/colortell/app/data/colorbook/ColorBook.kt`
- Create: `app/src/main/java/com/colortell/app/data/colorbook/ColorBookLoader.kt`
- Create: `app/src/main/java/com/colortell/app/data/colorbook/ColorBookRepository.kt`
- Test: `app/src/test/java/com/colortell/app/data/colorbook/ColorBookLoaderTest.kt`

**色库 JSON 统一 schema：**
```json
{ "bookId": "css", "bookName": "CSS 命名色", "colors": [ { "name": "AliceBlue", "hex": "#F0F8FF", "alias": "" } ] }
```

- [ ] **Step 1: 生成 5 个色库 JSON**

各库数据来源与生成方式：

1. **css.json**：W3C CSS 命名色 148 条（公开标准），按 schema 生成。
2. **material.json**：Material 2 调色板 19 色族 × 10 阶 + 黑白，命名如 `Red 500`（Google 公开文档值）。
3. **tailwind.json**：Tailwind v3 默认调色板 22 色族 × 11 阶，命名如 `sky-500`（MIT 许可）。
4. **china.json**：中国传统色。优先从公开仓库抓取转换：
   ```powershell
   Invoke-WebRequest "https://raw.githubusercontent.com/zerosoul/chinese-colors/master/src/data/colors.json" -OutFile "$env:TEMP\china_raw.json"
   node -e "const fs=require('fs');const d=JSON.parse(fs.readFileSync(process.env.TEMP+'/china_raw.json','utf8'));const out={bookId:'china',bookName:'中国传统色',colors:d.map(c=>({name:c.name,hex:('#'+c.hex.replace('#','')).toUpperCase(),alias:c.pinyin||''}))};fs.writeFileSync('app/src/main/assets/colorbooks/china.json',JSON.stringify(out,null,1),'utf8');console.log(out.colors.length)"
   ```
   **降级方案**（网络不可用时）：手工整理 ≥60 条公认中国传统色（胭脂 #9D2933、朱红 #FF4C00、黛蓝 #425066、月白 #D6ECF0、缃色 #F0C239、藕荷 #E4C6D0、青碧 #48C0A3、绛紫 #8C4356、石青 #1685A9、桃红 #F47983 等）写入 china.json。
5. **japan.json**：日本传统色。优先抓取 `https://raw.githubusercontent.com/tadoku555/japanese-traditional-colors/master/colors.json` 并用 Node 转换为 schema（字段按源结构映射，hex 统一大写加 `#`）。**降级方案**：手工整理 ≥40 条（桜 #FEDFE1、緋 #E8380D、瑠璃 #1E50A2、萌黄 #AACF54、紫 #8957A1、茜 #B7282E 等）。

> 若上述 GitHub 仓库结构变动导致脚本失败，工程师应先打印源 JSON 结构再调整映射字段；最终交付物是符合 schema 的 JSON，来源可替换为任何公开等价数据。

验证：
```powershell
node -e "['css','china','japan','material','tailwind'].forEach(b=>{const d=require('./app/src/main/assets/colorbooks/'+b+'.json');console.log(b,d.colors.length)})"
```
Expected: css=148，china≥60，japan≥40，material≥190，tailwind≥220。

- [ ] **Step 2: 写失败测试** `ColorBookLoaderTest.kt`：

```kotlin
package com.colortell.app.data.colorbook

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ColorBookLoaderTest {

    private val sample = """
        {"bookId":"test","bookName":"测试库","colors":[
          {"name":"胭脂","hex":"#9D2933","alias":"YANZHI"},
          {"name":"月白","hex":"#D6ECF0","alias":"YUEBAI"}
        ]}
    """.trimIndent()

    @Test fun parseBook() {
        val book = parseColorBook(sample)
        assertEquals("test", book.bookId)
        assertEquals(2, book.colors.size)
        assertEquals("#9D2933", book.colors[0].hex)
    }

    @Test fun searchByNameAliasAndHex() {
        val book = parseColorBook(sample)
        assertEquals(1, searchColors(listOf(book), "胭脂").size)
        assertEquals(1, searchColors(listOf(book), "yanzhi").size)   // 别名不区分大小写
        assertEquals(1, searchColors(listOf(book), "#d6ecf0").size)  // HEX 不区分大小写
        assertTrue(searchColors(listOf(book), "不存在").isEmpty())
    }
}
```

- [ ] **Step 3: 运行测试确认失败**

Run: `.\gradlew.bat :app:testDebugUnitTest --tests "com.colortell.app.data.colorbook.ColorBookLoaderTest" --no-daemon`
Expected: 编译失败。

- [ ] **Step 4: 实现**

`ColorBook.kt`:
```kotlin
package com.colortell.app.data.colorbook

data class ColorEntry(val name: String, val hex: String, val alias: String)
data class ColorBook(val bookId: String, val bookName: String, val colors: List<ColorEntry>)
```
`ColorBookLoader.kt`:
```kotlin
package com.colortell.app.data.colorbook

import org.json.JSONObject

fun parseColorBook(json: String): ColorBook {
    val obj = JSONObject(json)
    val arr = obj.getJSONArray("colors")
    val colors = (0 until arr.length()).map { i ->
        val c = arr.getJSONObject(i)
        ColorEntry(
            name = c.getString("name"),
            hex = c.getString("hex").uppercase(),
            alias = c.optString("alias", ""),
        )
    }
    return ColorBook(obj.getString("bookId"), obj.getString("bookName"), colors)
}

/** 按名称 / 别名 / HEX 子串匹配，忽略大小写。 */
fun searchColors(books: List<ColorBook>, query: String): List<Pair<ColorBook, ColorEntry>> {
    val q = query.trim().lowercase()
    if (q.isEmpty()) return emptyList()
    return books.flatMap { book ->
        book.colors
            .filter { it.name.lowercase().contains(q) || it.alias.lowercase().contains(q) || it.hex.lowercase().contains(q) }
            .map { book to it }
    }
}
```
`ColorBookRepository.kt`（Android 侧 assets 加载入口，带内存缓存）:
```kotlin
package com.colortell.app.data.colorbook

import android.content.Context

object ColorBookRepository {
    @Volatile private var cache: List<ColorBook>? = null

    fun books(context: Context): List<ColorBook> {
        cache?.let { return it }
        val names = listOf("css", "china", "japan", "material", "tailwind")
        val loaded = names.map { n ->
            parseColorBook(context.assets.open("colorbooks/$n.json").bufferedReader().use { it.readText() })
        }
        cache = loaded
        return loaded
    }
}
```

- [ ] **Step 5: 运行测试确认通过**

Run: `.\gradlew.bat :app:testDebugUnitTest --tests "com.colortell.app.data.colorbook.ColorBookLoaderTest" --no-daemon`
Expected: 全部 PASS。

- [ ] **Step 6: Commit**

```powershell
git add app; git -c user.name="Colortell Dev" -c user.email="dev@colortell.local" commit -m "feat(data): bundled colorbooks with loader and search"
```

---

### Task 8: Room 色板收藏持久化

**Files:**
- Create: `app/src/main/java/com/colortell/app/data/db/PaletteDb.kt`（实体 + DAO + Database）
- Create: `app/src/main/java/com/colortell/app/data/db/PaletteRepository.kt`

说明：色板数据量小且结构简单，条目颜色以 JSON 字符串存于 `PaletteEntity` 单表，避免多表关联（YAGNI）。

- [ ] **Step 1: 实现** `PaletteDb.kt`：

```kotlin
package com.colortell.app.data.db

import android.content.Context
import androidx.room.Dao
import androidx.room.Database
import androidx.room.Entity
import androidx.room.Insert
import androidx.room.PrimaryKey
import androidx.room.Query
import androidx.room.Room
import androidx.room.RoomDatabase
import kotlinx.coroutines.flow.Flow

@Entity(tableName = "palettes")
data class PaletteEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    /** JSON 数组字符串，如 ["#FF8A5C","#06D6A0"] */
    val colorsJson: String,
    val createdAt: Long,
)

@Dao
interface PaletteDao {
    // id 为 rowid 严格递增，作为次级排序键消除同毫秒插入的平局
    @Query("SELECT * FROM palettes ORDER BY createdAt DESC, id DESC")
    fun observeAll(): Flow<List<PaletteEntity>>

    @Insert
    suspend fun insert(palette: PaletteEntity): Long

    @Query("UPDATE palettes SET name = :name WHERE id = :id")
    suspend fun rename(id: Long, name: String)

    @Query("DELETE FROM palettes WHERE id = :id")
    suspend fun delete(id: Long)
}

// MVP 阶段单表无 schema 变更；未来若加字段需先升 version 并写 Migration（或启用 fallbackToDestructiveMigration）
@Database(entities = [PaletteEntity::class], version = 1, exportSchema = false)
abstract class AppDatabase : RoomDatabase() {
    abstract fun paletteDao(): PaletteDao

    companion object {
        @Volatile private var instance: AppDatabase? = null
        fun get(context: Context): AppDatabase =
            instance ?: synchronized(this) {
                instance ?: Room.databaseBuilder(
                    context.applicationContext, AppDatabase::class.java, "colortell.db"
                ).build().also { instance = it }
            }
    }
}
```

- [ ] **Step 2: 实现** `PaletteRepository.kt`：

```kotlin
package com.colortell.app.data.db

import android.content.Context
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import org.json.JSONArray

data class SavedPalette(val id: Long, val name: String, val colors: List<String>, val createdAt: Long)

class PaletteRepository(context: Context) {
    private val dao = AppDatabase.get(context).paletteDao()

    fun palettes(): Flow<List<SavedPalette>> = dao.observeAll().map { list ->
        list.mapNotNull { e ->
            // 单行解码失败（非法 JSON）仅丢弃该行，不终止整个观察 Flow
            runCatching {
                val arr = JSONArray(e.colorsJson)
                SavedPalette(e.id, e.name, (0 until arr.length()).map { arr.getString(it) }, e.createdAt)
            }.getOrNull()
        }
    }

    suspend fun save(name: String, colors: List<String>) {
        val arr = JSONArray()
        colors.forEach { arr.put(it) }
        dao.insert(PaletteEntity(name = name, colorsJson = arr.toString(), createdAt = System.currentTimeMillis()))
    }

    suspend fun rename(id: Long, name: String) = dao.rename(id, name)
    suspend fun delete(id: Long) = dao.delete(id)
}
```

- [ ] **Step 3: 编译验证**

Run: `.\gradlew.bat :app:compileDebugKotlin --no-daemon`
Expected: BUILD SUCCESSFUL（KSP 生成 Room 代码无错误）。

- [ ] **Step 4: Commit**

```powershell
git add app; git -c user.name="Colortell Dev" -c user.email="dev@colortell.local" commit -m "feat(data): room-based palette favorites storage"
```

---

### Task 9: App 外壳 · 全局颜色状态 + 底部导航

**Files:**
- Create: `app/src/main/java/com/colortell/app/AppContainer.kt`
- Create: `app/src/main/java/com/colortell/app/ui/icons/NavIcons.kt`（4 个导航图标本地 ImageVector，替代 material-icons-extended）
- Create: `app/src/main/java/com/colortell/app/ui/navigation/ColorTellNavHost.kt`
- Create: `app/src/main/java/com/colortell/app/feature/picker/PickerScreen.kt`（占位，Task 10 替换）
- Create: `app/src/main/java/com/colortell/app/feature/palette/PaletteScreen.kt`（占位，Task 12 替换）
- Create: `app/src/main/java/com/colortell/app/feature/tools/ToolsScreen.kt`（占位，Task 13 替换）
- Create: `app/src/main/java/com/colortell/app/feature/library/LibraryScreen.kt`（占位，Task 14 替换）
- Modify: `app/src/main/java/com/colortell/app/MainActivity.kt`

- [ ] **Step 1: 实现** `AppContainer.kt`（手动 DI + 全局当前颜色）：

```kotlin
package com.colortell.app

import android.content.Context
import com.colortell.app.data.db.PaletteRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow

/** 全局当前颜色（HEX，大写带 #），贯穿四个功能页。 */
class CurrentColorStore {
    private val _current = MutableStateFlow("#FF8A5C")
    val current: StateFlow<String> = _current
    fun set(hex: String) { _current.value = hex.uppercase() }
}

object AppContainer {
    val colorStore = CurrentColorStore()
    private lateinit var appContext: Context

    fun init(context: Context) {
        appContext = context.applicationContext
    }

    /** 懒加载：首次访问时创建，消除初始化顺序依赖；lazy 默认线程安全。 */
    val paletteRepository: PaletteRepository by lazy { PaletteRepository(appContext) }
}
```

- [ ] **Step 2: 四个功能页占位实现**

每个 Screen 文件先提供最小可编译版本（后续任务替换），以 `PickerScreen.kt` 为例：
```kotlin
package com.colortell.app.feature.picker

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier

@Composable
fun PickerScreen(onNavigate: (String) -> Unit = {}) {
    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        Text("取色器（待实现）")
    }
}
```
`PaletteScreen`、`ToolsScreen`、`LibraryScreen` 同样结构，文案分别为“配色（待实现）”“工具（待实现）”“色库（待实现）”，函数签名均为 `@Composable fun XxxScreen(onNavigate: (String) -> Unit = {})`。

- [ ] **Step 3: 实现** `ColorTellNavHost.kt`（图标使用 `ui/icons/NavIcons.kt` 中的本地 ImageVector，path 数据提取自 material-icons 1.7.4，MenuBook 采用 AutoMirrored 变体路径；不引入 material-icons-extended 依赖以控制 APK 体积）：

```kotlin
package com.colortell.app.ui.navigation

import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.colortell.app.feature.library.LibraryScreen
import com.colortell.app.feature.palette.PaletteScreen
import com.colortell.app.feature.picker.PickerScreen
import com.colortell.app.feature.tools.ToolsScreen
import com.colortell.app.ui.icons.CalculateIcon
import com.colortell.app.ui.icons.ColorizeIcon
import com.colortell.app.ui.icons.MenuBookIcon
import com.colortell.app.ui.icons.PaletteIcon

private data class Tab(val route: String, val label: String, val icon: ImageVector)

private val tabs = listOf(
    Tab("picker", "取色", ColorizeIcon),
    Tab("palette", "配色", PaletteIcon),
    Tab("tools", "工具", CalculateIcon),
    Tab("library", "色库", MenuBookIcon),
)

@Composable
fun ColorTellApp() {
    val navController = rememberNavController()
    Scaffold(
        bottomBar = {
            NavigationBar {
                val backStack by navController.currentBackStackEntryAsState()
                val currentRoute = backStack?.destination?.route
                tabs.forEach { tab ->
                    NavigationBarItem(
                        selected = currentRoute == tab.route,
                        onClick = {
                            navController.navigate(tab.route) {
                                popUpTo(navController.graph.findStartDestination().id) { saveState = true }
                                launchSingleTop = true
                                restoreState = true
                            }
                        },
                        icon = { Icon(tab.icon, contentDescription = tab.label) },
                        label = { Text(tab.label) },
                    )
                }
            }
        }
    ) { padding ->
        NavHost(
            navController = navController,
            startDestination = "picker",
            modifier = Modifier.padding(padding),
        ) {
            composable("picker") { PickerScreen() }
            composable("palette") { PaletteScreen() }
            composable("tools") { ToolsScreen() }
            composable("library") { LibraryScreen() }
        }
    }
}
```

- [ ] **Step 4: 更新** `MainActivity.kt`：

```kotlin
package com.colortell.app

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import com.colortell.app.ui.navigation.ColorTellApp
import com.colortell.app.ui.theme.ColorTellTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        AppContainer.init(applicationContext)
        setContent {
            ColorTellTheme {
                ColorTellApp()
            }
        }
    }
}
```

- [ ] **Step 5: 构建验证**

Run: `.\gradlew.bat :app:assembleDebug --no-daemon`
Expected: BUILD SUCCESSFUL。

- [ ] **Step 6: Commit**

```powershell
git add app; git -c user.name="Colortell Dev" -c user.email="dev@colortell.local" commit -m "feat(ui): app shell with bottom navigation and global color state"
```

---

### Task 10: 取色器功能页（图片取色 + 相机取色）

**Files:**
- Modify: `app/src/main/java/com/colortell/app/feature/picker/PickerScreen.kt`（替换占位）
- Create: `app/src/main/java/com/colortell/app/feature/picker/PickerViewModel.kt`
- Create: `app/src/main/java/com/colortell/app/ui/components/ColorChip.kt`（通用色块组件，后续页复用）

- [ ] **Step 1: 实现** `ColorChip.kt`（全 App 复用）：

```kotlin
package com.colortell.app.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.colortell.app.core.color.hexToRgb

@Composable
fun ColorChip(
    hex: String,
    size: Dp = 44.dp,
    onClick: (() -> Unit)? = null,
    modifier: Modifier = Modifier,
) {
    val rgb = hexToRgb(hex)
    Surface(
        modifier = modifier
            .size(size)
            .clip(RoundedCornerShape(12.dp))
            .then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier),
        shadowElevation = 2.dp,
    ) {
        Box(Modifier.background(Color(rgb.r, rgb.g, rgb.b)))
    }
}
```

- [ ] **Step 2: 实现** `PickerViewModel.kt`：

```kotlin
package com.colortell.app.feature.picker

import android.app.Application
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.AndroidViewModel
import com.colortell.app.AppContainer
import com.colortell.app.core.color.Rgb
import com.colortell.app.core.color.dominantColors
import kotlin.math.max

class PickerViewModel(private val app: Application) : AndroidViewModel(app) {

    var imageUri by mutableStateOf<Uri?>(null)
    var dominantPalette by mutableStateOf<List<Rgb>>(emptyList())
    var pickedColor by mutableStateOf<Rgb?>(null)
    var cameraColor by mutableStateOf<Rgb?>(null)
    var cameraDenied by mutableStateOf(false)

    /** 降采样后的位图，用于任意点取色 */
    private var sampleBitmap: Bitmap? = null

    fun onImageSelected(uri: Uri) {
        imageUri = uri
        pickedColor = null
        val options = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        app.contentResolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, options) }
        val w = options.outWidth; val h = options.outHeight
        if (w <= 0 || h <= 0) return
        var inSample = 1
        while (max(w / inSample, h / inSample) > 512) inSample *= 2
        val decodeOptions = BitmapFactory.Options().apply { inSampleSize = inSample }
        val bmp = app.contentResolver.openInputStream(uri)?.use {
            BitmapFactory.decodeStream(it, null, decodeOptions)
        } ?: return
        sampleBitmap = bmp
        val pixels = IntArray(bmp.width * bmp.height)
        bmp.getPixels(pixels, 0, bmp.width, 0, 0, bmp.width, bmp.height)
        dominantPalette = dominantColors(pixels, maxColors = 6, seed = 7)
    }

    /** x/y 为图片显示区域的 0..1 相对坐标 */
    fun pickAt(xFraction: Float, yFraction: Float) {
        val bmp = sampleBitmap ?: return
        val x = (xFraction * bmp.width).toInt().coerceIn(0, bmp.width - 1)
        val y = (yFraction * bmp.height).toInt().coerceIn(0, bmp.height - 1)
        val p = bmp.getPixel(x, y)
        val rgb = Rgb((p shr 16) and 0xFF, (p shr 8) and 0xFF, p and 0xFF)
        pickedColor = rgb
        useColor(rgb)
    }

    fun onCameraFrame(rgb: Rgb) {
        cameraColor = rgb
    }

    fun useColor(rgb: Rgb) {
        AppContainer.colorStore.set(rgb.toHex())
    }
}
```

- [ ] **Step 3: 实现** `PickerScreen.kt`（替换占位；含图片/相机两个子页签）：

```kotlin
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
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.background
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
                            vm.pickAt(offset.x / size.width, offset.y / size.height)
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

/** 读取预览帧中心像素的近似 RGB（YUV_420_888 转 RGB） */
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
```

实现要点：
- ContentScale.Fit 下图片居中留边，点按坐标按比例近似映射，MVP 阶段误差可接受；工程师可后续用 BoxWithConstraints 精确计算有效区域。
- 相机取色为“持续显示中心颜色”，在预览 Box 上加 `clickable { vm.cameraColor?.let(vm::useColor) }`，点击即可将当前中心色设为全局当前色。

- [ ] **Step 4: 构建验证**

Run: `.\gradlew.bat :app:assembleDebug --no-daemon`
Expected: BUILD SUCCESSFUL。

- [ ] **Step 5: Commit**

```powershell
git add app; git -c user.name="Colortell Dev" -c user.email="dev@colortell.local" commit -m "feat(picker): image dominant palette, tap-to-pick and camera live picker"
```

---

### Task 11: 配色方案与色板收藏页

**Files:**
- Create: `app/src/main/java/com/colortell/app/feature/palette/PaletteViewModel.kt`
- Modify: `app/src/main/java/com/colortell/app/feature/palette/PaletteScreen.kt`（替换占位）

- [ ] **Step 1: 实现** `PaletteViewModel.kt`：

```kotlin
package com.colortell.app.feature.palette

import android.app.Application
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.colortell.app.AppContainer
import com.colortell.app.core.color.HarmonyType
import com.colortell.app.core.color.Rgb
import com.colortell.app.core.color.harmony
import com.colortell.app.core.color.hexToRgb
import com.colortell.app.data.db.SavedPalette
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class PaletteViewModel(app: Application) : AndroidViewModel(app) {

    private val store = AppContainer.colorStore

    val baseHex: StateFlow<String> = store.current

    val savedPalettes = AppContainer.paletteRepository.palettes()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    var saveMessage by mutableStateOf<String?>(null)

    fun schemesFor(hex: String): Map<HarmonyType, List<Rgb>> {
        val base = hexToRgb(hex)
        return HarmonyType.entries.associateWith { harmony(it, base) }
    }

    fun saveScheme(hex: String, type: HarmonyType) {
        val colors = listOf(hex) + schemesFor(hex)[type].orEmpty().map { it.toHex() }
        val name = "${type.label} " + SimpleDateFormat("MM-dd HH:mm", Locale.getDefault()).format(Date())
        viewModelScope.launch {
            AppContainer.paletteRepository.save(name, colors)
            saveMessage = "已保存：$name"
        }
    }

    fun deletePalette(p: SavedPalette) {
        viewModelScope.launch { AppContainer.paletteRepository.delete(p.id) }
    }

    fun renamePalette(p: SavedPalette, name: String) {
        viewModelScope.launch { AppContainer.paletteRepository.rename(p.id, name) }
    }

    fun setBase(hex: String) = store.set(hex)
}
```

- [ ] **Step 2: 实现** `PaletteScreen.kt`（替换占位）：

```kotlin
package com.colortell.app.feature.palette

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.colortell.app.core.color.HarmonyType
import com.colortell.app.ui.components.ColorChip

@Composable
fun PaletteScreen(onNavigate: (String) -> Unit = {}) {
    val vm: PaletteViewModel = viewModel()
    val baseHex by vm.baseHex.collectAsState()
    val saved by vm.savedPalettes.collectAsState()
    val context = LocalContext.current

    vm.saveMessage?.let { msg ->
        LaunchedEffect(msg) {
            kotlinx.coroutines.delay(2000)
            vm.saveMessage = null
        }
        Text(msg, color = MaterialTheme.colorScheme.primary, style = MaterialTheme.typography.bodySmall)
    }

    LazyColumn(Modifier.fillMaxSize().padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        item {
            Card(Modifier.fillMaxWidth()) {
                Row(Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                    ColorChip(baseHex, size = 56.dp)
                    Spacer(Modifier.width(12.dp))
                    Column {
                        Text("基准色", style = MaterialTheme.typography.titleSmall)
                        Text(baseHex, style = MaterialTheme.typography.titleMedium)
                    }
                }
            }
        }
        val schemes = vm.schemesFor(baseHex)
        items(HarmonyType.entries.toList()) { type ->
            Card(Modifier.fillMaxWidth()) {
                Column(Modifier.padding(12.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(type.label, style = MaterialTheme.typography.titleSmall, modifier = Modifier.weight(1f))
                        TextButton(onClick = { vm.saveScheme(baseHex, type) }) { Text("保存色板") }
                    }
                    Spacer(Modifier.height(8.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        ColorChip(baseHex, size = 44.dp)
                        schemes[type].orEmpty().forEach { rgb ->
                            ColorChip(rgb.toHex(), size = 44.dp, onClick = { vm.setBase(rgb.toHex()) })
                        }
                    }
                }
            }
        }
        item { Text("收藏色板", style = MaterialTheme.typography.titleMedium) }
        items(saved, key = { it.id }) { p ->
            Card(Modifier.fillMaxWidth()) {
                Column(Modifier.padding(12.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(p.name, style = MaterialTheme.typography.titleSmall, modifier = Modifier.weight(1f))
                        IconButton(onClick = {
                            copyText(context, p.colors.joinToString("\n"))
                        }) { Icon(Icons.Filled.ContentCopy, contentDescription = "复制色值") }
                        IconButton(onClick = { vm.deletePalette(p) }) { Icon(Icons.Filled.Delete, contentDescription = "删除") }
                    }
                    Spacer(Modifier.height(8.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        p.colors.take(8).forEach { hex ->
                            ColorChip(hex, size = 36.dp, onClick = { vm.setBase(hex) })
                        }
                    }
                }
            }
        }
        if (saved.isEmpty()) {
            item { Text("还没有收藏的色板，点击上方“保存色板”收藏喜欢的配色方案。", style = MaterialTheme.typography.bodySmall) }
        }
    }
}

private fun copyText(context: Context, text: String) {
    val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
    cm.setPrimaryClip(ClipData.newPlainText("colortell", text))
}
```

实现要点：保存提示直接用顶部 Text 呈现（如上），2 秒后自动消失。

- [ ] **Step 3: 构建验证**

Run: `.\gradlew.bat :app:assembleDebug --no-daemon`
Expected: BUILD SUCCESSFUL。

- [ ] **Step 4: Commit**

```powershell
git add app; git -c user.name="Colortell Dev" -c user.email="dev@colortell.local" commit -m "feat(palette): harmony schemes and saved palettes"
```

---

### Task 12: 专业工具页（转换 / 色差 / 最近颜色）

**Files:**
- Create: `app/src/main/java/com/colortell/app/feature/tools/ToolsViewModel.kt`
- Modify: `app/src/main/java/com/colortell/app/feature/tools/ToolsScreen.kt`（替换占位）

- [ ] **Step 1: 实现** `ToolsViewModel.kt`：

```kotlin
package com.colortell.app.feature.tools

import android.app.Application
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.AndroidViewModel
import com.colortell.app.AppContainer
import com.colortell.app.core.color.*
import com.colortell.app.data.colorbook.ColorBookRepository
import com.colortell.app.data.colorbook.ColorEntry

enum class EditSource { HEX, RGB, LAB, LCH, CMYK, HSV, HSL }

class ToolsViewModel(app: Application) : AndroidViewModel(app) {

    private val store = AppContainer.colorStore
    private var currentRgb: Rgb = hexToRgb(store.current.value)

    var hexField by mutableStateOf(currentRgb.toHex())
    var rgbField by mutableStateOf("${currentRgb.r}, ${currentRgb.g}, ${currentRgb.b}")
    var labField by mutableStateOf("")
    var lchField by mutableStateOf("")
    var cmykField by mutableStateOf("")
    var hsvField by mutableStateOf("")
    var hslField by mutableStateOf("")

    init { syncAll(EditSource.HEX) }

    fun onFieldEdit(source: EditSource, text: String) {
        val rgb: Rgb? = try {
            when (source) {
                EditSource.HEX -> hexToRgb(text)
                EditSource.RGB -> parseRgb(text)
                EditSource.LAB -> labToRgb(parseLab(text))
                EditSource.LCH -> labToRgb(lchToLab(parseLch(text)))
                EditSource.CMYK -> cmykToRgb(parseCmyk(text))
                EditSource.HSV -> hsvToRgb(parseHsv(text))
                EditSource.HSL -> hslToRgb(parseHsl(text))
            }
        } catch (e: Exception) { null }
        if (rgb == null) {
            when (source) {
                EditSource.HEX -> hexField = text
                EditSource.RGB -> rgbField = text
                EditSource.LAB -> labField = text
                EditSource.LCH -> lchField = text
                EditSource.CMYK -> cmykField = text
                EditSource.HSV -> hsvField = text
                EditSource.HSL -> hslField = text
            }
            return
        }
        currentRgb = rgb
        store.set(rgb.toHex())
        syncAll(source)
    }

    private fun syncAll(skip: EditSource) {
        val rgb = currentRgb
        if (skip != EditSource.HEX) hexField = rgb.toHex()
        if (skip != EditSource.RGB) rgbField = "${rgb.r}, ${rgb.g}, ${rgb.b}"
        val lab = rgbToLab(rgb)
        if (skip != EditSource.LAB) labField = f1(lab.l) + ", " + f1(lab.a) + ", " + f1(lab.b)
        val lch = labToLch(lab)
        if (skip != EditSource.LCH) lchField = f1(lch.l) + ", " + f1(lch.c) + ", " + f1(lch.h)
        val cmyk = rgbToCmyk(rgb)
        if (skip != EditSource.CMYK) cmykField = p(cmyk.c) + ", " + p(cmyk.m) + ", " + p(cmyk.y) + ", " + p(cmyk.k)
        val hsv = rgbToHsv(rgb)
        if (skip != EditSource.HSV) hsvField = f1(hsv.h) + ", " + p(hsv.s) + ", " + p(hsv.v)
        val hsl = rgbToHsl(rgb)
        if (skip != EditSource.HSL) hslField = f1(hsl.h) + ", " + p(hsl.s) + ", " + p(hsl.l)
    }

    private fun f1(v: Double) = "%.1f".format(v)
    private fun p(v: Double) = "%.1f%%".format(v * 100)

    private fun nums(text: String): List<Double> =
        text.replace("%", "").split(",").map { it.trim().toDouble() }

    private fun parseRgb(t: String): Rgb {
        val n = nums(t); require(n.size == 3)
        return Rgb(n[0].toInt(), n[1].toInt(), n[2].toInt())
    }
    private fun parseLab(t: String): Lab { val n = nums(t); require(n.size == 3); return Lab(n[0], n[1], n[2]) }
    private fun parseLch(t: String): Lch { val n = nums(t); require(n.size == 3); return Lch(n[0], n[1], n[2]) }
    private fun parseCmyk(t: String): Cmyk { val n = nums(t); require(n.size == 4); return Cmyk(n[0] / 100, n[1] / 100, n[2] / 100, n[3] / 100) }
    private fun parseHsv(t: String): Hsv { val n = nums(t); require(n.size == 3); return Hsv(n[0], n[1] / 100, n[2] / 100) }
    private fun parseHsl(t: String): Hsl { val n = nums(t); require(n.size == 3); return Hsl(n[0], n[1] / 100, n[2] / 100) }

    // ---------- 色差 ----------
    var colorA by mutableStateOf("#FFFFFF")
    var colorB by mutableStateOf("#000000")

    fun deltaEResult(): Pair<Double, Double>? = try {
        val labA = rgbToLab(hexToRgb(colorA)); val labB = rgbToLab(hexToRgb(colorB))
        deltaE2000(labA, labB) to deltaE76(labA, labB)
    } catch (e: Exception) { null }

    // ---------- 最近颜色 ----------
    var queryColor by mutableStateOf(store.current.value)
    var nearest by mutableStateOf<List<Triple<Double, String, ColorEntry>>>(emptyList()) // (dE, bookName, entry)

    fun findNearest() {
        val books = ColorBookRepository.books(getApplication())
        val target = rgbToLab(hexToRgb(queryColor))
        nearest = books.flatMap { book ->
            book.colors.map { entry ->
                val dE = deltaE2000(target, rgbToLab(hexToRgb(entry.hex)))
                Triple(dE, book.bookName, entry)
            }
        }.sortedBy { it.first }.take(3)
    }
}
```

- [ ] **Step 2: 实现** `ToolsScreen.kt`（替换占位）：

```kotlin
package com.colortell.app.feature.tools

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.colortell.app.core.color.deltaEInterpretation
import com.colortell.app.ui.components.ColorChip

@Composable
fun ToolsScreen(onNavigate: (String) -> Unit = {}) {
    val vm: ToolsViewModel = viewModel()

    Column(
        Modifier.fillMaxSize().padding(16.dp).verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        ConverterCard(vm)
        DeltaECard(vm)
        NearestCard(vm)
    }
}

@Composable
private fun ConverterCard(vm: ToolsViewModel) {
    Card(Modifier.fillMaxWidth()) {
        Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text("色值转换", style = MaterialTheme.typography.titleMedium)
            Row(verticalAlignment = Alignment.CenterVertically) {
                ColorChip(vm.hexField.takeIf { it.length == 7 && it.startsWith("#") } ?: "#000000", size = 48.dp)
                Spacer(Modifier.width(12.dp))
                Column(Modifier.weight(1f)) {
                    FieldRow("HEX", vm.hexField) { vm.onFieldEdit(EditSource.HEX, it) }
                    FieldRow("RGB", vm.rgbField) { vm.onFieldEdit(EditSource.RGB, it) }
                }
            }
            FieldRow("Lab", vm.labField) { vm.onFieldEdit(EditSource.LAB, it) }
            FieldRow("LCH", vm.lchField) { vm.onFieldEdit(EditSource.LCH, it) }
            FieldRow("CMYK%", vm.cmykField) { vm.onFieldEdit(EditSource.CMYK, it) }
            FieldRow("HSV", vm.hsvField) { vm.onFieldEdit(EditSource.HSV, it) }
            FieldRow("HSL", vm.hslField) { vm.onFieldEdit(EditSource.HSL, it) }
        }
    }
}

@Composable
private fun FieldRow(label: String, value: String, onChange: (String) -> Unit) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Text(label, style = MaterialTheme.typography.labelMedium, modifier = Modifier.width(64.dp))
        OutlinedTextField(value = value, onValueChange = onChange, singleLine = true, modifier = Modifier.fillMaxWidth())
    }
}

@Composable
private fun DeltaECard(vm: ToolsViewModel) {
    Card(Modifier.fillMaxWidth()) {
        Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text("色差计算", style = MaterialTheme.typography.titleMedium)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                ColorChip(vm.colorA.takeIf { it.length == 7 } ?: "#000000")
                OutlinedTextField(vm.colorA, onValueChange = { vm.colorA = it.uppercase() }, singleLine = true, modifier = Modifier.weight(1f))
                ColorChip(vm.colorB.takeIf { it.length == 7 } ?: "#000000")
                OutlinedTextField(vm.colorB, onValueChange = { vm.colorB = it.uppercase() }, singleLine = true, modifier = Modifier.weight(1f))
            }
            vm.deltaEResult()?.let { (de2000, de76) ->
                Text("ΔE2000：%.2f · ΔE76：%.2f".format(de2000, de76))
                Text(deltaEInterpretation(de2000), style = MaterialTheme.typography.bodyMedium)
            }
        }
    }
}

@Composable
private fun NearestCard(vm: ToolsViewModel) {
    Card(Modifier.fillMaxWidth()) {
        Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text("最接近的色库颜色", style = MaterialTheme.typography.titleMedium)
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                ColorChip(vm.queryColor.takeIf { it.length == 7 } ?: "#000000")
                OutlinedTextField(vm.queryColor, onValueChange = { vm.queryColor = it.uppercase() }, singleLine = true, modifier = Modifier.weight(1f))
                Button(onClick = { vm.findNearest() }) { Text("查找") }
            }
            vm.nearest.forEach { (dE, bookName, entry) ->
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    ColorChip(entry.hex, size = 36.dp)
                    Column(Modifier.weight(1f)) {
                        Text(entry.name, style = MaterialTheme.typography.bodyMedium)
                        Text("$bookName · ${entry.hex} · ΔE %.2f".format(dE), style = MaterialTheme.typography.bodySmall)
                    }
                }
            }
        }
    }
}
```

- [ ] **Step 3: 构建验证**

Run: `.\gradlew.bat :app:assembleDebug --no-daemon`
Expected: BUILD SUCCESSFUL。

- [ ] **Step 4: Commit**

```powershell
git add app; git -c user.name="Colortell Dev" -c user.email="dev@colortell.local" commit -m "feat(tools): converter, delta-e and nearest color matching"
```

---

### Task 13: 色库浏览与搜索页

**Files:**
- Create: `app/src/main/java/com/colortell/app/feature/library/LibraryViewModel.kt`
- Modify: `app/src/main/java/com/colortell/app/feature/library/LibraryScreen.kt`（替换占位）

- [ ] **Step 1: 实现** `LibraryViewModel.kt`：

```kotlin
package com.colortell.app.feature.library

import android.app.Application
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.AndroidViewModel
import com.colortell.app.AppContainer
import com.colortell.app.data.colorbook.ColorBook
import com.colortell.app.data.colorbook.ColorBookRepository
import com.colortell.app.data.colorbook.ColorEntry
import com.colortell.app.data.colorbook.searchColors

class LibraryViewModel(app: Application) : AndroidViewModel(app) {

    val books: List<ColorBook> = ColorBookRepository.books(app)
    var selectedBook by mutableIntStateOf(0)
    var query by mutableStateOf("")
    var detail by mutableStateOf<ColorEntry?>(null)

    val searchResults: List<Pair<ColorBook, ColorEntry>>
        get() = searchColors(books, query)

    fun setAsCurrent(hex: String) = AppContainer.colorStore.set(hex)
}
```

- [ ] **Step 2: 实现** `LibraryScreen.kt`（替换占位）：

```kotlin
package com.colortell.app.feature.library

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.colortell.app.core.color.hexToRgb
import com.colortell.app.core.color.rgbToLab
import com.colortell.app.core.color.rgbToCmyk
import com.colortell.app.ui.components.ColorChip

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LibraryScreen(onNavigate: (String) -> Unit = {}) {
    val vm: LibraryViewModel = viewModel()

    Column(Modifier.fillMaxSize().padding(16.dp)) {
        OutlinedTextField(
            value = vm.query,
            onValueChange = { vm.query = it },
            placeholder = { Text("搜索颜色名称 / 拼音 / HEX") },
            singleLine = true,
            modifier = Modifier.fillMaxWidth(),
        )
        Spacer(Modifier.height(8.dp))

        if (vm.query.isBlank()) {
            ScrollableTabRow(selectedTabIndex = vm.selectedBook) {
                vm.books.forEachIndexed { i, book ->
                    Tab(selected = vm.selectedBook == i, onClick = { vm.selectedBook = i }, text = { Text(book.bookName) })
                }
            }
            Spacer(Modifier.height(8.dp))
            ColorGrid(
                colors = vm.books[vm.selectedBook].colors.map { it.hex },
                onPick = { hex -> vm.detail = vm.books[vm.selectedBook].colors.first { it.hex == hex } },
            )
        } else {
            val results = vm.searchResults
            LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                items(results) { (book, entry) ->
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        ColorChip(entry.hex, size = 40.dp, onClick = { vm.detail = entry })
                        Column(Modifier.weight(1f)) {
                            Text(entry.name, style = MaterialTheme.typography.bodyMedium)
                            Text("${book.bookName} · ${entry.hex}", style = MaterialTheme.typography.bodySmall)
                        }
                    }
                }
                if (results.isEmpty()) item { Text("未找到匹配的颜色") }
            }
        }
    }

    vm.detail?.let { entry ->
        ColorDetailSheet(entry, onDismiss = { vm.detail = null }, onUse = { vm.setAsCurrent(entry.hex) })
    }
}

@Composable
private fun ColorGrid(colors: List<String>, onPick: (String) -> Unit) {
    LazyColumn(Modifier.fillMaxSize()) {
        items(colors.chunked(6)) { row ->
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.padding(vertical = 4.dp)) {
                row.forEach { hex -> ColorChip(hex, size = 48.dp, onClick = { onPick(hex) }) }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ColorDetailSheet(entry: com.colortell.app.data.colorbook.ColorEntry, onDismiss: () -> Unit, onUse: () -> Unit) {
    ModalBottomSheet(onDismissRequest = onDismiss) {
        Column(Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                ColorChip(entry.hex, size = 64.dp)
                Column {
                    Text(entry.name, style = MaterialTheme.typography.titleLarge)
                    if (entry.alias.isNotBlank()) Text(entry.alias, style = MaterialTheme.typography.bodySmall)
                }
            }
            val rgb = hexToRgb(entry.hex)
            val lab = rgbToLab(rgb)
            val cmyk = rgbToCmyk(rgb)
            Text("HEX：${entry.hex}")
            Text("RGB：${rgb.r}, ${rgb.g}, ${rgb.b}")
            Text("Lab：%.1f, %.1f, %.1f".format(lab.l, lab.a, lab.b))
            Text("CMYK：%.0f%%, %.0f%%, %.0f%%, %.0f%%".format(cmyk.c * 100, cmyk.m * 100, cmyk.y * 100, cmyk.k * 100))
            Button(onClick = { onUse(); onDismiss() }, modifier = Modifier.fillMaxWidth()) {
                Text("设为当前颜色")
            }
            Spacer(Modifier.height(24.dp))
        }
    }
}
```

- [ ] **Step 3: 构建验证**

Run: `.\gradlew.bat :app:assembleDebug --no-daemon`
Expected: BUILD SUCCESSFUL。

- [ ] **Step 4: Commit**

```powershell
git add app; git -c user.name="Colortell Dev" -c user.email="dev@colortell.local" commit -m "feat(library): colorbook browsing, search and detail sheet"
```

---

### Task 14: 最终验证（全量测试 + 构建 + 模拟器）

**Files:** 无新增；验证产物记录到 `docs/environment.md` 追加段落。

- [ ] **Step 1: 全量单元测试**

Run: `.\gradlew.bat :app:testDebugUnitTest --no-daemon`
Expected: BUILD SUCCESSFUL，全部测试 PASS（预计 30+ 个测试）。

- [ ] **Step 2: 发布构建**

Run: `.\gradlew.bat :app:assembleDebug --no-daemon`
Expected: `app\build\outputs\apk\debug\app-debug.apk` 生成。

- [ ] **Step 3: 启动模拟器并安装**

```powershell
$sdk = "$env:LOCALAPPDATA\Android\Sdk"
Start-Process -FilePath "$sdk\emulator\emulator.exe" -ArgumentList "-avd pixel_api35 -no-snapshot -gpu swiftshader_indirect"
# 等待启动完成（可能 1~3 分钟）
& "$sdk\platform-tools\adb.exe" wait-for-device
& "$sdk\platform-tools\adb.exe" shell getprop sys.boot_completed
```
Expected: `sys.boot_completed` 输出 `1`。
然后安装并启动：
```powershell
& "$sdk\platform-tools\adb.exe" install -r "app\build\outputs\apk\debug\app-debug.apk"
& "$sdk\platform-tools\adb.exe" shell am start -n com.colortell.app/.MainActivity
& "$sdk\platform-tools\adb.exe" exec-out screencap -p > "docs\screenshot_home.png"
```
Expected: 安装成功；截图文件非空（用图片查看确认首页渲染正常、底部导航四个页签可见）。

**若模拟器无法启动**（如缺少硬件虚拟化）：记录到 `docs/environment.md`，以“全量单元测试通过 + APK 构建成功”作为验证基线，在最终报告中说明需真机验证的项（相机取色、图片取色、Room 持久化）。

- [ ] **Step 4: 逐页验证（模拟器可用时）**

通过 adb 依次点击底部导航四个页签并截图（`adb shell input tap x y` + `exec-out screencap -p`），确认：
1. 取色页：点“选择图片”弹出系统相册选择器；相机页签显示预览或权限提示。
2. 配色页：基准色卡 + 5 套配色方案渲染；“保存色板”后收藏列表出现新条目。
3. 工具页：修改 HEX 输入后 RGB/Lab/LCH/CMYK/HSV/HSL 各行联动更新；色差结果显示数值与解读。
4. 色库页：5 个库页签切换正常；搜索“红”有结果；点色块弹出详情卡片。

- [ ] **Step 5: 清理与提交**

停止模拟器（`& "$sdk\platform-tools\adb.exe" emu kill`），将截图与验证记录提交：
```powershell
git add docs; git -c user.name="Colortell Dev" -c user.email="dev@colortell.local" commit -m "chore: final verification evidence"
```

---

## 自检记录

**规格覆盖检查**（对照设计文档逐节）：
- 取色器（图片主色板 + 点按 + 相机）→ Task 6 算法 + Task 10 UI ✔
- 配色方案五类 + 色板收藏/删除/导出（复制）→ Task 5 算法 + Task 8 存储 + Task 11 UI ✔
- 色值转换（HEX/RGB/Lab/LCH/CMYK/HSV/HSL）→ Task 3 + Task 12 ✔（XYZ/Yxy 未作为 UI 展示项，属于工业计算中间量，符合消费化定位）
- 色差 ΔE2000/ΔE76 + 解读 → Task 4 + Task 12 ✔
- 最接近颜色匹配 → Task 4/3 基础 + Task 12 ✔
- 内置色库（中国/CSS/Material/Tailwind/日本，浏览+搜索）→ Task 7 + Task 13 ✔（设计文档中 RAL 未列入最终清单，以 spec 第 5 节为准：实际 spec 清单为中国传统色/CSS/Material/Tailwind/日本传统色，一致）
- 完全离线：无任何网络权限与请求（Manifest 未声明 INTERNET）✔
- 活力缤纷主题 → Task 2 Theme.kt ✔
- MVP 验收 1–7 → Task 14 逐项对应 ✔

**依赖顺序**：Task 1→2→(3、4、5、6 串行或并行均可，建议串行)→(7、8)→9→10→11→12→13→14。Task 3 的转换函数被 Task 4/5/10/11/12/13 依赖；Task 9 的外壳被 Task 10–13 依赖。

**风险清单**：
1. 模拟器依赖硬件虚拟化，不可用时降级为构建+单测验证（已在 Task 14 说明）。
2. 色库数据网络抓取失败时使用内置降级数据集（已在 Task 7 说明）。
3. PANTONE 等版权色库未内置，符合设计约束。
