# kmpdev

> **所属域**: 核心域 | **加载策略**: 必加载

一个Kotlin-Multiplatform项目，支持android、iOS，后面还会支持鸿蒙（快手已经在上面实践了），一套代码多端用，并且性能跟原生差不多，只有类型转换的一小开销，作为跨平台方向更加合适。

另外腾讯的Kuikly是基于Kotlin MultiPlatform(KMP)构建的跨端开发框架，面向客户端开发的全新跨端解决方案， 可以使用 Kotlin 原生开发语言创建Android、iOS、鸿蒙、Web、小程序应用。

## 项目方向

 方案1，全部UI使用Compose，业务逻辑、基础功能使用 Kotlin Multiplatform，（:core + :domain + 业务:feature:* 模块 + :app + :androidApp / :iosApp）
 方案2，UI使用各平台控件，这样可以保持对应平台的UI特性，业务逻辑、基础功能使用 Kotlin Multiplatform，（:core + :domain + 业务:feature:* 模块 +  android UI / iOS UI 直接调用）
> 现在先试试方案1，尝试完再尝试方案2。
> 方案1 compose UI在iOS上渲染也还行，但毕竟是Skia 引擎确实不如原生，质感不好，截图到去对比就比较明显。
> 方案2可以保持对应平台原生UI特性，似乎这个更加理想。

### 为什么不是用Flutter？

用过Flutter，在复杂交互的UI上面不够满意，只能做一些简单交互的UI，并且帧率不够稳定，连60帧都稳定不了（之前还有个bug，120帧的手机也只能跑60帧，原来是Flutter framework 固定了60fps，好像最近2年才解决）

### KMP vs Flutter (共享逻辑) 性能对比

| 对比维度 | KMP (Kotlin Multiplatform) | Flutter |
| :--- | :--- | :--- |
| **实现原理** | **编译时多态**：`expect/actual` 在编译期将共享逻辑分别编译为各平台的**原生机器码**（iOS **上直接运行在系统上，而非 JVM**）或**字节码**（Android）。 | **自带渲染引擎**：共享的Dart代码运行在Dart VM上，UI通过**Skia 引擎**直接绘制，不依赖原生组件。 |
| **UI 层性能** | **原生级别**：如果使用原生UI组件（如 UIKit/SwiftUI），性能与纯原生应用无异。 | **高性能自绘**：渲染性能优秀且稳定，但在复杂交互或动画场景下，可能略逊于直接调用原生API的KMP。 |
| **逻辑层性能** | **极高**：直接执行原生机器码，**无额外运行时开销**。 | **良好**：在Dart VM上运行，但无桥接（Bridge）开销。 |
| **启动性能** | **快**：接近原生应用。 | **相对较慢**：需要初始化Dart VM，导致启动时间较长，比原生慢。 |
| **内存与CPU效率** | **更优**：最终编译为对应指令集的机器码（LLVM 技术），只有一些类型转换的开销。| **相对较高**：因自带渲染引擎和Dart VM，内存和CPU占用通常高于原生和 KMP，在多引擎模式下内存占用会更高。 |
| **包体积** | **更小**：增加Kotlin代码和运行时库，体积增量小。 | **更大**：必须打包整个Dart引擎，android单指令集打包会增加3MB，并且还在增加。 |
| **电池效率** | **更优**：由于资源消耗更低，通常更省电。 | **相比之下**：更高的CPU和内存占用，会更耗电、发热明显。 |

> 但是世事无绝对，选择哪种方案取决于具体场景和目标（当然是基于共用一套代码的原则）：
>
> * 如果目标是**极致的性能、原生体验和资源效率**，并且希望尽可能复用现有的 Kotlin/Android 技能，**KMP + 原生 UI** 是更优的选择。iOS也开始搞**Swift共享逻辑 + 原生UI**。
> * 如果目标是**快速开发和线上验证、统一的 UI 外观**，**Flutter** 可以更高效，依赖库的基础功能不符合预期还是要自己改，flutter的第三方库都比较基础，没有经过大范围验证，基本都是会自己本地维护一套，甚至重写；并且时间长了各种库停止维护，依赖库替换升级还是要花不少时间。

## 项目架构

采用 **MVVM（Model-View-ViewModel）+ Clean Architecture** 组合设计模式：

| 模式 | 发挥作用 | 层面 |
|:---|:---|:---|
| **MVVM** | UI 与业务逻辑解耦，状态驱动视图更新 | UI Layer ↔ Domain Layer |
| **Clean Architecture** | 分层隔离，依赖规则（外层依赖内层） | Domain ↔ Data ↔ Platform |
| **Repository Pattern** | 数据源抽象，统一数据访问入口 | Domain ↔ Data |
| **UDF（单向数据流）** | 数据只能单向流动，状态变化可预测 | 跨所有层 |

### 方案1的结构（当前采用）

```
:androidApp / :iosApp        ← 壳工程（仅初始化 + 调用 App()）
         │
         ▼
       :app                   ← 总装模块：根 NavHost + Koin 注入聚合 + App() 入口
         │
    ┌────┼────┐
    ▼    ▼    ▼
:feature:*                    ← 业务功能模块（:home / :user / :player），依赖 :domain
         │
         ▼
      :domain                 ← 领域层：跨 feature 模型、Repository 接口、UseCase、DI（不含 UI）
         │
    ┌────┴────┐
    ▼         ▼
  :core     :core-ui          ← 基础设施（网络/缓存/数据库/日志/DI）｜ Compose UI 基座（主题/ViewModel）
```

### 方案2的结构（后续验证方向）

```
android原生 / iOS原生        ←  使用原生UI、路由、图片加载
         │
         ▼
    ┌────┼────┐
    ▼    ▼    ▼
:feature:*  …  …              ← 业务功能模块，Koin 注入聚合，提供数据监听、更新接口，依赖 :domain
         │
         ▼
      :domain                 ← 领域层：Repository接口、领域模型、UseCase
         │
         ▼
       :core                  ← 基础设施：网络/缓存/数据库/日志/DI（不含 UI）
```

## 功能模块

| 模块 | 职责 | 关键实现 |
|:---|:---|:---|
| `:core` | KMP 基础设施，不含 UI | Ktor/Ktorfit 网络层、`CacheThenNetworkStrategy` 缓存优先策略、401 刷新重试链、MMKV 缓存与安全存储、SQLDelight 数据库、Kermit/kmp-xlog 日志、Koin 基础装配 |
| `:core-ui` | 纯 Compose UI 基座（11-26 从 `:core` 拆出，包名不变） | `RTTheme` / `RTDarkPressTheme`、`RTViewModel`、无涟漪按压指示 |
| `:domain` | 跨 feature 领域层，不含 UI | `User` / `Auth` 模型、`UserRepository` / `AuthApi` 接口、`GetUserUseCase` / `LoginUseCase` / `ReadUserUseCase` / `SaveUserUseCase`、领域 DI |
| `:feature:home` | 首页业务 | Ktorfit `/app/page` 请求 + `GetFeedUseCase` 缓存策略 + `HomeViewModel`，含图片、按钮与播放器入口 |
| `:feature:user` | 用户与鉴权数据 | `/token/refresh` API、`TokenRefreshUseCase`（实现 core 的 `TokenRefresher`）、本地用户读取、登录/用户 Repository；暂无 UI 层 |
| `:feature:player` | 视频播放 | commonMain 控制契约与自绘控制层；Android Media3/ExoPlayer、iOS AVPlayer 双端内核；全屏/倍速/进度/错误恢复 |
| `:app` | 总装与导航 | 根 `App()`、Compose Navigation 类型安全 `NavHost`（当前路由：`Home`、`Player`）、Koin 根装配、Android/iOS 平台初始化 |
| `:androidApp` / `:iosApp` | 平台壳 | Android `MainActivity.setContent { App() }`；iOS SwiftUI + `UIViewControllerRepresentable` 桥接 `MainViewController()` |

> 各模块详细职责见模块目录下的 `DOMAIN.md`；模块依赖与构建配置见 [docs/BUILD_CONFIG.md](docs/BUILD_CONFIG.md)。

## 技术选型

| 分类 | 方案 | 版本 | 选型理由 |
|:---|:---|:---|:---|
| **构建工具** | Gradle Wrapper | 9.4.1 | 9.0 破坏性更新，关联 Kotlin / Android Studio / AGP 版本 |
| **AGP** | Android Gradle Plugin | 9.2.1 | 兼容新 Android 版本（Android 16 → AGP 8.13.0，Android 17 → AGP 9.1.1） |
| **Kotlin** | Kotlin | 2.4.0 | 与 CMP 1.11.1 / KSP 2.3.9 配套 |
| **Android SDK** | compileSdk / minSdk / targetSdk | 37 / 24 / 37 | 10-17 统一至 37，解决 androidx.core 与 mmkv-kotlin 元数据冲突 |
| **iOS 目标** | iosArm64 / iosSimulatorArm64 | deployment 15.0 | Xcode + CocoaPods 壳工程；当前无 desktop / JS / WASM 目标 |
| **UI 框架** | Compose Multiplatform | 1.11.1 | UI 完全共享，Kotlin UI |
| **DI** | Koin | 4.0.0 | KMP 生态最成熟的 DI 框架 |
| **日志门面** | Kermit | 2.0.4 | Touchlab 出品，社区成熟，默认对接各平台原生日志 |
| **本地日志存储** | kmp-xlog | 1.5.0 | 基于腾讯 Mars XLog 封装 |
| **数据库** | SQLDelight | 2.1.0 | 编译期生成强类型 Queries，Android/iOS 双端已验证（建表 + CRUD） |
| **KV 缓存** | MMKV-Kotlin | 1.3.2 | 携程基于微信 MMKV 封装的门面，仍需引入 MMKV 原生依赖 |
| **安全存储** | 自己实现（expect/actual） | — | AndroidKeyStore / Keychain |
| **网络请求** | Ktor Client + Ktorfit | 3.5.1 / 2.7.5 | Ktor 底层引擎 + Ktorfit 类型安全注解包装（Retrofit 风格），KSP 代码生成 |
| **序列化** | kotlinx.serialization | 1.7.3 | 与 Ktor 3.5.1 兼容，多平台支持 |
| **协程** | kotlinx.coroutines | 1.11.0 | 多平台支持 |
| **图片加载** | Coil 3 | 3.4.0 | 已声明依赖，代码中尚未接入 |
| **播放器** | Android Media3 (ExoPlayer) / iOS AVPlayer | 1.11.1 / 系统框架 | `commonMain` 定义统一控制契约，双端各自实现播放内核（画面载体 `PlayerSurface` / `AVPlayerLayer`），UI 不接触平台播放器类型 |
| **导航** | Navigation Compose (KMP) | 跟随 CMP 版本 | org.jetbrains.androidx.navigation:navigation-compose，类型安全路由 |
| **测试** | Kotest + mockative | 5.9 / 1.5 | 仅声明依赖，当前无测试用例 |
| **错误上报** | Bugly /（海外） Sentry | 最新版 | 仅选型，尚未接入 |

### 网络缓存与token刷新

协程 + Ktor(android okhttp,iOS NSURLSession) + Ktorfit(包装) + MMKV本地缓存

发成请求流程 
```
UseCase → CacheThenNetworkStrategy.execute(policy, cacheKey, ttl, fetcher)
│
├─ policy == NO_CACHE                     ← 登录/支付/下单等
│   └─ AuthRetryHandler.execute {         ← ★ 同样包裹 401 重试
│           fetcher()                     ← 不走缓存，直接网络
│       }
│       ├─ 成功 → emit FromNetwork
│       ├─ AuthException → return（loginRequired 已置位，登录 UI 待落地）
│       └─ 其他失败 → classifyError → emit Error
│
└─ policy == CACHE_THEN_NETWORK           ← 用户资料/帖子列表/banner 等
    │
    ├─ Step 1: 查缓存
    │   └─ cacheManager.getRawJson(key)
    │       ├─ 命中 → emit FromCache（UI 立即展示）
    │       └─ 未命中 → 无操作
    │
    ├─ Step 2: inFlight 单个相同地址请求控制
    │   └─ 已有同 key 请求请求中 → 跳过
    │
    ├─ Step 3: 网络请求
    │   └─ CacheWriteConfig.wrap {
    │           AuthRetryHandler.execute {     ← ★ 401 自动重试包裹（core 内）
    │               fetcher()                  ← Ktorfit 原始调用
    │           }
    │       }
    │       │
    │       │   → HttpAuthInterceptor.onRequest 附加 Bearer Token
    │       │   → Ktorfit → HttpClient
    │       │     ├─ HttpRequestRetry（5xx/超时 指数退避，max 3次）
    │       │     ├─ HttpCachePlugin.onResponse（透明写缓存）
    │       │     └─ 响应
    │       │         ├─ 成功 → emit FromNetwork
    │       │         │         └─ HttpCachePlugin 透明写入 MMKV 缓存
    │       │         │
    │       │         └─ 401 → AuthRetryHandler 捕获
    │       │             ├─ tokenManager.clearAccessToken()
    │       │             ├─ TokenRefreshManager.getValidAccessToken()
    │       │             │   └─ Mutex.withLock {              ← 并发 401 互斥
    │       │             │         doubleCheck → 已有新 token? → return
    │       │             │         TokenRefresher.refresh()    ← :feature:user 实现
    │       │             │         ├─ 成功 → saveTokens
    │       │             │         └─ 失败 → clearAccessToken()
    │       │             │       }
    │       │             ├─ 刷新成功 → 重试 fetcher() ✓         ← ★ 重试原始请求
    │       │             │   └─ HttpCachePlugin 写入新响应缓存
    │       │             └─ 刷新失败 → AuthCoordinator.notifyAuthExpired()
    │       │                 └─ loginRequired = true → 发出鉴权失效信号（登录 UI 待落地）
    │       │
    │       └─ 失败（非 401）
    │           ├─ 有缓存 → emit NetworkErrorWithCache（Toast 提示）
    │           └─ 无缓存 → emit Error（ErrorBanner + 重试按钮）
    │
    └─ Step 4: 清除 inFlight[key]
```

>
> 在透明写缓存中用到了协程的上下文进行传递参数

```
/**
 *   - `companion object Key` 是标准协程上下文 Key 模式（参考 `CoroutineName`），
 *     Key 本身是类型标识，不需要"赋值"。元素通过 `withContext(this)` 注入，
 *     插件通过 `coroutineContext[CacheWriteConfig.Key]` 读取。
 *   - `withContext` 每次创建独立的作用域，多个并发的 `wrap()` 互不干扰。
 *   - `AbstractCoroutineContextElement(CacheWriteConfig)` 中的 `CacheWriteConfig`
 *     是 companion object 引用（即 `CacheWriteConfig.Key`），这是 Kotlin 标准写法。
 */
class CacheWriteConfig(
    val cacheKey: String,
    val ttlSeconds: Long
) : AbstractCoroutineContextElement(CacheWriteConfig) {
    companion object Key : CoroutineContext.Key<CacheWriteConfig>

    suspend fun <T> wrap(block: suspend () -> T): T =
        withContext(this) { block() }
}


// 在需要用的地方进行获取，这样就能获取到CacheWriteConfig对象
  val config = currentCoroutineContext()[CacheWriteConfig.Key]
  
```


## 进度

> iOS 编译已修复并接通 CocoaPods 集成（iOS 入口迁移至 `:app`、framework 统一为 `Shared`、Podfile/podspec 接入，见提交 `587b06e`）。
> iOS 模拟器与真机均已验证；MMKV 持久化、导航（类型安全 + 鉴权重定向）、SQLDelight（建表 + CRUD，Android/iOS 模拟器）均已验证（详见 [docs/PLAN.md](docs/PLAN.md)）。
> 11-26 复核：Lint 全量检查 + 架构分层审查完成，拆出 `:core-ui`，lint error 归零；播放器模块与双端播放内核已接入。

| 模块 | 验证项 | 验证方式 | 预期结果 |状态|
|:---|:---|:---|:---|:---|
| **iOS** | 编译（CocoaPods 集成） | `cd iosApp && pod install` + Xcode 打开 `iosApp.xcworkspace` 构建 | 编译通过，产出 Shared.framework |✅|
| | 模拟器 / 真机运行 | Xcode Run `iosApp` scheme | App 正常启动 |✅ 模拟器（10-23）/ 真机均已验证 |
| **日志** | Kermit 输出 | Android 模拟器运行，查看 Logcat | 看到 Kermit 输出的日志 |✅|
| | kmp-xlog 持久化 | 检查日志文件目录 | 日志文件生成成功 |✅|
| **数据库** | SQLDelight 表创建 | 运行初始化代码 | 数据库文件生成，表结构正确 |✅（11-06 Android 模拟器 + iOS 模拟器验证：`rt.db` 生成、`note` 表结构正确、`user_version=1`） |
| | 数据 CRUD | 调用 Repository API | 增删改查正常 |✅（11-06 两端自检通过：insert→select→update→delete，删除后 count=0） |
| **KV 缓存** | MMKV 读写 | 调用 CacheManager API | 数据正确读写 |✅|
| | 持久化验证 | 重启应用后读取 | 数据依然存在 |✅（10-29 复验通过） |
| **安全存储** | 自封装安全存储 | 调用 SecureStorage API | 敏感数据加密存储 |✅|
| **网络** | Ktor 请求 | 调用 HttpClient | 请求成功，响应正确 |✅|
| | API 统一封装 | 模拟网络异常 | 正确返回 Error 状态 |✅|
| **导航** | Navigation Compose KMP 类型安全 | 编译检查路由 | 编译期类型检查通过 |✅（10-29 验证通过） |
| | 拦截器鉴权 | 未登录点击需登录页面 | 自动重定向到登录页 |⚠️ 鉴权失效信号已发出，登录 UI 尚未落地 |

### 进度总览（截至 2026-12）

**已完成**

- 技术栈验证：Ktorfit + MMKV（含持久化）+ Koin + SQLDelight（建表 + CRUD，Android/iOS 双端）+ 日志。
- 双端运行：Android `assembleDebug` / `assembleRelease` 通过；iOS CocoaPods 集成、模拟器与真机运行通过。
- 架构整治（11-26）：7 模块 lint 全覆盖，拆出 `:core-ui`，media3 lint error 9 → 0，清理闲置依赖。
- 功能模块：`:feature:home`（首页 + 播放器入口）、`:feature:user`（Token 刷新 / 本地用户）、`:feature:player`（Android Media3 / iOS AVPlayer 双端内核）已接入路由。

**当前状态**：无进行中的开发任务；HEAD 为 `51c5c89`（清理空 SQLDelight 文件）。

**待办（结构性改造）**

- P1：`domain → core` 反演为端口接口，避免领域层直接依赖基础设施（方案见 [优化报告](docs/optimize/lint-architecture-audit_2026-11-26.md)）。
- P1：`:feature:home` 内的领域抽象（`HomeRepository` / `GetFeedUseCase` 等）收敛到 `:domain`。
- P2：各模块 JVM target 统一为 21。

**尚未落地**

- 鉴权失效后的登录 UI：`AuthCoordinator.loginRequired` 已发出信号，但 `App()` 尚未订阅、无登录页。
- 首页 ViewModel / UseCase 调用目前在 `HomeScreen` 中注释，仅展示控件；`:feature:user` 无 UI 层。
- 测试代码为空（Kotest / mockative 仅在版本目录声明）；播放器播放列表、后台播放、画中画、离线缓存等能力未实现。

## 构建与运行

Android：

```bash
./gradlew :androidApp:assembleDebug      # 构建 Debug 包
./gradlew :androidApp:installDebug       # 安装到设备
./gradlew :domain:allTests               # 各模块单测（当前无测试用例）
```

iOS：

```bash
cd iosApp && pod install
# 用 Xcode 打开 iosApp.xcworkspace（不是 .xcodeproj），Run "iosApp" scheme
# Podspec 的 script_phases 会自动执行 ./gradlew :app:syncFramework 生成 Shared.framework
```

更多细节见 [BUILD_CONFIG.md](docs/BUILD_CONFIG.md) 与 [GETTING_STARTED.md](docs/GETTING_STARTED.md)。
