package com.example.template.core.database

import app.cash.sqldelight.db.SqlDriver

/**
 * SQLDelight 驱动工厂：common expect，各平台 actual（与 SecureStorage 同模式）。
 *
 * - Android：`AndroidSqliteDriver`，走系统 SQLite；
 * - iOS：`NativeSqliteDriver`，链 libsqlite3。
 *
 * 建库发生在驱动首次打开数据库时：驱动持有 [CoreDatabase.Schema]，由它执行
 * `.sq` 里的 CREATE TABLE 与版本迁移，调用方无需手写「建表」代码。
 */
expect class DatabaseDriverFactory {

    fun createDriver(): SqlDriver
}
