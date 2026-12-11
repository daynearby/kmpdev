package com.example.template.core.database

/**
 * 数据库配置。
 *
 * 文件位置由各平台驱动决定：
 * - Android：内部存储 `/databases/rt.db`
 * - iOS：沙箱 `Library/Application Support/databases/rt.db`
 */
object DatabaseConfig {
    const val NAME = "rt.db"
}
