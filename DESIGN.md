# DESIGN.md — 技术架构与设计规范

## 1. Architecture

- **分层**：单 Gradle 模块 `app`，内部按包严格分层，依赖方向单向向下：
  - `ui/`：Compose 页面、导航、主题、通用组件；只依赖 ViewModel 暴露的 StateFlow 与事件。
  - `ui/viewmodel/`：页面状态与单向数据流，不直接持有 Android 组件（`AndroidViewModel` 仅用于需要 Context 的轻量能力）。
  - `data/`：Repository（代理、连接、日志、配置、设置），负责数据聚合与状态同步。
  - `mihomo/`：内核接入层。`MihomoApiClient`（HTTP/WebSocket）、`MihomoProcessManager`（进程与内核生命周期）、`MihomoConfigManager`（配置文件落盘与校验）。
  - `service/`：`VpnService`、前台服务与通知，向内暴露内核控制接口。
  - `di/`：Hilt 模块。
  - `design/`：Design Tokens（`Color.kt` / `Type.kt` / `Shape.kt` / `Dimens.kt`）与可复用组件。
- **数据流**：UI 事件 → ViewModel → Repository / 控制接口 → Mihomo External Controller → 轮询或 WebSocket → StateFlow → UI。
- **内核边界**：mihomo 以 gomobile 编译的 AAR 在进程内运行。Go 桥接只暴露生命周期与控制接口：`StartTun(callbacks, fd, configPath, options)`、`StopTun`、`StartController`、`ReloadConfig`、`ValidateConfig`、`SetMode`、`SubscribeLogs`、`Version`、`Shutdown`。VpnService 建立 TUN 后把 fd 交给内核；其余数据（代理、连接、延迟、日志）由 External Controller（`127.0.0.1` + 持久化 Secret）提供。
- **构建边界**：`core/` 用 `gomobile bind` 生成 `app/libs/hoplink-core.aar`，只在 cnb 流水线构建；AAR 不入库。

## 2. Tech Stack

| Area | Choice | Version/Spec | Rationale |
| --- | --- | --- | --- |
| 语言与运行时 | Kotlin | 2.5.0 | 与 Compose 编译器插件同版本 |
| 构建 | AGP / Gradle | 9.5.3 / 9.9.3 | 稳定组合；AGP 9 内置 Kotlin，构建链更简单 |
| SDK | compileSdk / targetSdk / minSdk | 37.2 / 37 / 26 | VpnService、前台服务、Compose 均满足 |
| UI | Jetpack Compose + Material 3 | Compose BOM 2026.12.00 | 声明式 UI，统一设计系统 |
| 导航 | Navigation Compose | 2.10.2 | 单 Activity + 导航图 |
| 依赖注入 | Hilt | 2.61 | 官方推荐；规模足够，收益明确 |
| 异步 | Kotlin Coroutines + StateFlow | 随 Kotlin 版本 | 单向数据流 |
| 网络 | OkHttp | 5.5.1 | HTTP + WebSocket（OkHttp 原生支持） |
| 序列化 | kotlinx-serialization | 与 Kotlin 对齐 | DTO 解析 |
| 本地存储 | DataStore (Preferences) + 文件目录 | 最新稳定 | 轻量设置 + 配置文件存储 |
| YAML | SnakeYAML | 2.7 | 配置解析/校验；编辑器高亮为自实现（只做词法着色，不做 AST 重排） |
| 内核 | mihomo（MetaCubeX） | v1.19.x | 官方内核，gomobile 构建 |
| 图标 | Material Symbols / 项目内统一图标集 | — | 单一图标库，不混用 |
| 构建环境 | cnb 云原生构建 | — | 本机不执行编译/构建 |

## 3. Directories and Dependency Boundaries

- `app/src/main/java/<pkg>/` 下按上述分层建包；每个页面一个 `ui/feature/<name>/` 目录（Screen + ViewModel）。
- 新代码放置规则：页面逻辑进 `ui/feature`；跨页面数据进 `data`；内核契约进 `mihomo`；服务与通知进 `service`。
- 依赖约束：`ui` → (`data`, `mihomo` 的接口, `design`)；`data` → `mihomo` + 存储；`service` → `mihomo`；禁止反向依赖，禁止 UI 直接构造 HTTP 请求。

## 4. Core Design Principles and Patterns

- **架构原则**：单一真实数据源；UI 只渲染状态；内核状态由内核返回决定，不做乐观假造。
- **异常处理**：统一错误类型（网络超时、内核未就绪、配置非法、鉴权失败），一层转换为用户可读文案；只读请求在网络错误时重试一次；禁止静默吞异常。
- **并发与状态**：内核生命周期、代理切换、测速、连接刷新各自持有独立协程作用域；连接列表按需节流刷新（间隔与快照 diff 由 Repository 处理，避免高频重组）。
- **多语言**：中文文案作为源键，`i18n/Translations.kt` 提供英文映射；`LanguageState` 由设置页写入 DataStore，主界面按语言键整树重组，服务在启动时恢复语言。
- **禁用假数据**：所有代理、连接、日志、延迟数据来自内核 API；内核不可用时展示真实错误与空状态。

## 5. Interfaces and Data Contracts

- **核心实体**：`Profile`（id、名称、类型 URL/本地、路径、更新时间、自动更新策略）、`ProxyGroup`（名称、类型、当前选择、节点列表）、`ProxyNode`（名称、地区、延迟）、`Connection`（应用名称与包名、域名/IP、上下行、规则、链、时长）、`LogEntry`（时间、等级、消息）、`KernelState`。
- **内核 API（External Controller，位于 127.0.0.1 随机端口）**：
  - 状态：`GET /version`、`GET /configs`、`PATCH /configs`（mode）、`PUT /configs?force=true`（换配置）
  - 代理：`GET /proxies`、`PUT /proxies/{name}`、`GET /proxies/{name}/delay`、`GET /group/{name}/delay`
  - 连接：`GET /connections`、`DELETE /connections`、`DELETE /connections/{id}`
  - 日志：`WS /logs?level=debug`
  - 规则与维护：`GET /rules`、`POST /configs/geo`、`POST /cache/fakeip/flush`、`POST /cache/dns/flush`
  - 所有请求带 `Authorization: Bearer <secret>`；Secret 运行时随机生成并存入内存，不硬编码、不入库明文。
- **配置**：`profiles/` 存原始 YAML（不可变源），`profiles/` 存原始 YAML 与 `<id>.override.yaml`，`runtime/` 只存生效副本；编辑先写临时文件、校验通过后原子替换，保留备份。

## 6. UI 与工程规范

### 6.1 设计系统（Baby Blue，按产品需求，优先于模板默认值）

- 色板（浅色）：50 `#EEF6FF` / 100 `#DBEAFE` / 200 `#BFDBFE` / 300 `#93C5FD` / 400 `#60A5FA` / 500 `#3B82F6` / 600 `#2563EB` / 700 `#1D4ED8` / 800 `#1E40AF` / 900 `#172554`。
- 语义：页面背景 50；卡片 白/100；辅助底 200；主强调 300；主按钮 400；激活 500；主要图标 600；标题 900；正文 800。
- 深色主题单独设计（深海军蓝底 + 低饱和蓝强调），不简单反转。
- 圆角卡片、轻阴影、少量半透明玻璃质感；不使用大块深蓝与复杂渐变。
- 间距 4dp 网格；页面统一 16dp 边距；图标统一线性风格。
- 无障碍：所有图标按钮有 contentDescription；正文对比度满足 WCAG AA。

### 6.2 代码规范

- 颜色、字号、间距只用 Token，禁止硬编码字面量。
- 所有可点击元素必须有真实行为或明确禁用态；重要操作有失败反馈。
- 空状态、加载态、错误态齐全；不用占位假数据填充。

### 6.3 质量与验证命令

- **执行原则**：本机不编译、不构建；全部在 cnb 云原生构建执行（见 `.cnb.yml`）。
- 命令列表（cnb 流水线内）：
  - 类型检查/编译：`./gradlew :app:compileDebugKotlin`
  - 单元测试：`./gradlew :app:testDebugUnitTest`
  - Debug APK：`./gradlew :app:assembleDebug`
  - Lint：`./gradlew :app:lintDebug`
