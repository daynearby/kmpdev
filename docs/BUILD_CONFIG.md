# RT 构建配置文档

> **所属域**: 规范域 | **加载策略**: 按需加载
> **版本**: 1.1.0 | **创建日期**: 2026-08-06

RT 为 Kotlin Multiplatform 跨平台应用（Android + iOS），本文档基于根目录 `build.gradle.kts`、`settings.gradle.kts`、`gradle/libs.versions.toml`、`gradle.properties` 与各模块 `build.gradle.kts` 整理。

## 一、构建环境概览

| 项 | 值 |
|----|----|
| 项目名 | RT（`rootProject.name = "RT"`） |
| Gradle | 9.4.1（wrapper，见 `gradle/wrapper/gradle-wrapper.properties`） |
| AGP | 9.2.1 |
| Kotlin | 2.4.0 |
| KSP | 2.3.9 |
| compose 编译器插件 | 随 Kotlin 2.4.0（`org.jetbrains.kotlin.plugin.compose`） |
| Android compileSdk | 37（`libs.versions.android.compileSdk`）；`:app` Android 目标使用 `release(36) { minorApiLevel = 1 }` |
| Android minSdk | 24 |
| Android targetSdk | 36 |
| JVM target | `:androidApp` = JVM_11；`:core` / `:shared` = JVM_21 |
| 仓库 | google（androidx/android/com.google）、mavenCentral、gradlePluginPortal、jitpack |
| 构建缓存 | 已开启：`org.gradle.configuration-cache=true`、`org.gradle.caching=true` |
| JVM 参数 | `org.gradle.jvmargs=-Xmx4096M -Dfile.encoding=UTF-8`、`kotlin.daemon.jvmargs=-Xmx3072M` |

### Gradle 特性

- 启用 `TYPESAFE_PROJECT_ACCESSORS`，模块间依赖使用类型安全访问器（如 `projects.core`）。
- `gradle.properties` 中 `android.nonTransitiveRClass=true`、`android.useAndroidX=true`。
- `kotlin.native.ignoreDisabledTargets=true`（Windows 上跳过 iOS 模拟器 target 编译）。

## 二、模块架构

| 模块 | 类型 | 职责 | 关键构建配置 |
|------|------|------|------|
| `:androidApp` | Android Application | Android 壳入口，applicationId `com.example.rt`，装配各业务模块 | AGP 9 + Compose Multiplatform；`compileSdk` 37；minSdk 24 / targetSdk 36；JVM target 11；`versionCode 1`、`versionName "1.0"`；release 未启用 minify |
| `:app` | KMP Android Library（AGP `com.android.kotlin.multiplatform.library`） | 业务装配，含 Compose App 根组件与路由、iOS 入口 `MainViewController` | 目标：`android`（compose 资源 `androidResources.enable = true`）、`iosArm64` / `iosSimulatorArm64`；CocoaPods 已启用（`podfile = ../iosApp/Podfile`，deploymentTarget 15.0），framework `Shared`（`isStatic = true`）；iosX64 已注释 |
| `:core` | KMP | 基础层：Ktor 网络 / Ktorfit、SQLDelight、MMKV、Koin、XLog 日志等 | JVM target 21；SQLDelight 插件生成 |
| `:shared` | KMP | 共享 domain 层 | JVM target 21；含 commonTest / iosTest |
| `:feature:home` | KMP | 首页业务功能 | compileSdk 使用 `libs.versions.android.compileSdk` |
| `:feature:user` | KMP | 用户业务功能 | 同上 |
| `:iosApp` | Xcode 工程 | iOS 壳（`iosApp/iosApp.xcworkspace` + `Podfile`），CocoaPods 引入 `:app` framework | 非 Gradle 模块，需 macOS + Xcode + CocoaPods；部署目标 iOS 15.0 |

依赖关系（数据流方向）：`:androidApp` / `:iosApp` → `:app` → `:feature:home` / `:shared`；`:app` → `:core` / `:shared`；业务模块 → `:core`。

## 三、框架依赖检测表

以下依赖均在 `gradle/libs.versions.toml` 中声明，且被对应模块实际引用：

| 框架 | 版本 | 使用状态 | 说明 |
|------|------|---------|------|
| Compose Multiplatform | 1.11.1 | 已使用 | `:app` / `:androidApp` 启用 compose 插件 |
| Material3 | 1.11.0-alpha07 | 已使用 | `compose.material3` |
| Navigation Compose（KMP） | 2.9.1 | 已使用 | `org.jetbrains.androidx.navigation:navigation-compose` |
| Ktor | 3.5.1 | 已使用 | `:core`，含 okhttp / darwin 引擎、content-negotiation、logging |
| Ktorfit | 2.7.5 | 已使用 | `:core`，KSP 代码生成 |
| SQLDelight | 2.1.0 | 已使用 | `:core`，android-driver / native-driver，`.sq` 文件生成 |
| MMKV | 2.4.0 / mmkv-kotlin 1.3.2 | 已使用 | `:core` 缓存层 |
| Koin | 4.0.0 | 已使用 | `:core` / `:app` / `:androidApp`（koin-core / koin-compose / koin-android） |
| Kermit | 2.0.4 | 已使用 | `:core` 日志 |
| kmp-xlog | 1.5.0 | 已使用 | `:core` 日志 |
| Coil 3 | 3.4.0 | 已使用 | coil-compose + coil-network-okhttp |
| kotlinx-serialization | 1.7.3 | 已使用 | 序列化插件已应用 |
| kotlinx-coroutines | 1.11.0 | 已使用 | core / android |
| AndroidX Lifecycle（KMP） | 2.9.0 | 已使用 | `lifecycle-viewmodel-compose` / `lifecycle-runtime-compose` |
| Kotest + Mockative | 5.9.0 / 1.5.0 | 已使用 | `:shared` 测试 |

> 注：`androidx.lifecycle:lifecycle-runtime-compose/ktx`（2.11.0-beta01）仅供 `:androidApp` 壳使用，commonMain 不引用。

## 四、构建命令

在项目根目录执行（Windows 用 `.\gradlew`，macOS / Linux 用 `./gradlew`）：

| 命令 | 说明 |
|------|------|
| `.\gradlew :androidApp:assembleDebug` | 构建 Android Debug APK（主应用） |
| `.\gradlew :androidApp:assembleRelease` | 构建 Android Release APK |
| `.\gradlew :androidApp:installDebug` | 安装 Debug 包到已连接设备 |
| `.\gradlew :shared:allTests` / `:shared:testDebugUnitTest` | 运行共享模块测试 |
| `.\gradlew clean` | 清理构建产物 |
| `.\gradlew :androidApp:dependencies` | 查看依赖树（排查依赖冲突） |
| `.\gradlew tasks` | 列出可用任务 |

首次构建需先执行 Gradle Sync（Android Studio 自动触发），或 `.\gradlew --version` 校验 wrapper。

## 五、iOS / CocoaPods 集成

iOS 壳 `:iosApp` 通过 CocoaPods 加载 KMP 产出的静态 framework；Kotlin 侧由 `:app` 的 `kotlin.cocoapods` 插件统一构建（`587b06e` 接通）。以下按实现路径分为三步：**添加依赖 → 声明接口/方法 → 具体调用**。

### 5.1 添加依赖

**Gradle 侧**（`app/build.gradle.kts`）：

| 项 | 值 |
|----|----|
| 插件 | `alias(libs.plugins.kotlin.cocoapods)`（`org.jetbrains.kotlin.native.cocoapods`，需 macOS 环境） |
| `cocoapods {}` 块 | `podfile = project.file("../iosApp/Podfile")`、`ios.deploymentTarget = "15.0"`、`framework { baseName = "Shared"; isStatic = true }`（对应 Swift `import Shared`） |
| native 目标 | `iosArm64` / `iosSimulatorArm64` → `binaries.framework { baseName = "appKit" }`（直接 framework 目标名；`iosX64` 已注释） |
| 版本目录 | `gradle/libs.versions.toml`：`mmkv-kmp = "1.3.2"`、`kmp-xlog = "1.5.0"`、`koin = "4.0.0"`、`kermit = "2.0.4"`（均在 `:core` 声明） |

**CocoaPods 侧**（`iosApp/Podfile`）：

| 声明 | 说明 |
|------|------|
| `platform :ios, '15.0'` + `use_frameworks!` | iOS 壳全局平台与 framework 模式 |
| `pod 'MMKV'` | 腾讯 MMKV ObjC pod，mmkv-kotlin 的原生对应 |
| `pod 'kmp_xlog', '~> 1.5.0'` | Mars XLog 原生库，版本需与 Gradle `kmp-xlog`（1.5.0）一致，否则原生库链接失败 |
| `pod 'app', :path => '../app'` | 指向 KMP 入口模块（本地生成的 podspec），打包 app / shared / core / feature 全部 Kotlin 代码 |
| `post_install` 钩子 | 统一各 Pod 的 `IPHONEOS_DEPLOYMENT_TARGET = 15.0`（MMKV 等声明的 13.0 会导致构建报错） |

**生成产物**：`app/app.podspec` / `core/core.podspec` / `shared/shared.podspec`（由 Gradle 生成）——`vendored_frameworks` 指向 `Shared.framework`，`xcconfig` 设 `ENABLE_USER_SCRIPT_SANDBOXING=NO`，`script_phases` 在 before_compile 执行 `./gradlew :app:syncFramework`（已移除 Xcode 旧 `Compile Kotlin Framework` 脚本阶段）。

### 5.2 声明接口与方法（Kotlin 侧导出）

| 声明 | 位置 | 说明 |
|------|------|------|
| `setupIosApp()` | `app/src/iosMain/.../app/IosAppInit.kt` | 顶层函数，幂等（Koin 已启动则直接返回）；内含 `iosModule`（注入 `BASE_URL` / `RequestParams`）与 `documentsDirectory()`（沙箱 Documents）；**函数名不能以 `init` 开头，否则 Kotlin/Native 导出到 Swift 会被改名 `doXxx`** |
| `MainViewController()` | `app/src/iosMain/.../app/MainViewController.kt` | `= ComposeUIViewController { App() }`；自 `:shared` 迁入，避免 `App()` 所在的 `:app` 反向依赖 `:shared` 造成循环引用 |
| `Platform.ios.kt` | `app/src/iosMain/.../app/` | commonMain `expect` 的 iOS actual |
| `initMMKV(param: Any)` | `core` commonMain `expect` → iosMain `actual` | iOS 以 Documents 路径作为根目录 |
| `initLogStorage(context, logDir, isDebug)` | `core` commonMain `expect` → iosMain `actual` | iOS 实现不实际使用 context/logDir，Mars XLog 内部自选路径 |
| `isDebugBuild()` | `core` commonMain `expect` → iosMain `actual` | 基于 `Platform.isDebugBinary` |

> Android 对照：`androidApp/App.kt#onCreate` 同序初始化（`initLogStorage → initMMKV → startKoin (+androidContext)`），两端初始化顺序保持一致。

### 5.3 具体调用（Swift 侧装配）

| 调用点 | 位置 | 内容 |
|--------|------|------|
| 应用初始化 | `iosApp/iosApp/iOSApp.swift` | `import Shared`；`init()` 调用 `IosAppInitKt.setupIosApp()`，依次执行 日志（kermit + XLog）→ MMKV（沙箱 Documents）→ `startKoin { modules(iosModule, coreModule, coreModuleIOS, shareModule, userModule, homeModule) }` |
| UI 挂载 | `iosApp/iosApp/ContentView.swift` | `import Shared`；`UIViewControllerRepresentable` 包装 `MainViewControllerKt.MainViewController()` |
| 应用配置 | `iosApp/Configuration/Config.xcconfig` | `PRODUCT_NAME=RT`、`PRODUCT_BUNDLE_IDENTIFIER=com.example.rt.RT`、`MARKETING_VERSION=1.0` |

- **构建流程**：`cd iosApp && pod install`（首次生成 `iosApp.xcworkspace` 与 `Pods/`）→ 用 Xcode 打开 `iosApp/iosApp.xcworkspace`（含 `iosApp.xcodeproj` + `Pods/Pods.xcodeproj`，**不是** `.xcodeproj`）→ Run；构建时由 podspec `script_phases` 自动执行 `:app:syncFramework` 生成 `Shared.framework`。
> - framework 名称不含冒号：`feature:home` / `feature:user` 的 framework baseName 分别取 `homeKit` / `userKit`。

---

## 六、签名配置

- 当前 `androidApp/build.gradle.kts` **未配置自定义 signingConfigs**，release 构建使用默认调试签名。
- `release` buildType 仅关闭 minify（`isMinifyEnabled = false`），未启用 R8 混淆。
- 发布正式包前需在 `androidApp` 模块补充 `signingConfigs`（storeFile / storePassword / keyAlias / keyPassword）与 `versionCode` / `versionName` 升级。

## 七、版本历史

| 版本 | 变更 | 提交 |
|------|------|------|
| 1.0.0 | 项目初始化：KMP 骨架、模块划分、核心依赖接入 | `cfd5e50` / `9b25774` |
| 1.0.0 | 修复 Koin 依赖初始化遗漏 | `cdbfab3` |
| 1.0.0 | 修复 iOS 编译失败并接通 CocoaPods 集成（入口迁至 `:app`、framework 统一 `Shared`、Podfile/podspec 接入） | `587b06e` |
| 1.0.0 | gitignore 忽略 Pods 与 Xcode 用户状态文件 | `318b23e` |
| 1.0.0 | 统一各模块 compileSdk 为 37（修复 AAR 元数据校验失败） | 本次提交 |
| 1.0.0 | iOS 启动装配：MMKV/Koin 初始化 + `pod 'kmp_xlog'`（Mars XLog 原生库） | 本次提交 |
| 1.1.0 | 重组「iOS / CocoaPods 集成」章节为「添加依赖 → 声明接口/方法 → 具体调用」三段式（纯文档重排，无代码变更） | 本次提交 |

依赖版本号集中管理于 `gradle/libs.versions.toml` 的 `[versions]`，升级统一在此修改并同步各模块引用。
