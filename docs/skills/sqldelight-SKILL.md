# SQLDelight 技能文档

> **所属域**: 知识域 | **加载策略**: 按需加载
> **内容组织**: 依赖 → 声明 → 实现 → 调用
> **版本**: 1.1.0 | **创建日期**: 2026-11-06

## 一、概述

SQLDelight 是 KMP 场景下的 SQLite 访问层：`.sq` 文件里写原生 SQL，编译期由 Gradle 插件生成**强类型**的数据库类与查询函数，Android / iOS 共用同一套 SQL 与调用代码。

本项目落地范围：

| 项 | 事实 |
|---|---|
| 使用模块 | 仅 `:core`（`core/src/commonMain/sqldelight/`） |
| 数据库名 | `CoreDatabase`，文件 `rt.db` |
| 示例表 | `note`（id / title / content） |
| 驱动 | Android `AndroidSqliteDriver`、iOS `NativeSqliteDriver` |
| 装配 | Koin：`CoreDatabase`、`NoteQueries` 为单例 |

三个关键结论（也是本项目踩过坑的点）：

1. **建表由驱动触发**：`CoreDatabase.Schema` 必须传给驱动构造函数，驱动首次打开库时才执行 `CREATE TABLE`。只 `CoreDatabase(driver)` 不会建表。
2. **驱动类名是 `NativeSqliteDriver`**（iOS）、`AndroidSqliteDriver`（Android），无其他拼写变体。
3. **iOS 库文件默认在 `Library/Application Support/databases/`**，不是 `Documents`。

与 Room 的差异：Room 依赖 KSP/注解处理且不支持 KMP；SQLDelight 用 SQL 生成 Kotlin 代码，跨平台共用。本项目**不使用 Room**，历史 Room 文档见 [room-database-SKILL.md](room-database-SKILL.md)（仅作迁移参考）。

---

## 二、依赖

### 2.1 版本与坐标

版本统一由 Version Catalog 管理：

| 组件 | 坐标 | 声明位置 |
|---|---|---|
| 插件 | `app.cash.sqldelight`（`2.1.0`） | `gradle/libs.versions.toml:26`、`:119` |
| runtime | `app.cash.sqldelight:runtime` | `libs.versions.toml:66` |
| Android 驱动 | `app.cash.sqldelight:android-driver` | `libs.versions.toml:67` |
| iOS 驱动 | `app.cash.sqldelight:native-driver` | `libs.versions.toml:68` |
| JVM 驱动（可选） | `app.cash.sqldelight:sqlite-driver` | `libs.versions.toml:69`（已声明，当前未使用） |

### 2.2 模块装配

`core/build.gradle.kts`：

| 位置 | 内容 |
|---|---|
| `:9` | `alias(libs.plugins.sqldelight)` |
| `:86` | `commonMain` → `implementation(libs.sqldelight.runtime)` |
| `:111` | `androidMain` → `implementation(libs.sqldelight.android.driver)` |
| `:133` | `iosMain` → `implementation(libs.sqldelight.native.driver)` |
| `:143-149` | `sqldelight { databases { create("CoreDatabase") { packageName = ... } } }` |

约定：

- 驱动依赖**只放在平台源集**，`commonMain` 只依赖 runtime，避免把平台驱动带进公共 API。
- `feature:*` 模块**不添加** sqldelight 依赖，统一通过 Koin 拿到 Queries，数据库实现细节留在 `:core`。
- SQLDelight 与 KSP 相互独立：KSP 只服务 Ktorfit，不需要为 SQLDelight 配置 KSP。

### 2.3 版本约束

| 约束 | 要求 |
|---|---|
| Kotlin | 2.4.0（SQLDelight 2.1.0 兼容 2.x） |
| AGP / Compose | AGP 9.2.1 / CMP 1.11.1，KMP android library 插件下已验证可用 |
| minSdk | 24（`AndroidSqliteDriver` 最低支持 21） |
| iOS | 需链接 `libsqlite3`：静态 framework 场景由 podspec 的 `spec.libraries` 携带（见 4.3.1），无需改 Podfile |

---

## 三、声明

### 3.1 `.sq` 文件位置与命名

```
core/src/commonMain/sqldelight/<packageName 的路径>/<表名首字母大写>.sq
```

对应本项目：

| 项 | 值 |
|---|---|
| 文件 | `core/src/commonMain/sqldelight/com/example/template/core/database/Note.sq` |
| 生成包 | `com.example.template.core.database` |
| 生成类 | `CoreDatabase`、`NoteQueries`、`Note` |

规则：

1. 目录层级必须与 `sqldelight { packageName }` 完全一致，否则生成包错位。
2. 文件名决定 Queries 类名：`Note.sq` → `NoteQueries`（只要文件内单表）。
3. 一个数据库一个 `create("CoreDatabase")`，其下可放多个 `.sq`（多表拆多个文件）。

### 3.2 SQL 语句声明

`Note.sq:1-32` 是完整示例：

```sql
CREATE TABLE note (
    id INTEGER NOT NULL PRIMARY KEY AUTOINCREMENT,
    title TEXT NOT NULL,
    content TEXT
);

selectAll:
SELECT * FROM note
ORDER BY id DESC;
```

要点：

- `CREATE TABLE` 之外，每条语句以 `名称:` 打头，SQLDelight 按名称生成同名函数。
- `?` 为参数占位符，按出现顺序映射为函数参数；需要具名参数可写 `:name`。
- 列类型映射：`INTEGER → Long`、`REAL → Double`、`TEXT → String`、`BLOB → ByteArray`；`NOT NULL` 与非空类型对应，可空列生成 `T?`。
- 未写 `SELECT` 列时可用 `SELECT *`，生成函数会为单表额外生成返回数据类 `Note` 的重载。

### 3.3 生成契约（真实签名）

`CoreDatabase`（生成文件 `core/build/generated/sqldelight/code/CoreDatabase/commonMain/com/example/template/core/database/CoreDatabase.kt`）：

```kotlin
public interface CoreDatabase : Transacter {
    public val noteQueries: NoteQueries

    public companion object {
        public val Schema: SqlSchema<QueryResult.Value<Unit>>
        public operator fun invoke(driver: SqlDriver): CoreDatabase
    }
}
```

`NoteQueries` 可用方法（`NoteQueries.kt`）：

| 方法 | 签名 | 返回 |
|---|---|---|
| `selectAll()` | 无参 | `Query<Note>` |
| `selectById(id)` | `id: Long` | `Query<Note>` |
| `insertNote(title, content)` | `title: String, content: String?` | `QueryResult<Long>`（插入行 id） |
| `updateNote(title, content, id)` | `title: String, content: String?, id: Long` | `QueryResult<Long>`（影响行数） |
| `deleteNote(id)` | `id: Long` | `QueryResult<Long>`（影响行数） |
| `countNotes()` | 无参 | `Query<Long>` |
| `lastInsertedId()` | 无参 | `ExecutableQuery<Long>` |

数据类 `Note`：`id: Long`、`title: String`、`content: String?`（`Note.kt:6-10`）。

### 3.4 驱动工厂契约

`core/.../database/DatabaseDriverFactory.kt:14-17`：

```kotlin
expect class DatabaseDriverFactory {
    fun createDriver(): SqlDriver
}
```

| 平台 | actual 构造 | 实现位置 |
|---|---|---|
| Android | `DatabaseDriverFactory(context: Context)` | `DatabaseDriverFactory.android.kt:12-16` |
| iOS | `DatabaseDriverFactory()` | `DatabaseDriverFactory.ios.kt:12-16` |

数据库文件名由 `DatabaseConfig.NAME = "rt.db"` 统一声明（`DatabaseConfig.kt:11`），两端共用，禁止各处硬编码。

### 3.5 存储位置

| 平台 | 路径 | 决定方 |
|---|---|---|
| Android | `/data/data/com.example.template.android/databases/rt.db` | `AndroidSqliteDriver` 内部 `context.getDatabasePath(name)` |
| iOS | `<沙箱>/Library/Application Support/databases/rt.db` | SQLiter 默认目录（不存在时自动创建） |

---

## 四、实现

### 4.1 Gradle 配置

```kotlin
// core/build.gradle.kts
plugins {
    alias(libs.plugins.sqldelight)   // :9
}

kotlin {
    sourceSets {
        commonMain.dependencies {
            implementation(libs.sqldelight.runtime)          // :86
        }
        androidMain.dependencies {
            implementation(libs.sqldelight.android.driver)   // :111
        }
        iosMain.dependencies {
            implementation(libs.sqldelight.native.driver)    // :133
        }
    }
}

sqldelight {                          // :143-149
    databases {
        create("CoreDatabase") {
            packageName = "com.example.template.core.database"
        }
    }
}
```

### 4.2 代码生成流程

`.sq` 在配置期被扫描，编译前生成 Kotlin 源码；生成目录不进版本库。

```mermaid
flowchart TD
    A["Note.sq<br/>commonMain/sqldelight/"] --> B["SQLDelight Gradle 插件<br/>core/build.gradle.kts:143"]
    B --> C["generateCommonMainCoreDatabaseInterface"]
    C --> D["build/generated/sqldelight/code/CoreDatabase/"]
    D --> E["CoreDatabase / NoteQueries / Note"]
    E --> F["参与 commonMain 编译"]
    F --> G["各平台 klib / aar"]
    style E fill:#e8f5e9
```

### 4.3 驱动实现要点

Android（`DatabaseDriverFactory.android.kt:12-16`）：

```kotlin
actual class DatabaseDriverFactory constructor(private val context: Context) {
    actual fun createDriver(): SqlDriver =
        AndroidSqliteDriver(CoreDatabase.Schema, context, DatabaseConfig.NAME)
}
```

iOS（`DatabaseDriverFactory.ios.kt:12-16`）：

```kotlin
actual class DatabaseDriverFactory {
    actual fun createDriver(): SqlDriver =
        NativeSqliteDriver(CoreDatabase.Schema, DatabaseConfig.NAME)
}
```

传入 `Schema` 的作用（三者缺一不可）：

| 作用 | 说明 |
|---|---|
| 建表 | 驱动首次打开库时执行 `Schema.create()`，即 `.sq` 中的全部 `CREATE TABLE` |
| 版本号 | `Schema.version` 写入 `user_version`，用于判断是否需要迁移 |
| 迁移 | 版本落后时执行对应 `.sqm` 脚本 |

> ⚠️ 风险点：**漏传 `Schema` 不会编译报错**（会命中其它重载），运行期表现为 `no such table` 空库。这是本项目实际踩过的坑。

#### 4.3.1 iOS 链接配置（静态 framework 必做）

`NativeSqliteDriver` 依赖 SQLiter 的 cinterop，需要链接系统 `libsqlite3`。本项目 framework 为**静态**（`isStatic = true`），符号由宿主 App 链接，链接参数必须经 podspec 传出，否则构建期报 `Undefined symbols: _sqlite3_*`。

`app/build.gradle.kts:63-76`：

```kotlin
cocoapods {
    // 生成 spec.libraries = 'c++', 'sqlite3'，由宿主 App 链接 sqlite3
    extraSpecAttributes["libraries"] = "'c++', 'sqlite3'"
    framework {
        baseName = "Shared"
        isStatic = true
        linkerOpts("-lsqlite3")
    }
}
```

改完执行 `./gradlew :app:podInstall` 重新生成 podspec 与 Pods 工程，再 `xcodebuild`。**不要直接改 `app/app.podspec`**——它由 Gradle 插件生成，下次同步会被覆盖。

### 4.4 Koin 装配

注册点：

| 注册内容 | 位置 | 说明 |
|---|---|---|
| `CoreDatabase` | `CoreModule.kt:47-49` | `single { CoreDatabase(get<DatabaseDriverFactory>().createDriver()) }` |
| `NoteQueries` | `CoreModule.kt:49` | `single { get<CoreDatabase>().noteQueries }` |
| 驱动（Android） | `PlatformModule.android.kt:21` | `single { DatabaseDriverFactory(androidContext()) }` |
| 驱动（iOS） | `PlatformModule.ios.kt:9` | `single { DatabaseDriverFactory() }` |

装配顺序：`AndroidAppInit.kt:43-46` / `IosAppInit.kt:47-49` 调 `startKoin { modules(rootModule) }`，`rootModule` 在 `RootModule.android.kt:8`（iOS 为 `RootModule.ios.kt:8`）聚合 `coreModule + coreModuleAndroid/IOS`。

初始化时序：

```mermaid
sequenceDiagram
    participant I as 启动入口
    participant K as Koin 容器
    participant C as coreModule
    participant D as 驱动工厂
    participant B as CoreDatabase
    I->>K: startKoin { modules(rootModule) }
    Note over K: 仅注册定义，Koin 默认懒加载
    K->>C: 首次 get 时解析 CoreDatabase
    C->>D: createDriver()
    D->>D: 驱动持 Schema 打开 rt.db
    Note over D: 首次打开执行 Schema.create 建表
    D-->>C: 返回 SqlDriver
    C->>B: CoreDatabase(driver)
    B-->>K: 单例（含 noteQueries）
```

> 懒加载提示：Koin 的 `single` 默认懒加载，`rt.db` 与 `note` 表在**首次注入** `CoreDatabase`（或 `NoteQueries`）时才创建，`startKoin` 自身不建库。若需要启动即建库，在初始化末尾显式 `getKoin().get<CoreDatabase>()` 触发一次即可。

**新增一张表的完整步骤**：

1. 在 `core/src/commonMain/sqldelight/.../` 新增 `User.sq`（含 `CREATE TABLE` 与命名语句）。
2. 重新生成/编译，得到 `UserQueries`。
3. 在 `CoreModule.kt` 追加 `single { get<CoreDatabase>().userQueries }`（`CoreDatabase` 接口会自动多出该属性）。
4. 若已有线上库，补 `<旧版本号>.sqm` 迁移脚本（见 4.5）。

### 4.5 Schema 版本与迁移

- 无迁移脚本时 `Schema.version = 1`（`CoreDatabaseImpl.kt` 生成的 `override val version get() = 1`）。
- 修改 `.sq` 表结构后，**老库不会自动重建**：必须新增 `<旧版本号>.sqm`（如 `1.sqm` 表示 1→2），与 `.sq` 同目录，内容为增量 SQL（`ALTER TABLE ...`）。
- 新增 `.sqm` 后生成代码的 `version` 自动递增，驱动打开旧库时执行 `migrate`。

```mermaid
flowchart TD
    A["修改 .sq 表结构"] --> B{"是否存在线上库?"}
    B -->|否| C["卸载重装<br/>按新 Schema 建表"]
    B -->|是| D["新增 旧版本号.sqm<br/>同目录迁移脚本"]
    D --> E["生成代码 version 递增"]
    E --> F["驱动打开旧库执行 migrate"]
    C --> G["完成"]
    F --> G
    style D fill:#fff8e1
    style G fill:#e8f5e9
```

可选校验（CI 用）：在 `sqldelight` 块开启 `verifyMigrations.set(true)` 与 `schemaOutputDirectory`，可在编译期发现迁移脚本与 `.sq` 不一致。

### 4.6 线程与事务

- 生成的 Queries 是**同步阻塞** API，UI/ViewModel 侧统一 `withContext(Dispatchers.IO)` 包裹。
- 多语句原子写用事务：`CoreDatabase` 实现 `Transacter`，`database.transaction { queries.insertNote(...); queries.deleteNote(...) }`。
- 只读查询用 `Query.executeAsList()` / `executeAsOneOrNull()`；写操作返回 `QueryResult<Long>`，业务一般忽略返回值。
- `Query` 支持 `addListener` 做变更通知；需要 Flow 时须额外引入 `app.cash.sqldelight:coroutines-extensions`（当前 **未引入**，不要直接写 `asFlow()`）。

---

## 五、调用

### 5.1 调用方

| 调用方 | 方式 | 现状 |
|---|---|---|
| `:core` 内部 | Koin 注册 `CoreDatabase` / `NoteQueries` | 已接通 |
| `:feature:*` 业务 | 构造注入 `NoteQueries`（或自定义 Repository） | 待业务接入 |
| 测试 | `android-driver` / `native-driver` 或 JVM `sqlite-driver` | 未接入 |

约束：调用方只依赖生成类型（`NoteQueries`、`Note`）与 `:core` 的驱动工厂，不直接 new `SqlDriver`、不直接持有 `CoreDatabase` 之外的平台 API。

### 5.2 端到端调用链

```mermaid
flowchart TD
    A["ViewModel / Repository"] --> B["NoteQueries 单例<br/>CoreModule.kt:49"]
    B --> C{"读 / 写"}
    C -->|读| D["selectAll() / selectById()<br/>NoteQueries.kt:31 / :51"]
    C -->|写| E["insertNote() / updateNote()<br/>NoteQueries.kt:72 / :89"]
    D --> F["executeAsList() / executeAsOneOrNull()"]
    E --> G["SqlDriver.execute()"]
    F --> H["SQLite 文件 rt.db"]
    G --> H
    G --> I["notifyQueries 通知监听方<br/>NoteQueries.kt:106"]
    style I fill:#e8f5e9
```

### 5.3 典型用法示例

Repository 封装（推荐形态）：

```kotlin
class NoteRepository(private val database: CoreDatabase) {

    private val queries = database.noteQueries

    suspend fun notes(): List<Note> =
        withContext(Dispatchers.IO) { queries.selectAll().executeAsList() }

    suspend fun note(id: Long): Note? =
        withContext(Dispatchers.IO) { queries.selectById(id).executeAsOneOrNull() }

    // 写操作返回 QueryResult<Long>（受影响行数 / 插入 id），业务一般不处理返回值
    suspend fun add(title: String, content: String?) = withContext(Dispatchers.IO) {
        queries.insertNote(title, content)
    }

    suspend fun remove(id: Long) = withContext(Dispatchers.IO) {
        queries.deleteNote(id)
    }

    // 多语句原子写：Transacter.transaction，事务内共用同一连接
    suspend fun addAll(items: List<Note>) = withContext(Dispatchers.IO) {
        database.transaction {
            items.forEach { queries.insertNote(it.title, it.content) }
        }
    }
}
```

Koin 注册与注入（`CoreDatabase` 已在 `coreModule` 注册，此处只注册业务层）：

```kotlin
val noteModule = module {
    single { NoteRepository(get()) }
}

// 消费侧
class NoteViewModel(private val repository: NoteRepository) : ViewModel()
```

### 5.4 验证命令

```bash
# 只跑代码生成（验证 .sq 语法 / 生成类是否更新）
./gradlew :core:generateCommonMainCoreDatabaseInterface

# 三端编译
./gradlew :core:compileAndroidMain
./gradlew :core:compileKotlinIosSimulatorArm64
./gradlew :core:compileKotlinIosArm64
```

运行期验证库文件与表：

```bash
# Android：确认 rt.db 已生成
adb shell run-as com.example.template.android ls -l databases

# Android：确认表结构（需设备已安装 debug 包）
adb shell run-as com.example.template.android sqlite3 databases/rt.db ".schema note"

# iOS 模拟器：确认库文件
find ~/Library/Developer/CoreSimulator/Devices -name "rt.db" 2>/dev/null
```

> 实测（2026-11-06）：Android 模拟器与 iOS 模拟器均已完成建表 + CRUD，结果见 5.5。部分设备无 `sqlite3` 命令，可导出库文件到本地校验：
> `adb exec-out run-as com.example.template.android cat databases/rt.db > /tmp/rt.db`，再 `sqlite3 /tmp/rt.db ".schema"`。

### 5.5 实测记录（2026-11-06）

| 平台 | 环境 | 库文件 | 表结构 | user_version | CRUD |
|---|---|---|---|---|---|
| Android | Medium_Phone（API 37） | `/data/data/com.example.template.android/databases/rt.db`（20480 B） | `note(id, title, content)` 正确 | 1 | insert(id=1) → select(count=1) → update(title=smoke2) → delete(count=0) ✅ |
| iOS | iPhone 17（iOS 27.0） | `<沙箱>/Library/Application Support/databases/rt.db`（WAL：`-wal`/`-shm`） | `note(id, title, content)` 正确 | 1 | 同上 ✅ |

验证方式：临时自检函数 `runDatabaseSmokeCheck()` 在 `setupAndroidApp` / `setupIosApp` 末尾调用一次，采集日志后移除；库文件导出后用本地 `sqlite3` 校验 `.schema` 与 `PRAGMA user_version`。

---

## 六、常见问题

### Q1 `Argument type mismatch: actual type is 'Context', but 'SupportSQLiteOpenHelper?' was expected`

**根因**：`AndroidSqliteDriver(context, name)` 少传 `Schema`，命中了内部重载。

**修复**：`AndroidSqliteDriver(CoreDatabase.Schema, context, DatabaseConfig.NAME)`。

### Q2 `Unresolved reference: NativesqliteDriver / NSqiiteDriver`

**根因**：类名拼写错误（SQLDelight 只有一个 native 驱动类）。

**修复**：`app.cash.sqldelight.driver.native.NativeSqliteDriver`，推荐直接用 `NativeSqliteDriver(CoreDatabase.Schema, name)` 构造，无需手写 `DatabaseConfiguration`。

### Q3 运行期 `no such table: note`

**根因**：驱动未持有 `Schema`（只 `CoreDatabase(driver)` 不建表）；或旧库版本导致未走 `create`。

**修复**：确认驱动构造传 `CoreDatabase.Schema`；已安装旧包时卸载重装，或补 `.sqm` 迁移。

### Q4 改完 `.sq`，IDE 仍报未找到新方法

**根因**：生成代码未刷新（Gradle sync / 生成任务未执行）。

**修复**：先执行 `generateCommonMainCoreDatabaseInterface`，再 Reimport Gradle。

### Q5 iOS 找不到 `rt.db`

**根因**：默认目录不是 `Documents`。

**修复**：到 `Library/Application Support/databases/` 查找；若需固定目录，用 `NativeSqliteDriver` 的 `onConfiguration` 设置 `extendedConfig.basePath`。

### Q6 能否在 `feature:*` 直接加 sqldelight 依赖？

不建议：会让每个 feature 重复引入驱动与生成配置，且平台驱动泄漏到业务层。统一由 `:core` 暴露 Queries。

### Q7 想用 Flow 观察数据变化

需要 `app.cash.sqldelight:coroutines-extensions`，配合 `Query.asFlow().mapToList(Dispatchers.IO)`。该依赖当前未引入，先加依赖再用。

### Q8 iOS 构建报 `Undefined symbols: _sqlite3_bind_*`

**根因**：`Shared.framework` 为静态库，SQLiter cinterop 的 `libsqlite3` 依赖不会自动进入宿主 App 的链接参数。

**修复**：`app/build.gradle.kts` 的 `cocoapods` 块加 `extraSpecAttributes["libraries"] = "'c++', 'sqlite3'"`，并给 `framework` 加 `linkerOpts("-lsqlite3")`，随后执行 `./gradlew :app:podInstall`。直接改 `app.podspec` 无效（会被覆盖）。

---

## 七、最佳实践

1. **SQL 集中在 `:core`**：`.sq` 与驱动只出现在 core，业务侧仅消费生成的 Queries。
2. **驱动必须传 Schema**：把它当作硬性规范写进 Code Review 检查项。
3. **所有查询走 `Dispatchers.IO`**：SQLDelight 同步 API 不能直接在 UI 线程调用。
4. **写多行用事务**：保证原子性，同时减少多次刷盘。
5. **表结构变更先写迁移**：`.sqm` 与 `.sq` 同目录、同版本号规则；开发期可卸载重装快速验证。
6. **新增表同步注册 Queries**：`.sq` 加表后，`CoreModule` 补一行单例，避免业务层直接持有 `CoreDatabase`。
7. **CI 开启 `verifyMigrations`**：防止迁移脚本与当前 Schema 漂移。

---

## 八、附录

### 8.1 版本历史

| 日期 | 版本 | 变更内容 |
|---|---|---|
| 2026-11-06 | 1.1.0 | 补充 iOS 静态 framework 的 `libsqlite3` 链接配置（4.3.1）与 Q8；新增双端运行期实测记录（5.5），移除"待验证"表述 |
| 2026-11-06 | 1.0.0 | 首版：补齐 Koin 装配后，按「依赖 → 声明 → 实现 → 调用」整理完整使用方式；收录 Android 漏传 Schema、iOS 驱动类名拼写、iOS 存储目录三处实际踩坑 |

### 8.2 相关文档

| 文档 | 说明 |
|---|---|
| [core/DOMAIN.md](../../core/DOMAIN.md) | core 模块职责与包结构（含 `core.database`） |
| [room-database-SKILL.md](room-database-SKILL.md) | Room 技能文档（本项目未使用，仅迁移参考） |
| [reference-resource-documents.md](../reference-resource-documents.md) | SQLDelight 官方文档与参考链接 |
| [BUILD_CONFIG.md](../BUILD_CONFIG.md) | 模块依赖与构建配置 |
| [PLAN.md](../PLAN.md) | SQLDelight 运行期验证待办 |

### 8.3 参考资料

- SQLDelight 官方文档：<https://sqldelight.github.io/sqldelight/>
- 多平台配置（Gradle）：<https://sqldelight.github.io/sqldelight/latest/multiplatform_sqlite/>
- 迁移脚本：<https://sqldelight.github.io/sqldelight/latest/migrations/>
- 协程扩展：<https://sqldelight.github.io/sqldelight/latest/coroutines/>
