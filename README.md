# hopLink

基于 mihomo 内核的 Android 代理客户端，界面使用 Kotlin、Jetpack Compose、Material 3 与 MVVM 构建，代理能力由进程内的 mihomo 内核提供。

当前处于 Phase 7 阶段：工程骨架、内核接入、VpnService、代理、配置、连接、日志、规则、设置与 YAML 编辑器均已实现，并完成生命周期与性能优化；真机 VPN 验证待完成。代理、连接、日志、规则与延迟数据均来自内核 API，内核不可用时展示真实错误与空状态。

## 功能规划

底部导航固定五个 Tab；日志、规则浏览、YAML 编辑器与内核管理为二级页面。

- 首页：会话状态卡与圆形开关、活动卡（实时上下行、60 秒柱状图、累计流量、连接数）、网络卡（网络类型、代理模式、本地 IP、网关）、快捷操作、内核信息，布局对齐 Surge 6；按压回弹与页面转场参考 ColorOS 的流畅动效。已实现。
- 代理：策略组与节点切换、延迟测试、搜索与筛选；提供者页面可更新代理/规则提供者，并为代理提供者测速。已实现。
- 配置：URL/文件/剪贴板导入、`clash://install-config` 链接导入、多配置切换、创建副本、每配置 YAML 覆写、手动与定时更新；更新失败保留原配置。已实现。
- 连接：实时连接列表与详情、应用名称与图标、关闭单条或全部连接。已实现。
- 快捷方式：长按桌面图标可切换连接或停止代理。已实现。
- 设置：入口页按外观与语言、启动与网络、订阅、DNS、内核、高级分区；包含主题、语言（跟随系统/简体中文/English）、开机自启、允许局域网、IPv6、旁路私有网络、DNS 劫持、允许绕过 VPN、系统代理、动态通知、TUN 栈、应用分流、订阅自动更新周期、日志级别、内核重启、GeoIP/GeoSite 在线更新与文件导入、Fake-IP/DNS 缓存清理、配置备份与恢复。已实现。
- 二级页面：实时日志与筛选、规则浏览与搜索、代理/规则提供者、YAML 编辑器（高亮、查找跳转、多行缩进、校验、备份）、应用分流选择；高级设置中提供帮助文档入口。已实现。

内核能力（规划中）：

- mihomo 以 gomobile 编译的 AAR 在进程内运行；VpnService 建立 TUN 后将 fd 交给内核。
- External Controller 仅监听 `127.0.0.1` 随机端口，Secret 运行时生成；HTTP 获取状态、代理与连接，WebSocket 接收实时日志。
- 规则 / 全局 / 直连模式切换（设置 → 内核）、配置切换、代理节点选择与测速。

## 技术栈

| 领域 | 选型 |
| --- | --- |
| 语言 | Kotlin 2.5.0，Coroutines + StateFlow |
| 构建 | AGP 9.5.3（Gradle 9.9.3） |
| UI | Jetpack Compose + Material 3（Compose BOM 2026.12.00） |
| 导航 | Navigation Compose 2.10.2 |
| 依赖注入 | Hilt 2.61 |
| 网络 | OkHttp 5.5.1（HTTP + WebSocket） |
| 内核 | mihomo v1.19.34，gomobile AAR |
| SDK | compileSdk 37.2 / targetSdk 37，minSdk 26 |
| 其他 | kotlinx-serialization、DataStore、SnakeYAML |

## 目录结构

单 Gradle 模块 `app`，`app/src/main/java/cool/swise/hoplink/` 下按包分层，依赖方向单向向下：

- `ui/`：Compose 页面、导航、主题与通用组件；页面位于 `ui/feature/<name>/`（Screen + ViewModel）。
- `data/`：代理、连接、日志、配置与设置的 Repository。
- `mihomo/`：内核接入层，包含 Controller 客户端、内核生命周期与配置文件管理。
- `service/`：VpnService、前台服务与通知。
- `di/`：Hilt 模块。
- `design/`：Design Tokens（`Color.kt`、`Type.kt`、`Shape.kt`、`Dimens.kt`）与可复用组件。

依赖方向为 `ui` → （`data`、`mihomo` 接口、`design`），`data` → `mihomo` + 存储，`service` → `mihomo`；UI 不直接构造 HTTP 请求。

## 构建与运行

构建在 GitHub Actions 完成（`.github/workflows/android.yml`）：安装 JDK 17、Go 1.27.4 与 Android SDK/NDK，用 gomobile 构建 `app/libs/hoplink-core.aar`，执行 `:app:testDebugUnitTest`、`:app:assembleDebug` 与 `:app:assembleRelease`，上传 APK artifact；推送 `v*` 标签时创建 GitHub Release 并附带两个 APK。Release 签名密钥由仓库 Secrets 注入，不进入代码库。

## 安装

构建产物按 ABI 拆分，正式签名的 `hoplink-arm64-v8a.apk`（绝大多数设备）与 `hoplink-armeabi-v7a.apk`（32 位设备），以及调试签名的通用包 `hoplink-debug.apk`，可从 [Releases](https://github.com/timorpic/hopLink/releases) 页面或 Actions 的 `hoplink-apks` artifact 下载。不确定架构时执行 `adb shell getprop ro.product.cpu.abi`，arm64 设备安装 arm64 包：

```bash
adb install -r hoplink-arm64-v8a.apk
```

首次连接需在系统弹窗中授予 VPN 权限；应用只把 External Controller 暴露在 `127.0.0.1` 的随机端口，密钥在首次运行时生成并保存在应用私有 DataStore。

## 已知限制

- 内核与 VPN 已接入并通过编译，尚未在真机验证启停与流量。
- Release 按 ABI 拆分（arm64-v8a / armeabi-v7a），单包包含一套 mihomo 内核与内置 Geo 数据；release 构建已启用 R8 与资源压缩。
- 旧版 Debug 签名与正式签名不兼容，从旧版升级需先卸载。
- 外部控制 Intent（START/STOP/TOGGLE）与 `clash://` 安装链接对任何调用方开放，链接会直接导入其中的配置；只应在可信来源使用。
- 地区标识根据节点名称推断，仅在有明确关键词时显示；无法识别时不显示。
- 真机 VPN 启停、流量与策略组切换验证尚未执行。
- 自动更新只刷新配置文件；VPN 运行期间需手动重载配置或重连后生效。
- DNS 以当前配置的 `dns` 段为准，设置页展示其摘要，修改需在 YAML 编辑器中完成。
- 内核随应用版本发布，不提供独立的内核下载更新。
- 首页、连接页与日志流仅在前台运行；退到后台后停止轮询与日志推送。
- 平板与横屏下内容区最大宽度 720dp 并居中显示；键盘弹出时内容整体上移。
- 超过 2000 行的配置在编辑器中隐藏行号，超过 20 万字符时关闭语法着色。
- 内核以 `find-process-mode: always` 解析连接所属进程，便于显示应用名称与图标；解析失败或不可见的包显示进程名与字母占位图标。
- 应用分流列表只显示带启动入口的应用；开机自启依赖已授予的 VPN 授权。
- 配置覆写通过 YAML 编辑器完成，未提供独立的覆写表单。
- URL 订阅配置可在编辑器中修改，但下次订阅更新会覆盖这些修改。
- APK 由 GitHub Actions 构建并作为 Release 附件发布。
- 首页只显示实时速率与累计总量，不绘制历史流量曲线。

## 文档索引

- [AGENTS.md](AGENTS.md)：仓库协作的硬规则与文档索引。
- [TASK.md](TASK.md)：当前任务的目标、验收、执行记录与交接。
- [TODO.md](TODO.md)：已确认任务列表与统一状态。
- [DESIGN.md](DESIGN.md)：分层架构、内核边界、技术选型与 UI 规范。
- [docs/testing.md](docs/testing.md)：真机测试清单与记录表。
- [docs/release-notes.md](docs/release-notes.md)：0.1.0 功能与已知限制。
- [MEMORY.md](MEMORY.md)：项目背景、已确认决策与长期约束。
- [ROADMAP.md](ROADMAP.md)：阶段目标与里程碑。
- `docs/workflow.md`、`docs/handoff.md`、`docs/release.md`：按需读取的执行、交接与发布流程。
