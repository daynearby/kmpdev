package com.example.template.core.database

import android.content.Context
import app.cash.sqldelight.db.SqlDriver
import app.cash.sqldelight.driver.android.AndroidSqliteDriver

/**
 * Android actual：系统 SQLite，库文件位于内部存储 `/databases/rt.db`。
 *
 * 传入 [CoreDatabase.Schema] 后，驱动建库时会自动执行 `.sq` 中的 CREATE TABLE 与迁移。
 */
actual class DatabaseDriverFactory constructor(private val context: Context) {

    actual fun createDriver(): SqlDriver =
        AndroidSqliteDriver(CoreDatabase.Schema, context, DatabaseConfig.NAME)
}
