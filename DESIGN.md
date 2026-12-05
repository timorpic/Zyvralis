# DESIGN.md — 技术架构与设计规范

## 1. Architecture

- **模块**：工程拆为 6 个 Gradle 模块，依赖方向单向向下：
  - `:app`：应用外壳与界面。`MainActivity`、`HopLinkApp`、`ui/`（Compose 页面、ViewModel、导航、通用 UI 组件）、`receiver/`（BootReceiver）、`di/`（Hilt 组合根）、应用资源与 `AndroidManifest.xml`。
  - `:data`：数据与编排层。`data/repository/`（Proxy、Profile、Connection、Log、Rules、Providers、Settings 仓库）、`data/settings/SettingsStore`、`data/worker/`（订阅定时更新）、`RuntimeConfigFactory`。
  - `:service`：隧道服务。`ProxyVpnService`、`BypassRoutes`；自己的 `AndroidManifest.xml` 声明 VpnService 与前台服务权限，自带通知图标 `ic_stat_hoplink`。
  - `:core`：内核接入。Go 桥接 `core.go`、gomobile 构建脚本 `core/build.sh`、Kotlin 侧 `MihomoCore`、`MihomoApiClient`、`MihomoModels`、`MihomoConfigManager`、`MihomoLogClient`、`SubscriptionDownloader`、`GeoDataInstaller`、`YamlValidation`、`ConfigMerge`、`ProfileDisplay`；`src/main/assets/geo/` 下的 GeoIP/GeoSite 数据也归此模块。
  - `:common`：共享基础。`i18n/`（`t()` 与中英映射）、`common/Formatters.kt`、`common/TunnelOptions.kt`（`TunStack`、`SplitTunnelMode`）。
  - `:design`：设计系统。主题、色板、排版、形状、动效、间距 Token、共享 Compose 组件；`ArchitectureTest` 也在此模块。
- **数据流**：UI 事件 → ViewModel → Repository / 控制接口 → Mihomo External Controller → 轮询或 WebSocket → StateFlow → UI；代理、连接、日志、规则等状态均由内核返回决定，不做乐观假造。
- **单一实现**：
  - External Controller 的地址与密钥由 `MihomoApiClient` 在每次请求时通过注入的 `ControllerEndpoint` provider 解析；仓库不再各自 `configure()`。
  - `SettingsStore.snapshot: Flow<AppSettings>` 是持久化设置的唯一聚合来源；单项 Flow 由该快照派生。
  - 设置页写入直接调用 `SettingsStore`；`SettingsRepository` 只保留需要编排的行为（例如在线 patch、调度、导入导出）。
  - 运行配置 YAML 统一由 `RuntimeConfigFactory` 组装，启动、重载与校验共用。
  - 用户可见文案统一走 `:common` 的 `t()`；时间/流量格式化统一在 `common/Formatters.kt`。
  - 颜色等设计 Token 只在 `:design` 定义；`ArchitectureTest` 扫描其他模块源码，出现 `Color(0x` 即失败。
- **内核边界**：mihomo 以 gomobile 编译的 AAR 在进程内运行。Go 桥接只暴露生命周期与控制接口：`StartTun(callbacks, fd, configPath, options)`、`StopTun`、`StartController`、`ReloadConfig`、`ValidateConfig`、`SetMode`、`SubscribeLogs`、`Version`、`Shutdown`。VpnService 建立 TUN 后把 fd 交给内核；其余数据（代理、连接、延迟、日志）由 External Controller（`127.0.0.1` + 持久化 Secret）提供。
- **构建边界**：`core/build.sh` 默认输出到 `core/libs/hoplink-core.aar`，`:core` 以 `files("libs/hoplink-core.aar")` 消费；AAR 不入库。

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
| 内核 | mihomo（MetaCubeX） | v1.19.35 Alpha `8800161758a6` | 官方内核，gomobile 构建 |
| 图标 | Material Symbols / 项目内统一图标集 | — | 单一图标库，不混用 |
| 构建环境 | CI 云原生构建 | — | 本机不执行编译/构建 |

## 3. Directories and Dependency Boundaries

模块依赖图（无环）：

```text
app  → design, common, core, service, data
data → core, common, service
service → core, common
core → common
design, common → 无业务模块依赖
```

- 新代码按职责进入对应模块：页面与导航进 `:app`，数据与编排进 `:data`，隧道服务进 `:service`，内核契约进 `:core`，共享文案/格式化/隧道选项进 `:common`，主题与设计 Token 进 `:design`。
- Gradle 模块依赖本身就是边界约束：跨模块访问必须显式声明依赖；禁止反向依赖或绕过边界。
- `:app` 内每个页面一个 `ui/feature/<name>/` 目录（Screen + ViewModel）；UI 不直接构造 HTTP 请求。

## 4. Core Design Principles and Patterns

- **架构原则**：单一真实数据源；UI 只渲染状态；内核状态由内核返回决定，不做乐观假造；同一行为只在一处实现。
- **异常处理**：统一错误类型（网络超时、内核未就绪、配置非法、鉴权失败），一层转换为用户可读文案；只读请求在网络错误时重试一次；禁止静默吞异常。
- **并发与状态**：内核生命周期、代理切换、测速、连接刷新各自持有独立协程作用域；连接列表按需节流刷新（间隔与快照 diff 由 Repository 处理，避免高频重组）。
- **多语言**：中文文案作为源键，`common/i18n/Translations.kt` 提供英文映射，用户可见文案统一调用 `t()`；`LanguageState` 由设置页写入 DataStore，主界面按语言键整树重组，服务在启动时恢复语言并刷新通知。
- **禁用假数据**：所有代理、连接、日志、延迟数据来自内核 API；内核不可用时展示真实错误与空状态。

## 5. Interfaces and Data Contracts

- **核心实体**：`Profile`（id、名称、类型 URL/本地、路径、更新时间、自动更新策略）、`ProxyGroup`（名称、类型、当前选择、节点列表）、`ProxyNode`（名称、地区、延迟）、`Connection`（应用名称与包名、域名/IP、上下行、规则、链、时长）、`LogEntry`（时间、等级、消息）、`KernelState`。
- **内核 API（External Controller，位于 127.0.0.1 随机端口）**：
  - 状态：`GET /version`、`GET /configs`、`PATCH /configs`（mode）、`PUT /configs?force=true`（换配置）
  - 代理：`GET /proxies`、`PUT /proxies/{name}`、`GET /proxies/{name}/delay`、`GET /group/{name}/delay`
  - 连接：`GET /connections`、`DELETE /connections`、`DELETE /connections/{id}`
  - 日志：`WS /logs?level=debug`
  - 规则与维护：`GET /rules`、`POST /configs/geo`、`POST /cache/fakeip/flush`、`POST /cache/dns/flush`
  - 所有请求带 `Authorization: Bearer <secret>`；Secret 首次运行时生成并保存在应用私有 DataStore，不硬编码。地址与密钥由 `MihomoApiClient` 每次请求时通过注入的 `ControllerEndpoint` provider 解析。
- **配置**：`profiles/` 存原始 YAML（不可变源）与 `<id>.override.yaml`，`runtime/` 只存生效副本；运行配置 YAML 由 `RuntimeConfigFactory` 统一组装，启动、重载与校验共用。编辑先写临时文件、校验通过后原子替换，保留备份。

## 6. UI 与工程规范

### 6.1 设计系统（Flexoki，按产品需求，优先于模板默认值）

- 浅色（Flexoki Cyan）：页面背景中性近白 `#F7F8F7`；卡片为液态玻璃面：半透明白底渐变、亮色上缘细边与柔和阴影；主强调与图标 600 `#24837B`；辅助 400 `#3AA99F`；正文 900 `#122F2C`；次要文字 700 `#1C6C66`；链接 `#0090D4`。色阶：50 `#DDF1E4` / 100 `#BFE8D9` / 200 `#87D3C3` / 300 `#5ABDAC` / 400 `#3AA99F` / 500 `#2F968D` / 600 `#24837B` / 700 `#1C6C66` / 800 `#164F4A` / 900 `#122F2C`。
- 深色（Flexoki Black）：背景 `#100F0F`；卡片 950 `#1C181A`；正文 200 `#CECDC3`；次要文字 500 `#878580`；强调 `#FF5CAA`。色阶：950 `#1C181A` / 900 `#282726` / 850 `#343331` / 800 `#403E3C` / 700 `#575653` / 600 `#6F6E69` / 500 `#878580` / 400 `#9F9D96` / 200 `#CECDC3`。
- 浅色与深色各自独立，不互相反转；圆角、间距与无障碍规则不变。
- 导航：覆盖式悬浮圆角底栏（28dp 圆角、中性细边、无阴影，内容可滚到其下方），底栏只显示图标，选中项使用滑动胶囊玻璃高亮（半透明填充 + 亮边）配合图标变色及轻微缩放；动效使用 `Motion` 的 160/240/320ms 与 0.82 阻尼软弹簧。
- 首页标题区（logo、标题与模式）固定在页面顶部，卡片从其下方滚过，顶部用页面背景渐隐避免文字与卡片重叠；右上角操作默认收起，点击后向左展开，与 logo 垂直居中对齐，并以悬浮胶囊覆盖在滚动内容之上；卡片统一使用液态玻璃（`GlassCard` → `GlassSurface`），浅色页面背景为中性近白 `#F7F8F7`。悬浮在内容之上的胶囊使用不透明玻璃变体，避免下层文字透出。
- 圆角卡片、轻阴影；不使用大块深色与复杂渐变。
- 间距 4dp 网格；页面统一 16dp 边距；图标统一线性风格。
- 自适应：内容区最大宽度 720dp 并居中；可用宽度 ≥600dp 时首页卡片与设置入口切换为双栏（`AdaptiveTwoColumn`），更窄时保持单栏。
- 无障碍：所有图标按钮有 contentDescription；正文对比度满足 WCAG AA。

### 6.2 代码规范

- 颜色、字号、间距只用 Token，禁止硬编码字面量；颜色等设计 Token 只在 `:design` 定义，`ArchitectureTest` 扫描其他模块源码，出现 `Color(0x` 即失败。
- 所有可点击元素必须有真实行为或明确禁用态；重要操作有失败反馈。
- 空状态、加载态、错误态齐全；不用占位假数据填充。

### 6.3 质量与验证命令

- **执行原则**：本机不编译、不构建；CI 只在推送 `v*` 发布标签时触发构建与 Release（见 `.github/workflows/android.yml`），`main` 推送不构建。
- 命令列表（CI 流水线内）：
  - 内核 AAR（Gradle 之前）：`cd core && ./build.sh libs`
  - 全模块单元测试：`./gradlew testDebugUnitTest`
  - Debug APK：`./gradlew :app:assembleDebug`
