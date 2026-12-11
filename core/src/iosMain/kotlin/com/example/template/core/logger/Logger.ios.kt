package com.example.template.core.logger

import co.touchlab.kermit.LogWriter
import co.touchlab.kermit.LoggerConfig
import co.touchlab.kermit.Severity
import co.touchlab.kermit.loggerConfigInit
import com.piasy.kmp.xlog.Logging
import com.piasy.kmp.xlog.initializeMarsXLog
import kotlin.experimental.ExperimentalNativeApi
import platform.Foundation.NSLog
import platform.Foundation.NSString

actual fun createPlatformLoggerConfig(): LoggerConfig = loggerConfigInit(
    Utf8NSLogWriter(),   // ★ 输出到 iOS NSLog / Console.app（修复中文乱码）
    XLogWriter(),        // ★ 同时写入 xlog 文件
    minSeverity = Severity.Verbose   // ★ 放行所有级别，实际过滤由 Logger wrapper 控制
)

/**
 * kermit 内置的 `NSLogWriter` 使用 `NSLog("%s", message)` 输出，
 * 非 ASCII 字符（中文）会被当作 C 字符串解释而乱码；
 * 这里改为 `%@` + NSString 传参，保证 UTF-8 正确输出。
 */
@Suppress("CAST_NEVER_SUCCEEDS", "UNCHECKED_CAST")
private class Utf8NSLogWriter : LogWriter() {
    override fun log(severity: Severity, message: String, tag: String, throwable: Throwable?) {
        val line = buildString {
            append(severity.name)
            append('/')
            append(tag)
            append(": ")
            append(message)
        }
        NSLog("%@", line as NSString)
        throwable?.let { NSLog("%@", it.stackTraceToString() as NSString) }
    }
}

actual fun initLogStorage(context: Any?, logDir: String, isDebug: Boolean) {
    // ★ iOS 版 initializeMarsXLog 不需要 context / logDir（库内部自己选路径）
    initializeMarsXLog(
        level = if (isDebug) Logging.LEVEL_DEBUG else Logging.LEVEL_INFO,  // ★ Mars 规则
        namePrefix = "template"
    )
}

@OptIn(ExperimentalNativeApi::class)
actual fun isDebugBuild(): Boolean = Platform.isDebugBinary
