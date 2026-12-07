# hopLink

简体中文 | [English](README.en.md)

基于 mihomo 内核的 Android 代理客户端，界面使用 Kotlin、Jetpack Compose、Material 3 与 MVVM 构建，代理能力由进程内的 mihomo 内核提供。

当前版本已实现工程骨架、内核接入、VpnService、代理、配置、连接、日志、规则、设置与 YAML 编辑器，并完成生命周期与性能优化。VPN 启停、流量、策略组切换与 Tailscale 已在真机验证，其余用例按 `docs/testing.md` 继续。代理、连接、日志、规则与延迟数据均来自内核 API，内核不可用时展示真实错误与空状态。

## 预览

| 首页 | 代理 | 配置 | 连接 | 设置 |
|:---:|:---:|:---:|:---:|:---:|
| <img src="docs/screenshots/home.webp" width="180" alt="首页"> | <img src="docs/screenshots/proxy.webp" width="180" alt="代理"> | <img src="docs/screenshots/profiles.webp" width="180" alt="配置"> | <img src="docs/screenshots/connections.webp" width="180" alt="连接"> | <img src="docs/screenshots/settings.webp" width="180" alt="设置"> |

## 功能规划

悬浮圆角底栏固定五个 Tab；日志、规则浏览、YAML 编辑器与内核管理为二级页面。

- 首页：会话状态卡与圆形开关、活动卡（实时上下行、60 秒柱状图、累计流量、连接数）、网络卡（网络类型、代理模式、本地 IP、网关）、快捷操作、内核信息，布局对齐 Surge 6；右上角操作默认收起、点击向左展开，底栏为覆盖式悬浮圆角栏，选中图标变色，按压回弹与页面转场参考 ColorOS 的流畅动效。已实现。
- 代理：策略组与节点切换、策略组/提供者图标、延迟测试、按延迟排序、隐藏不可用节点、搜索与筛选；提供者页面可更新代理/规则提供者，并为代理提供者测速。已实现。
- 配置：URL/文件/剪贴板导入、`clash://install-config` 链接导入、多配置切换、创建副本、每配置 YAML 覆写、手动与按配置定时更新、订阅流量与到期信息；更新失败保留原配置。已实现。
- 连接：实时连接列表与详情、按连接时间/下载/上传排序、应用名称与图标、关闭单条或全部连接。已实现。
- 快捷方式：长按桌面图标可切换连接或停止代理；快捷设置中可添加 hopLink 磁贴。已实现。
- Android TV：提供 leanback 启动器入口与横幅，遥控器可完成基本导航。已实现。
- 设置：入口页按外观与语言、启动与网络、订阅、内核、高级、覆写分区；包含主题、语言（跟随系统/简体中文/繁體中文/English）、开机自启、允许局域网、IPv6、旁路私有网络、DNS 劫持、允许绕过 VPN、系统代理、动态通知、TUN 栈、MTU 与 UDP 超时、应用分流、订阅自动更新周期与 User-Agent、控制器端口与局域网访问、混合端口、日志级别、内核重启、GeoIP/GeoSite 在线更新与文件导入、Fake-IP/DNS 缓存清理、配置备份与恢复。已实现。
- 二级页面：实时日志与筛选、规则浏览与搜索、代理/规则提供者、YAML 编辑器（高亮、查找跳转、多行缩进、校验、备份）、应用分流选择；高级设置中提供帮助文档入口。已实现。

内核能力（规划中）：

- mihomo 以 gomobile 编译的 AAR 在进程内运行；VpnService 建立 TUN 后将 fd 交给内核。
- External Controller 默认监听 `127.0.0.1`，端口可在设置中修改、Secret 可重置；开启局域网访问后绑定 `0.0.0.0`，仍要求 Secret。HTTP 获取状态、代理与连接，WebSocket 接收实时日志。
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
| 内核 | mihomo Alpha `8800161758a6`（2026-12-04），gomobile AAR |
| SDK | compileSdk 37.2 / targetSdk 37，minSdk 33 |
| 其他 | kotlinx-serialization、DataStore、SnakeYAML |

## 目录结构

工程为 6 个 Gradle 模块，依赖方向无环：

- `:app`：应用外壳与界面。`MainActivity`、`HopLinkApp`、`ui/`（Compose 页面、ViewModel、导航、通用 UI 组件）、`receiver/`（BootReceiver）、`di/`（Hilt 组合根）、应用资源与 `AndroidManifest.xml`。
- `:data`：数据与编排层。`data/repository/`（Proxy、Profile、Connection、Log、Rules、Providers、Settings 仓库）、`data/settings/SettingsStore`、`data/worker/`（订阅定时更新）、`RuntimeConfigFactory`。
- `:service`：隧道服务。`ProxyVpnService`、`BypassRoutes`；自己的 `AndroidManifest.xml` 声明 VpnService 与前台服务权限，自带通知图标 `ic_stat_hoplink`。
- `:core`：内核接入。Go 桥接 `core.go`、gomobile 构建脚本 `core/build.sh`、Kotlin 侧 `MihomoCore`、`MihomoApiClient`、`MihomoModels`、`MihomoConfigManager`、`MihomoLogClient`、`SubscriptionDownloader`、`GeoDataInstaller`、`YamlValidation`、`ConfigMerge`、`ProfileDisplay`；`src/main/assets/geo/` 下的 GeoIP/GeoSite 数据也归此模块。
- `:common`：共享基础。`i18n/`（`t()` 与中英映射）、`common/Formatters.kt`、`common/TunnelOptions.kt`（`TunStack`、`SplitTunnelMode`）。
- `:design`：设计系统。主题、色板、排版、形状、动效、间距 Token、共享 Compose 组件；`ArchitectureTest` 也在此模块。

依赖方向：

```text
app  → design, common, core, service, data
data → core, common, service
service → core, common
core → common
design, common → 无业务模块依赖
```

Gradle 模块依赖本身就是边界约束：跨模块访问必须显式声明依赖。

## 从源码构建

需要 JDK 17、Go 1.27.4、Android SDK Platform 37.2、Build-Tools 37.0.0 与 NDK 28.2.13676358。

```bash
# 1. 构建内核 AAR（产物不入库）
(cd core && ./build.sh libs)

# 2. 单元测试与 APK
./gradlew testDebugUnitTest
./gradlew :app:assembleDebug
./gradlew :app:assembleRelease
```

发布构建需要环境变量 `ANDROID_KEYSTORE_PATH`、`ANDROID_KEYSTORE_PASSWORD`、`ANDROID_KEY_ALIAS` 与 `ANDROID_KEY_PASSWORD`；缺少时 Release 保持未签名。官方 APK 使用维护者的私钥签名，自构建包的签名不同，不能覆盖安装官方版本。

CI 使用同一流程（`.github/workflows/android.yml`）：安装 JDK 17、Go 1.27.4 与 Android SDK/NDK，先构建内核 AAR，再运行单元测试与 Release 构建；推送 `v*` 标签时创建 GitHub Release 并附带按 ABI 拆分的两个 APK。签名密钥由仓库 Secrets 注入，不进入代码库。

## 安装

仅支持 Android 13（API 33）及以上设备。构建产物按 ABI 拆分，正式签名的 `hoplink-arm64-v8a.apk`（绝大多数设备）与 `hoplink-armeabi-v7a.apk`（32 位设备），可从 [Releases](https://github.com/timorpic/hopLink/releases) 页面下载。不确定架构时执行 `adb shell getprop ro.product.cpu.abi`，arm64 设备安装 arm64 包：

```bash
adb install -r hoplink-arm64-v8a.apk
```

首次连接需在系统弹窗中授予 VPN 权限；External Controller 默认只监听 `127.0.0.1`，端口可在设置中修改、密钥可查看或重置，保存在应用私有 DataStore。

## 已知限制

- Release 按 ABI 拆分（arm64-v8a / armeabi-v7a），单包包含一套 mihomo 内核与内置 Geo 数据；release 未开启 R8，内核库在 APK 内压缩存储，首次安装时由系统解压。
- 旧版 Debug 签名与正式签名不兼容，从旧版升级需先卸载。
- 外部控制 Intent（START/STOP/TOGGLE）与 `clash://` 安装链接对任何调用方开放，链接会直接导入其中的配置；只应在可信来源使用。
- 「允许局域网访问控制器」会以明文 HTTP 暴露 mihomo 控制器（含配置修改与重启接口），仅应在可信网络临时开启。
- 地区标识根据节点名称推断，仅在有明确关键词时显示；无法识别时不显示。
- 应用分流、开机自启、连接列表与日志等其余真机用例尚未完成验证，清单见 `docs/testing.md`。
- 自动更新只刷新配置文件；VPN 运行期间需手动重载配置或重连后生效。
- DNS 以当前配置的 `dns` 段为准；设置页的 DNS 表单保存到该配置的覆写文件。
- 内核随应用版本发布，不提供独立的内核下载更新。
- 首页与连接页仅在前台轮询；日志流只在日志页可见且开关打开时运行，离开页面即停止。
- 卡片使用半透明液态玻璃材质；Compose 没有背景模糊，玻璃效果由半透明渐变、亮边与阴影模拟。个别 ROM 若将半透明层渲染成矩形，请反馈。
- 平板与横屏下内容区最大宽度 720dp 并居中显示；可用宽度 ≥600dp 时首页与设置主页自动改为双栏。键盘弹出时内容整体上移。
- 超过 2000 行的配置在编辑器中隐藏行号，超过 20 万字符时关闭语法着色。
- 内核以 `find-process-mode: always` 解析连接所属进程，便于显示应用名称与图标；解析失败或不可见的包显示进程名与字母占位图标。
- 应用分流默认隐藏系统应用，可在选择器内切换显示；开机自启依赖已授予的 VPN 授权。
- 连接列表中的 DNS 标记覆盖 53 端口、DNS 规则与 fake-IP 地址；DoH 走 443 时无法从连接元数据识别为 DNS。
- 覆写表单覆盖连接优化、流量嗅探与 DNS；规则/节点列表的增补需在 YAML 覆写中使用 `prepend-` / `append-` 键。
- URL 订阅配置可在编辑器中修改，但下次订阅更新会覆盖这些修改。
- APK 由 GitHub Actions 构建并作为 Release 附件发布。

## 致谢

- [mihomo](https://github.com/MetaCubeX/mihomo)：本项目的代理内核，通过 gomobile 编译为 AAR 并在进程内运行，以 GPL-3.0 授权。
- [meta-rules-dat](https://github.com/MetaCubeX/meta-rules-dat)：随 APK 内置的 GeoIP/GeoSite 数据，以 GPL-3.0 授权。
- [AndroidX](https://developer.android.com/jetpack/androidx)、[Jetpack Compose](https://developer.android.com/compose)、[Kotlin](https://kotlinlang.org)、[Hilt](https://dagger.dev/hilt)、[OkHttp](https://square.github.io/okhttp/)、[kotlinx.coroutines](https://github.com/Kotlin/kotlinx.coroutines)、[kotlinx.serialization](https://github.com/Kotlin/kotlinx.serialization)、[SnakeYAML](https://bitbucket.org/snakeyaml/snakeyaml)：本项目使用的开源库。
- 界面视觉与交互参考 Surge 6 与 ColorOS，布局与动效为独立实现，感谢其带来的启发。

## 贡献

见 [CONTRIBUTING.md](CONTRIBUTING.md)。安全问题请按 [SECURITY.md](SECURITY.md) 私下报告。

## 许可证

hopLink 以 GNU General Public License v3.0 发布，完整文本见 [LICENSE](LICENSE)。分发 APK 时需要同时提供对应版本的源码。第三方组件及其许可证见 [THIRD-PARTY-NOTICES.md](THIRD-PARTY-NOTICES.md)。

## 文档索引

- [AGENTS.md](AGENTS.md)：仓库协作的硬规则与文档索引。
- [TASK.md](TASK.md)：当前任务的目标、验收、执行记录与交接。
- [TODO.md](TODO.md)：已确认任务列表与统一状态。
- [DESIGN.md](DESIGN.md)：Native 视觉设计系统（画布、玻璃面板、排版、组件、动效）。
- [docs/architecture.md](docs/architecture.md)：模块架构、内核边界与技术选型。
- [docs/adr/0001-module-boundaries.md](docs/adr/0001-module-boundaries.md)：多模块边界决策。
- [docs/adr/0002-canonical-sources.md](docs/adr/0002-canonical-sources.md)：控制器、设置与格式化的单一来源。
- [docs/testing.md](docs/testing.md)：真机测试清单与记录表。
- [docs/release-notes.md](docs/release-notes.md)：当前版本的发布说明。
- [MEMORY.md](MEMORY.md)：项目背景、已确认决策与长期约束。
- [ROADMAP.md](ROADMAP.md)：阶段目标与里程碑。
- `docs/workflow.md`、`docs/handoff.md`、`docs/release.md`：按需读取的执行、交接与发布流程。
