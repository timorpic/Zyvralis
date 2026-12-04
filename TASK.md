# TASK.md — 当前任务与交接

## Current task

- **Task**: Phase 4 配置管理（导入、切换、重命名、删除、校验、订阅更新）。
- **Status**: IN_PROGRESS（实现与构建完成，真机验证待完成）。
- **Git branch**: `main`，远端 `https://cnb.cool/swiseus/hopLink.git`。
- **Goal and acceptance criteria**:
  - cnb 流水线用 gomobile 构建 mihomo AAR，并由 app 模块消费。
  - VpnService 建立 TUN 并把 fd 交给内核，启停与内核生命周期一致。
  - External Controller 客户端与内核状态同步可用。
  - 验收：cnb 构建全绿；真机 VPN 可启停并通过内核代理流量。

## Completed

- Phase 1：模板初始化、文档、设计系统、五 Tab 导航、cnb 流水线；`cnb-1uc-1k8veijb2` 构建通过。
- 产品与包名改为 hopLink（`cool.swise.hoplink`）；依赖升级到最新稳定组合（AGP 9.5.3 / Gradle 9.9.3 / Kotlin 2.5.0 / Hilt 2.61 / compileSdk 37.2）。
- Phase 2 Go 桥接 `core/`：`StartTun`、`StopTun`、`StartController`、`ReloadConfig`、`ValidateConfig`、`SetMode`、`SubscribeLogs`、`Version`、`Shutdown`；socket 通过 `dialer.DefaultSocketHook` 调用 VpnService.protect。
- cnb 流水线新增：安装 Go 1.27.4、gomobile 构建 AAR（arm64-v8a/armeabi-v7a，`netgo,with_gvisor` 标签）、Gradle 构建与 APK 收集。
- Kotlin 侧：VpnService + 前台服务通知、TUN fd 交接、External Controller 客户端（HTTP）、配置运行时生成、首页真实内核状态。
- Phase 3：代理页策略组折叠、节点切换、单组/全部测速、搜索、地区筛选、延迟排序；首页多策略组摘要；`RegionsTest` 覆盖地区识别。
- Phase 4：URL/本地文件导入、多配置列表与切换（运行中带确认）、重命名、删除、校验、订阅手动更新、WorkManager 每 6 小时自动更新；更新失败不覆盖原文件并记录错误。
- 按审阅修复：订阅流式限长下载、配置索引原子写与进程内锁、内核拒绝更新时回滚 `.bak`、校验使用独立 runtime 文件、自动更新后共享刷新信号。
- 构建 `cnb-8fq-1k8vm8rpd`（commit `b69fcc4`）全绿：core AAR、`compileDebugKotlin`、`testDebugUnitTest`、`assembleDebug` 均成功。
- 按 Phase 2 审阅修复：VpnService 的 `BIND_VPN_SERVICE` 声明与 intent-filter、回环明文网络安全配置、请求响应关闭、启动/停止竞态、控制器就绪检查、轮询堆叠、连接端口类型。
- 构建 `cnb-68b-1k8vjqt5m`（commit `1c0d9ab`）全绿：core AAR、`compileDebugKotlin`、`testDebugUnitTest`、`assembleDebug` 均成功，APK 157MB。
- 内核 home 指向 app 私有 runtime 目录，节点选择缓存与 Geo 数据可写入。

## Pending

- 真机验证 VPN 授权、启停、TUN 流量、策略组切换、测速与订阅导入。
- 验证通过后进入 Phase 5（连接与日志）。

## Key files and uncommitted changes

- `core/core.go`、`core/build.sh`、`core/go.mod`：内核桥接与 gomobile 构建。
- `app/src/main/java/cool/swise/hoplink/service/ProxyVpnService.kt`：VpnService 与 TUN。
- `app/src/main/java/cool/swise/hoplink/mihomo/`：内核控制、API 客户端、配置管理。
- `app/src/main/java/cool/swise/hoplink/data/repository/ProxyRepository.kt`：状态聚合。
- 工作区无未提交变更。

## Verification log

- 本机无 JDK/Android SDK；按全局规则不在本机构建。
- cnb `cnb-n7f-1k8vhvfem`（commit `3b5747a`）：core AAR 与 Gradle 全链路 BUILD SUCCESSFUL。
- 构建产物：`artifacts/hoplink-debug.apk` 157MB，core AAR 50MB（arm64-v8a/armeabi-v7a，已剥离符号）。
- 依赖版本经 Maven/Google 仓库 POM 校验；Gradle wrapper jar SHA-256 与官方 9.9.3 校验值一致。
- 未执行真机测试；VPN 启停与流量仍需在设备上验证。

## Blockers and risks

- 真机验证需要可安装 APK 的 Android 设备与可用的 mihomo 配置。
- sing-tun 的 Android 包管理器在无应用分流配置时的行为需在真机确认。
- 设置页的 DNS、应用分流等开关尚未接入（Phase 6）。

## Next step (handoff)

- 下载并安装 `hoplink-debug.apk`，验证 VPN、策略组、测速与订阅导入；随后进入 Phase 5（连接与日志）。
