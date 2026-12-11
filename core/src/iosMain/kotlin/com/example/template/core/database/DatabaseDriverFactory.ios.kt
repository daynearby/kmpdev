package com.example.template.core.database

import app.cash.sqldelight.db.SqlDriver
import app.cash.sqldelight.driver.native.NativeSqliteDriver

/**
 * iOS actual：链 libsqlite3，库文件位于沙箱
 * `Library/Application Support/databases/rt.db`（SQLiter 默认目录，首次使用自动创建）。
 *
 * 传入 [CoreDatabase.Schema] 后，驱动建库时会自动执行 `.sq` 中的 CREATE TABLE 与迁移。
 */
actual class DatabaseDriverFactory {

    actual fun createDriver(): SqlDriver =
        NativeSqliteDriver(CoreDatabase.Schema, DatabaseConfig.NAME)
}
