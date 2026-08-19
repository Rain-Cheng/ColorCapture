# ColorTell 本地 Android 开发环境

> 记录日期：2026-08-18　|　机器：Windows 25H2 (10.0.26200)　|　用户：cuiji

## JDK

- 发行版：Eclipse Temurin (Hotspot) OpenJDK 17.0.20+8（zip 免安装方式部署）
- 路径：`C:\Program Files\Eclipse Adoptium\jdk-17.0.20.8-hotspot`
- 验证输出：

```text
openjdk version "17.0.20" 2026-07-21
OpenJDK Runtime Environment Temurin-17.0.20+8 (build 17.0.20+8)
OpenJDK 64-Bit Server VM Temurin-17.0.20+8 (build 17.0.20+8, mixed mode, sharing)
```

## Android SDK

- SDK 根目录（`ANDROID_HOME` 建议值）：`C:\Users\cuiji\AppData\Local\Android\Sdk`
- 命令行工具：cmdline-tools 12.0（`commandlinetools-win-11076708_latest.zip`），位于 `<SDK>\cmdline-tools\latest`

### 已安装组件（`sdkmanager --list_installed`）

| 组件 | 版本 |
| --- | --- |
| `build-tools;35.0.0` | 35.0.0 |
| `emulator` | 37.1.11 |
| `platform-tools`（adb 1.0.41 / 37.0.1） | 37.0.1 |
| `platforms;android-35` | 2 |
| `system-images;android-35;google_apis;x86_64` | 9 |

所有 SDK 许可证已通过 `sdkmanager --licenses` 接受。

## AVD 模拟器

- 名称：`pixel_api35`（设备 profile：pixel，系统镜像：android-35 / google_apis / x86_64）
- 验证：`& "$env:LOCALAPPDATA\Android\Sdk\emulator\emulator.exe" -list-avds` 输出 `pixel_api35`
- 启动命令：`& "$env:LOCALAPPDATA\Android\Sdk\emulator\emulator.exe" -avd pixel_api35`

## 构建命令示例（PowerShell）

```powershell
$env:JAVA_HOME = "C:\Program Files\Eclipse Adoptium\jdk-17.0.20.8-hotspot"
$env:ANDROID_HOME = "$env:LOCALAPPDATA\Android\Sdk"
.\gradlew.bat :app:assembleDebug        # 构建 Debug APK
.\gradlew.bat test                      # 运行单元测试
.\gradlew.bat :app:connectedDebugAndroidTest   # 模拟器上运行仪器测试（需先启动 AVD）
```

## 安装备注

- 本机无法直连 GitHub，winget 下载 Temurin MSI 失败（0x80072efd）；改用 Adoptium 官方 zip 经镜像下载后解压部署，字节数与 API 元数据一致（190,818,901）。
- `sdkmanager` / `avdmanager` 交互确认均以管道输入 `y` / `no` 方式非交互完成。
- Gradle wrapper 的 `distributionUrl` 因本机无法直连 services.gradle.org，已改用腾讯云镜像：`https://mirrors.cloud.tencent.com/gradle/gradle-8.7-bin.zip`（见 `gradle/wrapper/gradle-wrapper.properties`）。

## 最终验证记录

- 日期：2026-08-19
- 单元测试：84 个全部通过
- APK 构建：成功，大小 12.4 MB
- 权限检查：仅 CAMERA，无 INTERNET（符合离线要求）
- 模拟器验证：跳过（需硬件虚拟化支持），以单测+构建为验证基线
- 需真机验证项：相机取色、图片取色、Room 持久化
