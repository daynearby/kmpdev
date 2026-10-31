# 任务计划（RT）

> **所属域**: 核心域 | **加载策略**: 必加载
> **版本**: 2.1.0 | **创建日期**: 2026-08-06 | **最后更新**: 2026-10-29
> **说明**: 记录 RT 项目各阶段任务进度，会话开始先读取，任务完成后更新。

---

## 1. 进行中任务

| 任务 | 负责人 | 状态 | 目标完成日 | 备注 |
|------|--------|------|-----------|------|
| 项目规范文档体系初始化（6 份文档） | Agent | 已完成 | 2026-08-06 | 生成 AGENT_RULES / PROJECT_STRUCTURE / GIT_CONVENTION / MEMORY / PLAN / DOCUMENT_GENERATION_RULES |
| 模块脚手架搭建 | — | 已完成 | 2026-08-06 | androidApp / app / core / shared / feature:home / feature:user（业务代码 10-09 `8367b88` 补齐） |
| 技术栈落地验证 | Agent | 进行中 | — | Ktorfit / MMKV（含持久化）/ Koin 全部验证通过（README 表 ✅，10-29）；SQLDelight CRUD 待验证 |
| 导航与 iOS 运行验证 | — | 进行中 | — | 导航类型安全 / 鉴权重定向验证通过（10-29）；iOS 模拟器 ✅，真机待新 Mac |
| 文档状态同步 | Agent | 已完成 | 2026-10-29 | PLAN.md 与 README 验证表状态同步完成（纯文档，无代码变更） |

---

## 2. 待办

- [x] 初始化 6 份规范文档并验收（字节、结构、域标签）
- [x] 建立模块目录与 Gradle 模块注册（`settings.gradle.kts`、`libs.versions.toml`）
- [x] 构建冒烟：`./gradlew :androidApp:assembleDebug` 通过（10-17 assembleDebug / assembleRelease 均通过）
- [x] 首页 feature:home 骨架 + 导航路由（Navigation KMP）（10-23 `ff21794`）
- [x] 用户 feature:user 骨架（10-09 `8367b88`）
- [x] Ktorfit + SQLDelight + MMKV 接入 core（10-09 `8367b88`）
- [x] 依赖注入（Koin）根装配到 app（10-09 `8367b88`）
- [x] 日志（kermit/kmp-xlog）接入（10-09 `8367b88`）
- [x] 各模块 DOMAIN.md 与技能文档按需补齐（6 份 DOMAIN.md + docs/skills 已就位，见 README 索引）
- [x] 同步 README 验证表状态（10-29：iOS 模拟器 ✅、MMKV 持久化 ✅、导航两项 ✅；SQLDelight 与 iOS 真机仍为待办）
- [x] MMKV 持久化验证（10-29 复验通过，README 表已标 ✅）
- [x] 导航 KMP 类型安全路由验证（编译检查 + 未登录重定向，10-29 验证通过）
- [ ] SQLDelight 数据库验证（表创建 + CRUD）
- [ ] iOS 真机运行验证（待新 Mac）

---

## 3. 已完成记录

| 日期 | 完成内容 | 验证结果 |
|------|---------|---------|
| 2026-08-06 | 项目初始化：AGENTS.md v2.0.0、文档分域目录（docs/skills、docs/migration、docs/optimize、docs/future） | 已就绪 |
| 2026-08-06 | 初始化 6 份规范文档（本次任务） | 已验收 |
| 2026-08-06 | 部署 9 个技能文档到 docs/skills/ | 已完成 |
| 2026-08-06 | 生成 4 份项目文档（README/BUILD_CONFIG/GETTING_STARTED/reference-resource） | 已完成 |
| 2026-08-06 | 生成 6 个模块 DOMAIN.md | 已完成 |
| 2026-10-09 | 修复 iOS 编译失败并接通 CocoaPods 集成（iOS 入口迁至 `:app`、framework 统一为 `Shared`、Podfile/podspec 接入、移除 Xcode 旧 `Compile Kotlin Framework` 脚本、feature framework 名去冒号） | 编译通过（提交 `587b06e`） |
| 2026-10-17 | 统一各模块 compileSdk 为 37（`:core`/`:app`/`:feature:*` 原为 36.1，与 `:shared`、androidx.core 1.19.0、mmkv-kotlin 的 AAR 元数据要求冲突） | `assembleDebug` + `assembleRelease` 通过 |
| 2026-10-23 | iOS 启动装配：`IosAppInit.kt` 依序初始化日志 → MMKV（沙箱 Documents）→ Koin；补充 `pod 'kmp_xlog'` 解决 Mars XLog 原生库链接失败 | 模拟器运行通过（MMKV 初始化日志正常、进程无崩溃） |
| 2026-10-29 | 重组 BUILD_CONFIG.md「iOS / CocoaPods 集成」章节为「添加依赖 → 声明接口/方法 → 具体调用」三段式（纯文档重排，无代码变更） | 文档自查通过（信息点无丢失、引用与代码一致） |
| 2026-10-29 | 同步 PLAN.md 状态：6 条 8 月旧待办核对为已完成并勾选，新增 4 条剩余验证待办与进行任务 | 文档自查通过（与 git 历史、README 验证表核对一致） |

---

## 4. 总结（最近一轮）

- **已完成**：规范文档体系、模块脚手架、技术栈落地全部验证（Ktorfit / MMKV 含持久化 / 安全存储 / 网络 / 导航，README 表 ✅）；iOS 模拟器运行通过；PLAN / README 文档状态同步（10-29）。
- **未完成**：SQLDelight 数据库验证（表创建 + CRUD）+ iOS 真机运行验证。
- **待改进**：每完成一轮验证回到本文件更新状态，并与 README 验证表保持口径一致。

---

* 记忆与偏好见 [MEMORY.md](MEMORY.md)；执行规则见 [AGENT_RULES.md](AGENT_RULES.md)。