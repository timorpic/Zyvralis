# Zyvralis

简体中文 | [English](README.en.md)

基于 mihomo 内核的 Android 代理客户端，界面使用 Kotlin、Jetpack Compose、Material 3 与 MVVM 构建，代理能力由进程内的 mihomo 内核提供。

当前版本已实现工程骨架、内核接入、VpnService、代理、配置、连接、日志、规则、设置与 YAML 编辑器，并完成生命周期与性能优化。VPN 启停、流量、策略组切换与 Tailscale 已在真机验证，其余用例按 `docs/testing.md` 继续。代理、连接、日志、规则与延迟数据均来自内核 API，内核不可用时展示真实错误与空状态。

## 预览

**浅色主题**

| 首页 | 代理 | 配置 | 连接 | 设置 |
|:---:|:---:|:---:|:---:|:---:|
| <img src="docs/screenshots/light/home.webp" width="180" alt="首页（浅色）"> | <img src="docs/screenshots/light/proxy.webp" width="180" alt="代理（浅色）"> | <img src="docs/screenshots/light/profiles.webp" width="180" alt="配置（浅色）"> | <img src="docs/screenshots/light/connections.webp" width="180" alt="连接（浅色）"> | <img src="docs/screenshots/light/settings.webp" width="180" alt="设置（浅色）"> |

**深色主题**

| 首页 | 代理 | 配置 | 连接 | 设置 |
|:---:|:---:|:---:|:---:|:---:|
| <img src="docs/screenshots/dark/home.webp" width="180" alt="首页（深色）"> | <img src="docs/screenshots/dark/proxy.webp" width="180" alt="代理（深色）"> | <img src="docs/screenshots/dark/profiles.webp" width="180" alt="配置（深色）"> | <img src="docs/screenshots/dark/connections.webp" width="180" alt="连接（深色）"> | <img src="docs/screenshots/dark/settings.webp" width="180" alt="设置（深色）"> |

## 社区

- 讨论群组：https://t.me/Zyvralis
- 通知公告：https://t.me/Zyvralis_news

## 功能规划

悬浮圆角底栏固定五个 Tab；日志、规则浏览、YAML 编辑器与内核管理为二级页面。

- 首页：会话状态卡与圆形开关、活动卡（实时上下行、60 秒柱状图、累计流量、连接数）、网络卡（网络类型、代理模式、本地 IP、网关）、快捷操作、内核信息；右上角操作默认收起、点击向左展开，底栏为覆盖式悬浮圆角栏，选中图标变色，按压回弹与页面转场流畅动效。已实现。
- 代理：策略组与节点切换、策略组/提供者图标、延迟测试、按延迟排序、隐藏不可用节点、搜索与筛选；提供者页面可更新代理/规则提供者，并为代理提供者测速。已实现。
- 配置：URL/文件/剪贴板导入、`clash://install-config` 链接导入、多配置切换、创建副本、每配置 YAML 覆写、手动与按配置定时更新、订阅流量与到期信息；更新失败保留原配置。已实现。
- 连接：实时连接列表与详情、按连接时间/下载/上传排序、应用名称与图标、关闭单条或全部连接。已实现。
- 快捷方式：长按桌面图标可切换连接或停止代理；快捷设置中可添加 Zyvralis 磁贴。已实现。
- Android TV：提供 leanback 启动器入口与横幅，遥控器可完成基本导航。已实现。
- 设置：入口页按外观与语言、启动与网络、订阅、内核、高级、覆写分区；包含主题、语言（跟随系统/简体中文/繁體中文/English）、开机自启、允许局域网、IPv6、旁路私有网络、DNS 劫持、允许绕过 VPN、系统代理、动态通知、TUN 栈、MTU 与 UDP 超时、应用分流、订阅自动更新周期与 User-Agent、控制器端口与局域网访问、混合端口、日志级别、内核重启、应用更新检查、GeoIP/GeoSite 在线更新与文件导入、Fake-IP/DNS 缓存清理、配置备份与恢复。已实现。
- 二级页面：实时日志与筛选、规则浏览与搜索、代理/规则提供者、YAML 编辑器（高亮、查找跳转、多行缩进、校验、备份）、应用分流选择；高级设置中提供帮助文档与开源许可入口。已实现。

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

- `:app`：应用外壳与界面。`MainActivity`、`ZyvralisApp`、`ui/`（Compose 页面、ViewModel、导航、通用 UI 组件）、`receiver/`（BootReceiver）、`di/`（Hilt 组合根）、应用资源与 `AndroidManifest.xml`。
- `:data`：数据与编排层。`data/repository/`（Proxy、Profile、Connection、Log、Rules、Providers、Settings 仓库）、`data/settings/SettingsStore`、`data/worker/`（订阅定时更新）、`RuntimeConfigFactory`。
- `:service`：隧道服务。`ProxyVpnService`、`BypassRoutes`；自己的 `AndroidManifest.xml` 声明 VpnService 与前台服务权限，自带通知图标 `ic_stat_zyvralis`。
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

仅支持 Android 13（API 33）及以上设备。构建产物按 ABI 拆分，正式签名的 `zyvralis-arm64-v8a.apk`（绝大多数设备）与 `zyvralis-armeabi-v7a.apk`（32 位设备），可从 [Releases](https://github.com/timorpic/Zyvralis/releases) 页面下载。

## 致谢

- [mihomo](https://github.com/MetaCubeX/mihomo)：本项目的代理内核，通过 gomobile 编译为 AAR 并在进程内运行，以 GPL-3.0 授权。
- [meta-rules-dat](https://github.com/MetaCubeX/meta-rules-dat)：随 APK 内置的 GeoIP/GeoSite 数据，以 GPL-3.0 授权。
- [AndroidX](https://developer.android.com/jetpack/androidx)、[Jetpack Compose](https://developer.android.com/compose)、[Kotlin](https://kotlinlang.org)、[Hilt](https://dagger.dev/hilt)、[OkHttp](https://square.github.io/okhttp/)、[kotlinx.coroutines](https://github.com/Kotlin/kotlinx.coroutines)、[kotlinx.serialization](https://github.com/Kotlin/kotlinx.serialization)、[SnakeYAML](https://bitbucket.org/snakeyaml/snakeyaml)：本项目使用的开源库。

## 贡献

见 [CONTRIBUTING.md](CONTRIBUTING.md)。安全问题请按 [SECURITY.md](SECURITY.md) 私下报告。

## 许可证

Zyvralis 以 GNU General Public License v3.0 发布，完整文本见 [LICENSE](LICENSE)。分发 APK 时需要同时提供对应版本的源码。第三方组件及其许可证见 [THIRD-PARTY-NOTICES.md](THIRD-PARTY-NOTICES.md)。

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
