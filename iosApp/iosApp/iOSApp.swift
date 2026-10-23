import SwiftUI
import Shared

@main
struct iOSApp: App {
    init() {
        // KMP 应用级初始化：日志（kermit + XLog）→ MMKV → Koin
        // 对应 Android 的 androidApp/App.kt#onCreate
        IosAppInitKt.setupIosApp()
    }

    var body: some Scene {
        WindowGroup {
            ContentView()
        }
    }
}
