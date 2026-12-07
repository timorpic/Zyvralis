# TASK.md — 当前任务与交接

## Current task

- **Task**: 配置页支持编辑 URL 订阅地址与独立 Age 私钥；「Meta 特性」页改为折叠分组，长文本移入弹窗。
- **Status**: `DONE`。已发布 `v2026.12.74`，Actions 全绿。
- **Git branch**: `main`。
- **Goal and acceptance criteria**:
  - URL 订阅的菜单新增「编辑订阅」，可修改地址并立即重新下载；下载或校验失败时地址、密钥与内容一并回滚。
  - URL 导入与编辑订阅时可填写 Age 私钥；留空沿用设置页的全局密钥。导入校验、覆写合并、运行时与内核启动均使用该订阅的密钥。
  - 订阅卡显示使用独立 Age 私钥的标记；备份/恢复保留独立私钥。
  - 单元测试覆盖备份中的独立密钥往返。
  - 「Meta 特性」页按分组折叠，默认只展开「连接优化」；DNS 与流量嗅探内部再分子组。
  - 端口字段改为紧凑行；列表/策略类长文本改为摘要行 + 全屏弹窗编辑；Age 私钥/公钥改为「查看」弹窗，内容可横向拖动。
  - 控制器 CORS 字段移到控制器 TLS 卡片。

## Completed

- 发布 `v2026.12.74`：`https://github.com/timorpic/hopLink/releases/tag/v2026.12.74`；附件 `hoplink-arm64-v8a.apk`（49,526,834 字节）、`hoplink-armeabi-v7a.apk`（49,884,068 字节）。Actions `47797303668` 全绿。
- 首页「更多」菜单改为 20dp 圆角、细边与阴影，菜单项改为正文字号并贴近按钮。
- 发布 `v2026.12.73`：`https://github.com/timorpic/hopLink/releases/tag/v2026.12.73`；附件 `hoplink-arm64-v8a.apk`（49,525,730 字节）、`hoplink-armeabi-v7a.apk`（49,882,912 字节）。Actions `47792341948` 全绿。
- 首页连接开关移到顶栏，改为「启动/停止」和「更多」两个玻璃胶囊；更多菜单向下弹出刷新与规则，品牌胶囊保留。
- 连接页「应用 / 规则 / 代理 / 排序」改为单行，窄屏横向滚动。
- 发布 `v2026.12.72`：`https://github.com/timorpic/hopLink/releases/tag/v2026.12.72`；附件 `hoplink-arm64-v8a.apk`（49,524,974 字节）、`hoplink-armeabi-v7a.apk`（49,882,228 字节）。Actions `47778543055` 全绿。
- 修复订阅取消下载时的密钥/内容错配、剪贴板导入忽略 Age 私钥、全局密钥覆盖活动配置密钥、英文“关闭”按钮误译；订阅地址与密钥改为下载校验通过后落盘。
- 发布 `v2026.12.71`：`https://github.com/timorpic/hopLink/releases/tag/v2026.12.71`；附件 `hoplink-arm64-v8a.apk`（49,524,358 字节）、`hoplink-armeabi-v7a.apk`（49,881,544 字节）。Actions `47774120398` 全绿。
- 完成配置页订阅地址编辑与独立 Age 私钥；「Meta 特性」页折叠分组、子分组、长文本弹窗与 Age 密钥横向查看。
- 发布 `v2026.12.70`：`https://github.com/timorpic/hopLink/releases/tag/v2026.12.70`；附件 `hoplink-arm64-v8a.apk`（49,490,218 字节）、`hoplink-armeabi-v7a.apk`（49,847,452 字节）。Actions `47744369996` 全绿（build 15m49s）。
- 完成「Meta 特性」图形界面：连接优化、嗅探、端口与入站、DNS、Hosts；只写入改动字段，运行时的 `dns.enable` 与 `find-process-mode` 仅在覆写显式设置时改变。
- 新增 Age 密钥生成/保存/公钥派生与 age 加密配置解密；ASN 数据库导入；控制器 TLS 证书/私钥导入、配对校验、CORS 透传。
- 后台构建 `v2026.12.69`：Actions `47738402525` 全绿（build 19m3s，单元测试、release APK 与 Release 发布通过）。
- 发布 `v2026.12.68`：`https://github.com/timorpic/hopLink/releases/tag/v2026.12.68`；附件 `hoplink-arm64-v8a.apk`（49,450,778 字节）、`hoplink-armeabi-v7a.apk`（49,808,136 字节）。Actions `47731603273` 全绿。
- 完成 CMFA 对齐（订阅信息、覆写增补、规则启停、控制器/端口、快捷磁贴、系统应用分流、TV 与繁體中文）；`minSdk` 36。
- 发布 `v2026.12.67`：`https://github.com/timorpic/hopLink/releases/tag/v2026.12.67`；附件 `hoplink-arm64-v8a.apk`（49,444,490 字节）、`hoplink-armeabi-v7a.apk`（49,801,852 字节）。Actions `47673600782` 全绿。
- 首页改为头部固定、内容独立滚动，移除头部遮罩，消除 logo 与右侧按钮下方的横向硬边。
- 发布 `v2026.12.66`：`https://github.com/timorpic/hopLink/releases/tag/v2026.12.66`；附件 `hoplink-arm64-v8a.apk`（49,444,518 字节）、`hoplink-armeabi-v7a.apk`（49,801,860 字节）。Actions `47671015252` 全绿。
- 修复状态栏与首页内容断层、覆写保存移到右上角且仅有改动时出现、覆写/DNS 保存移出主线程避免 ANR；恢复 dex 压缩，APK 从 v63 的 88,086,390 字节降至 49,444,518 字节。
- `v2026.12.63` 已发布但包含断层与未压缩 dex；`v2026.12.64`、`v2026.12.65` 构建已取消，未发布。
- 发布 `v2026.12.62`：`https://github.com/timorpic/hopLink/releases/tag/v2026.12.62`；附件 `hoplink-arm64-v8a.apk`（49,469,378 字节）、`hoplink-armeabi-v7a.apk`（49,827,188 字节）。Actions `47652341468` 全绿。
- 移除 haze 依赖与底栏背景模糊；清单关闭 `enableOnBackInvokedCallback`，避免系统用旧页面快照做返回预览。
- 发布 `v2026.12.61`：`https://github.com/timorpic/hopLink/releases/tag/v2026.12.61`；附件 `hoplink-arm64-v8a.apk`（49,707,815 字节）、`hoplink-armeabi-v7a.apk`（50,065,625 字节）。Actions `47646428861` 全绿。
- 合并 `/providers/proxies` 的节点用于延迟解析，修复提供者节点测速后仍显示“—”。
- 发布 `v2026.12.60`：`https://github.com/timorpic/hopLink/releases/tag/v2026.12.60`；附件 `hoplink-arm64-v8a.apk`（49,707,563 字节）、`hoplink-armeabi-v7a.apk`（50,065,357 字节）。Actions `47641474767` 全绿。
- 设置页按分类拆分：入口外观/连接/订阅/内核与工具四张卡；外观、启动与网络、DNS、内核、高级各拆成 2–3 张。
- 新增 `SearchField`（44dp 胶囊），代理与连接页替换原 56dp 输入框；测速超时 30s；页面瞬时切换、haze 不保留旧帧；三击 logo 进日志。
- 发布 `v2026.12.55`：`https://github.com/timorpic/hopLink/releases/tag/v2026.12.55`；附件 `hoplink-arm64-v8a.apk`（49,705,883 字节）、`hoplink-armeabi-v7a.apk`（50,063,689 字节）。Actions `47635778381` 全绿。
- 首页会话时长 96sp → 48sp；全站行距统一 12dp、面板间距 14dp；测速地址改为 `http://cp.cloudflare.com/generate_204`；取消订阅更新不再持久化 `CancellationException`；深色主按钮文字改为墨色。
- 发布 `v2026.12.54`：`https://github.com/timorpic/hopLink/releases/tag/v2026.12.54`；附件 `hoplink-arm64-v8a.apk`（49,705,711 字节）、`hoplink-armeabi-v7a.apk`（50,063,509 字节）。Actions `47632152192` 全绿。
- 底栏接入 haze 2.2.0 背景模糊；玻璃背景限定在胶囊内；mist 渐变终点修正；所有卡片统一 `GlassSurface` 与 26dp 圆角。
- 新增 `NativeFilterChip`（28dp、13sp、单行），筛选行改为 `FlowRow` 自动换行；设置/配置等行级文字统一 15sp。
- CI 只构建并发布 arm64/armv7 正式包，不再生成 Debug APK。
- 发布 `v2026.12.52`：`https://github.com/timorpic/hopLink/releases/tag/v2026.12.52`；附件 `hoplink-arm64-v8a.apk`（49,467,238 字节）、`hoplink-armeabi-v7a.apk`（49,825,036 字节）、`hoplink-debug.apk`（87,764,113 字节）。Actions `47626406751` 全绿。
- 底栏后增加 120dp 画布渐隐，白色列表卡不再从半透明底栏下透出；底栏底部间距 20dp → 8dp。
- 发布 `v2026.12.50`：`https://github.com/timorpic/hopLink/releases/tag/v2026.12.50`；附件 `hoplink-arm64-v8a.apk`（49,467,046 字节）、`hoplink-armeabi-v7a.apk`（49,824,860 字节）、`hoplink-debug.apk`（87,763,793 字节）。Actions `47622027286` 全绿。
- 新增 `nativeShadow`：用 `clipOutPath` 把模糊阴影裁到形状外侧，解决半透明玻璃面板内部阴影透出形成的白色块；恢复半透明玻璃填充。
- CI 去掉 artifact 上传（存储配额已满），APK 直接发布到 Release；内核 AAR 每次构建编译。
- 发布 `v2026.12.47`：`https://github.com/timorpic/hopLink/releases/tag/v2026.12.47`；附件 `hoplink-arm64-v8a.apk`（49,465,326 字节）、`hoplink-armeabi-v7a.apk`（49,823,112 字节）、`hoplink-debug.apk`（87,761,077 字节）。Actions `47618017514` 全绿。
- 按 Native 重构：`NativeTokens` 统一 Token、全屏 mist/glow 氛围、半透明玻璃面板、62dp 胶囊底栏（well 选中 pill + 10pt 标签）、首页 Hero 数字与 glow 主按钮；旧架构文档移至 `docs/architecture.md`。
- CI 去掉 artifact 上传（配额已满），APK 直接发布到 Release；内核 AAR 每次构建编译。
- 发布 `v2026.12.44`：`https://github.com/timorpic/hopLink/releases/tag/v2026.12.44`；附件 `hoplink-arm64-v8a.apk`（49,464,322 字节）、`hoplink-armeabi-v7a.apk`（49,822,464 字节）、`hoplink-debug.apk`（87,761,005 字节）。Actions `47550626376` 全绿，内核 AAR 复用生效。
- 底栏改为纯图标，选中项为滑动的胶囊玻璃高亮；活动卡片柱状图降至 48dp、上下间距降至 8dp。
- 发布 `v2026.12.43`：`https://github.com/timorpic/hopLink/releases/tag/v2026.12.43`；附件 `hoplink-arm64-v8a.apk`（49,464,710 字节）、`hoplink-armeabi-v7a.apk`（49,822,852 字节）、`hoplink-debug.apk`（87,761,845 字节）。Actions `47545011393` 全绿，内核 AAR 复用生效。
- 修复设置页窄屏条目直接放在 `BoxWithConstraints` 中导致六行重叠的问题；卡片改为不透明填充，消除半透明填充叠阴影造成的灰白分层。
- 发布 `v2026.12.42`：`https://github.com/timorpic/hopLink/releases/tag/v2026.12.42`；附件 `hoplink-arm64-v8a.apk`（49,465,258 字节）、`hoplink-armeabi-v7a.apk`（49,823,400 字节）、`hoplink-debug.apk`（87,761,921 字节）。Actions `47543082831` 全绿，内核 AAR 复用后跳过编译。
- 修复卡片顶部高光用 `fillMaxWidth` 子节点撑宽 `GlassSurface`、导致顶部胶囊全宽并遮住 logo 的问题；高光改为 `drawBehind` 绘制。
- 大屏 ≥600dp 时首页卡片与设置入口改为双栏（`AdaptiveTwoColumn`）；内核 AAR 改为按源码哈希的 artifact 跨 tag 复用。
- 发布 `v2026.12.38`：`https://github.com/timorpic/hopLink/releases/tag/v2026.12.38`；附件 `hoplink-arm64-v8a.apk`（36,099,245 字节）、`hoplink-armeabi-v7a.apk`（36,457,067 字节）、`hoplink-debug.apk`（87,743,825 字节）。Actions `47533360599` 全绿。
- Release 开启 R8 并保留 gomobile 桥接与回调实现；内核 `libgojni.so` 在 APK 内压缩（70MB → 约 23MB），arm64 包从约 94MB 降到 36MB。
- CI 缓存内核 AAR（按 `core` 源码与 Go/NDK 版本）、Gradle 依赖与构建缓存；单测与 Debug 打包合并为一次 Gradle 调用。
- 设置 → 内核新增 hopLink 版本；发布说明改为简短摘要；历史 30 个 Release 与 36 个 tag 已删除。
- 发布 `v2026.12.34`：`https://github.com/timorpic/hopLink/releases/tag/v2026.12.34`；附件 `hoplink-arm64-v8a.apk`（98,382,554 字节）、`hoplink-armeabi-v7a.apk`（93,683,560 字节）、`hoplink-debug.apk`（175,389,113 字节）。tag 构建 `47521601044` 全绿。
- 底栏移出 `Scaffold.bottomBar`，作为根 `Box` 中的覆盖层；各页面滚动内容增加 `Dimens.FloatingBarContentPadding`（96dp），最后一项可滚到浮层上方。
- 移除底栏与首页顶部胶囊的阴影、选中 Tab 背景块，改为 1dp 中性细线 + 图标/文字变色，消除菜单栏矩形遮罩。
- 首页 logo 的白色背景处理为透明（RGBA），自适应启动图标仍保留白色背景层并收进 108dp 安全区。

- 内核从 Alpha `87e08489b701`（2026-11-27）升级到 `8800161758a6`（2026-12-04），`go.mod` 伪版本 `v1.19.35-0.20261204235112-8800161758a6`；包含 Hysteria 分片重置、XHTTP HTTP/2 接收窗口、WebSocket 升级校验、DNS 连接重置清理、sniffer 空连接缓存与 TUIC ECH 修复。
- 发布 `v2026.12.33`：`https://github.com/timorpic/hopLink/releases/tag/v2026.12.33`；附件 `hoplink-arm64-v8a.apk`（98,455,998 字节）、`hoplink-armeabi-v7a.apk`（93,757,004 字节）、`hoplink-debug.apk`（175,378,453 字节）。tag 构建 `47518281535` 全绿。
- 修复卡片/悬浮底栏/顶部胶囊的白色矩形遮罩：移除半透明填充与高光层，改为不透明面 + 白色细边 + 柔和阴影。
- 自适应启动图标内容收进 108dp 安全区；首页 logo 去掉圆角裁剪，完整显示。
- 底栏去掉青色外描边；选中 Tab 改为 36dp 圆形高亮；首页右上角操作收进圆形按钮，展开为圆角胶囊。
- CI 改为只在推送 `v*` 发布标签时构建与发布 Release；`main` 推送不再触发构建，移除 `workflow_dispatch`。
- 发布 `v2026.12.32`：`https://github.com/timorpic/hopLink/releases/tag/v2026.12.32`；附件 `hoplink-arm64-v8a.apk`（98,453,438 字节）、`hoplink-armeabi-v7a.apk`（93,754,268 字节）、`hoplink-debug.apk`（175,378,453 字节）。tag 构建 `47516415171` 全绿。
- 全站卡片曾改为半透明玻璃面（`GlassCard`），因部分 ROM 渲染出矩形遮罩，`v2026.12.32` 已改为不透明面。
- 浅色页面背景改为中性近白 `#F7F8F7`，青色仅保留为强调与链接色。
- 首页右上角操作默认收起为“更多”，点击后设置、日志、规则、刷新向左展开，选择后自动收起。
- 悬浮底栏改用按压缩放反馈并移除灰色波纹；选中胶囊继续软弹簧滑动。
- 状态栏/导航栏图标在主题变化、`onResume` 与窗口获得焦点时重新应用，并兼容旧版系统栏标志。
- 启动图标与首页 logo 使用紫粉星环飞鸟：512×512、四角纯白，适配自适应图标与圆形/圆角遮罩。
- 发布 `v2026.12.31`：`https://github.com/timorpic/hopLink/releases/tag/v2026.12.31`；附件 `hoplink-arm64-v8a.apk`（98,452,986 字节）、`hoplink-armeabi-v7a.apk`（93,753,816 字节）、`hoplink-debug.apk`（175,377,895 字节）。tag 构建 `47511415126` 全绿。
- 状态栏/导航栏图标改为跟随应用内主题，修复浅色主题搭配深色系统时白色图标叠在浅色背景上的问题。
- 浅色主题切换为 Flexoki Cyan（背景 `#DDF1E4`、强调 `#24837B`、链接 `#0090D4`），深色主题切换为 Flexoki Black（背景 `#100F0F`、卡片 `#1C181A`、强调 `#FF5CAA`）；移除 Baby Blue，`DesignTokenTest` 校验两套色阶。
- 底栏改为悬浮圆角栏（28dp 圆角、12dp 阴影、滑动选中胶囊），页面转场加入轻微缩放；`FloatingNavigationBar` 在二级页面保留最后所属 Tab。
- 发布 `v2026.12.30`：`https://github.com/timorpic/hopLink/releases/tag/v2026.12.30`；附件 `hoplink-arm64-v8a.apk`（98,304,514 字节）、`hoplink-armeabi-v7a.apk`（93,605,344 字节）、`hoplink-debug.apk`（175,210,852 字节）。tag 构建 `47502503314` 全绿。
- 架构治理批次 1：抽出 `:design`；Actions `47482700738` 全绿（17m24s，单测、Debug/Release APK）。
- 架构治理批次 2：抽出 `:common`（i18n、格式化、隧道常量）。
- 架构治理批次 3：拆分 `:core`/`:service`/`:data`；内核 AAR 改由 `core/libs` 产出并被 `:core` 消费；服务声明与通知图标归 `:service`。
- 架构治理批次 4：`MihomoApiClient` 自解析控制器端点；`SettingsStore.snapshot` 成为设置唯一聚合源；`RuntimeConfigFactory` 统一运行配置；设置页直连存储；颜色与时间格式化收敛；`ArchitectureTest` 强制 Token 与格式化约束。
- 策略组职责拆出为 `ProxyGroupRepository`，隧道仓库只负责启停、快照与会话。
- 修复导入 GeoIP `.dat` 时写入错误文件名、且未清理 `GeoIP.dat` 导致新库不生效的问题。
- 架构文档与 ADR：`docs/adr/0001-module-boundaries.md`、`docs/adr/0002-canonical-sources.md`；DESIGN/MEMORY/README 同步。
- 独立复审修复：导入的 GeoIP 库不再被启动时的内置库回填覆盖（新增 `GeoDataInstallerTest`）；配置校验与档案读取移出主线程；架构测试覆盖 `:design` 与 `DateFormat` API。
- 全分支验证：Actions `47487835026` 全绿（commit `9bf9a54`，19m06s）。
- 合并到 `main` 并发布 `v2026.12.29`：`https://github.com/timorpic/hopLink/releases/tag/v2026.12.29`；附件 `hoplink-arm64-v8a.apk`（98,304,514 字节）、`hoplink-armeabi-v7a.apk`（93,605,344 字节）、`hoplink-debug.apk`（175,194,472 字节）。tag 构建 `47493847515` 的编译、测试与 APK 打包全绿。


- Phase 1：模板初始化、文档、设计系统、五 Tab 导航、cnb 流水线；`cnb-1uc-1k8veijb2` 构建通过。
- 产品与包名改为 hopLink（`cool.swise.hoplink`）；依赖升级到最新稳定组合（AGP 9.5.3 / Gradle 9.9.3 / Kotlin 2.5.0 / Hilt 2.61 / compileSdk 37.2）。
- Phase 2 Go 桥接 `core/`：`StartTun`、`StopTun`、`StartController`、`ReloadConfig`、`ValidateConfig`、`SetMode`、`SubscribeLogs`、`Version`、`Shutdown`；socket 通过 `dialer.DefaultSocketHook` 调用 VpnService.protect。
- cnb 流水线新增：安装 Go 1.27.4、gomobile 构建 AAR（arm64-v8a/armeabi-v7a，`netgo,with_gvisor` 标签）、Gradle 构建与 APK 收集。
- Kotlin 侧：VpnService + 前台服务通知、TUN fd 交接、External Controller 客户端（HTTP）、配置运行时生成、首页真实内核状态。
- Phase 3：代理页策略组折叠、节点切换、单组/全部测速、搜索、地区筛选、延迟排序；首页多策略组摘要；`RegionsTest` 覆盖地区识别。
- Phase 4：URL/本地文件导入、多配置列表与切换（运行中带确认）、重命名、删除、校验、订阅手动更新、WorkManager 每 6 小时自动更新；更新失败不覆盖原文件并记录错误。
- 按审阅修复：订阅流式限长下载、配置索引原子写与进程内锁、内核拒绝更新时回滚 `.bak`、校验使用独立 runtime 文件、自动更新后共享刷新信号。
- 构建 `cnb-8fq-1k8vm8rpd`（commit `b69fcc4`）全绿：core AAR、`compileDebugKotlin`、`testDebugUnitTest`、`assembleDebug` 均成功。
- Phase 5：连接页 1 秒轮询 `/connections`，支持搜索、按应用/规则/代理筛选、详情、关闭单条与全部；日志页通过 `/logs` WebSocket 实时接收内核日志，支持等级、搜索、清空、复制、导出。
- 构建 `cnb-vn6-1k8vn687v`（commit `7818631`）全绿。
- 按 Phase 2 审阅修复：VpnService 的 `BIND_VPN_SERVICE` 声明与 intent-filter、回环明文网络安全配置、请求响应关闭、启动/停止竞态、控制器就绪检查、轮询堆叠、连接端口类型。
- 构建 `cnb-68b-1k8vjqt5m`（commit `1c0d9ab`）全绿：core AAR、`compileDebugKotlin`、`testDebugUnitTest`、`assembleDebug` 均成功，APK 157MB。
- 内核 home 指向 app 私有 runtime 目录，节点选择缓存与 Geo 数据可写入。
- Phase 6：规则页读取 `/rules`，支持搜索与类型筛选；设置页接入主题（跟随系统/浅色/深色）、开机自启（BootReceiver + VPN 授权检查）、允许局域网、IPv6、应用分流（仅代理/绕过所选应用）、内核版本与日志级别、重启内核、GeoIP/GeoSite 更新、Fake-IP/DNS 缓存清理、配置备份导出与恢复。
- Phase 6：YAML 编辑器支持行号、语法高亮、查找匹配计数、缩进、YAML 与内核双层校验、保存前备份与恢复上次备份；保存后若运行中的内核拒绝新配置则自动回滚。
- Phase 6：DNS 设置以当前配置的 `dns` 段为源，在设置页展示解析模式与服务器，修改通过 YAML 编辑器完成；内核更新随应用版本发布。
- 构建 `cnb-1b1-1k8vp8d83`（commit `f4a6178`）全绿：core AAR、`compileDebugKotlin`、`testDebugUnitTest`、`assembleDebug` 与 APK 收集均成功。
- Phase 7：首页轮询、连接页轮询与日志 WebSocket 改为随页面生命周期启停；导航层统一处理键盘与系统栏内边距，内容区在大屏上限宽 720dp 居中。
- Phase 7：YAML 编辑器对超过 20 万字符的配置关闭语法着色，仅保留查找高亮，避免大订阅输入卡顿。
- Phase 7：新增 `docs/testing.md` 真机测试清单（VPN、流量/DNS、代理/配置、规则/设置、编辑器、性能）。
- Phase 7 审阅修复：首页恢复时无条件启动轮询并由循环在断开时退出；键盘弹出时底部导航栏不再叠加导航栏内边距；超过 2000 行时隐藏编辑器行号。
- 构建 `cnb-hje-1k8vqsv8h`（commit `0507738`）全绿。
- 构建 `cnb-1q8-1k8vre0tm`（commit `db1733b`）全绿。
- Phase 7 交付补齐：连接列表解析应用包名并显示应用图标（无法解析时字母占位）；YAML 编辑器支持查找上/下一处并滚动定位、多行缩进；只读 API 请求网络错误重试一次；备份编解码与 YAML 校验抽为可测试函数。
- Phase 7 测试补齐：新增 YAML 校验、备份编解码、编辑器缩进、连接筛选、格式化、订阅地址 6 个测试类。
- Phase 7 交付补齐审阅修复：运行配置开启 `find-process-mode: always`；连接应用映射移入 IO 线程并按进程名缓存；修正反向多行缩进偏移；恢复备份后重算查找状态；应用图标异步加载；查找滚动改用文本布局行坐标。
- Phase 7 多语言：设置页新增语言（跟随系统/简体中文/English）；全部界面、错误文案、通知与地区标签通过中文源键翻译为英文；语言状态使用 Compose 快照状态，切换时就地重组、导航栈保留；服务在开机时恢复语言并在切换后刷新通知。
- 多语言审阅修复：内置配置名改为渲染时翻译（`Profile.builtin`）；未知应用与连接应用名在 UI 层翻译；补齐缺失的删除提示翻译；启动读取语言失败时回退系统语言；移除未使用的通知资源字符串。
- 构建 `cnb-eh1-1k8vuv15s`（commit `53589be`）全绿：多语言首版编译、测试与 APK 构建通过。
- 构建 `cnb-qob-1k8vvk0nb`（commit `a610d87`）全绿：审阅修复后全链路通过。
- 仓库迁移到 GitHub（`https://github.com/timorpic/hopLink`，私有），代码、标签与构建流水线迁至 GitHub Actions；cnb 仓库已不可访问。
- GitHub Actions 流水线：JDK 17、Go 1.27.4、Android SDK 37.2 与 NDK 28，gomobile 构建 AAR，运行单元测试与 `assembleDebug`，上传 `hoplink-debug.apk` artifact；推送 `v*` 标签时创建 GitHub Release 并附加 APK。
- Release `v2026.12.1` 已发布：`https://github.com/timorpic/hopLink/releases/tag/v2026.12.1`，附件 `hoplink-debug.apk`（164,776,411 字节）。
- Actions 运行 `47300918558`（tag，17m24s）与 `47303603407`（main，13m16s）均成功。

- 构建 `cnb-a2u-1k8vt0738`（commit `8745041`）全绿：新增 6 个测试类全部通过。
- 构建 `cnb-l1h-1k8vtqct7`（commit `4c1bd9c`）全绿：审阅修复后测试与 APK 构建通过。

- 功能对齐 CMFA（进行中）：批次 1 完成 TUN 栈、旁路私有网络、DNS 劫持、允许绕过 VPN（Release `v2026.12.7`，Actions `47330969201` 全绿）。
- 功能对齐 CMFA 批次 2：每配置 YAML 覆写（合并、校验、保存回滚）、创建副本、剪贴板导入、备份包含覆写；Release `v2026.12.8`，Actions `47333965902` 全绿。
- 功能对齐 CMFA 批次 3：`clash://`/`clashmeta://`/`hoplink://` 安装链接、START/STOP/TOGGLE 外部控制、VPN 授权结果续接；Release `v2026.12.9`，Actions `47336147869` 全绿。
- 功能对齐 CMFA 批次 4：订阅自动更新周期（关闭/3/6/12/24 小时，WorkManager 周期任务随设置重建）、设置页拆分入口与分区页；Release `v2026.12.10`，Actions `47340709983` 全绿。
- 功能对齐 CMFA 批次 5：代理与规则提供者页、系统代理；Release `v2026.12.11`，Actions `47343013055` 全绿。
- 功能对齐 CMFA 批次 6：动态通知（通知显示本次会话上下行总量，5 秒刷新，可关闭）；Release `v2026.12.12`，Actions `47345374266` 全绿。
- 功能对齐 CMFA 批次 7：桌面快捷方式、帮助入口、GeoIP/GeoSite 文件导入；Release `v2026.12.13`，Actions `47349585656` 全绿。
- 首页实时上下行速率（每秒采样累计总量差分，1 秒刷新；全量快照每 3 秒）、电源按钮缩小；快照补齐会话累计量与开始时间，恢复上次会话记录；Release `v2026.12.14`，Actions `47353272951` 全绿。
- 真机闪退修复：release 关闭 R8；日志 WebSocket 改用 http 升级；日志流异常自动重连；补 `go.**` JNI keep；ColorOS 风格动效。Release `v2026.12.19`，Actions `47380770476` 全绿。
- 首页精简、历史 Intent 防重放、cmfa 内核注入 Android 系统 DNS（`host:53`）、移除强制 bind-address、模式切换移至设置→内核。Release `v2026.12.20`。
- 首页按 Surge 6 重做（状态卡+右侧开关、活动卡 60 秒柱状图、网络卡、内核卡）、应用名 UID 解析、日志随连接后台采集、清除 interface-name/routing-mark、升级 mihomo Alpha（Tailscale SystemPacketListener 修复）、连接端口按字符串解析。Release `v2026.12.23`，Actions `47474460611` 全绿。
- 内核改用 cgo 解析器（与 CMFA 构建一致，修复 Tailscale 控制面解析）；Release `v2026.12.24`，Actions `47477898523` 全绿（arm64 98,295,734 字节）。界面维持自有设计，未采用 CMFA 布局。
- 安装包体积：按 ABI 拆分，`hoplink-arm64-v8a.apk` 98,130,614 字节、`hoplink-armeabi-v7a.apk` 93,441,300 字节；gobind 类迁移到 `cool.swise.hoplink.bridge.core` 命名空间；`hoplink-arm64-v8a.apk` 84,376,717 字节、`hoplink-armeabi-v7a.apk` 79,687,403 字节；Release `v2026.12.16`，Actions `47366323696` 全绿（`v2026.12.15` 因 gobind 导入路径少一层构建失败，未发布）。
- Tailscale 节点兼容性核查：内核 mihomo v1.19.34 在 `netgo,with_gvisor,cmfa` 标签下已编入 Tailscale outbound（`adapter/parser.go` 注册 `type: tailscale`，构造阶段不联网），代理页按内核返回类型通用渲染，无需改动产品代码；真机用例见 `docs/testing.md`。限制：缺 `auth-key` 需交互登录、默认 `state-dir` 在多节点/多配置间共享、无 `exit-node` 时公网测速超时、状态目录不参与备份。

## Pending

- 真机回归（含本次 UI 改版）：VPN 启停、策略组、订阅、连接列表与应用图标、日志、应用分流、开机自启，以及浅色/深色主题与悬浮底栏（按 `docs/testing.md` 执行并填写记录）。
- Tailscale 真机验收：按 `docs/testing.md` 的 Tailscale 节点用例执行。

## Key files and uncommitted changes

- `settings.gradle.kts`、`app|data|service|core|common|design/build.gradle.kts`：模块与依赖边界。
- `core/core.go`、`core/build.sh`、`core/go.mod`、`core/src/main/java/.../mihomo/`：内核桥接、gomobile 构建、控制器与配置。
- `service/src/main/java/.../ProxyVpnService.kt`：VpnService 与 TUN。
- `data/src/main/java/.../repository/`：隧道、策略组、配置、连接、日志、规则、设置仓库与 `RuntimeConfigFactory`。
- `app/src/main/java/.../ui/`、`di/`、`receiver/`：页面、Hilt 组合根与开机自启。
- `common/src/main/java/...`、`design/src/main/java/...`：共享文案/格式化与设计 Token。
- `docs/adr/`：模块边界与单一来源决策记录。
- 真机反馈：含 GEOIP 规则的订阅首次启动失败，内核解析配置时下载 MMDB 被中断。
- 修复：随 APK 内置 `geoip.metadb`、`geosite.dat`、`geoip.dat` 并复制到内核 home；解析前安装 socket protect 钩子；版本 2026.12.2。
- 真机反馈：TUN 启动读取 `/data/system/packages.xml` 权限不足。
- 修复：内核改用 `cmfa` 构建标签（跳过 Android 包列表），并在启动控制器时关闭 embed 模式；版本 2026.12.3，Release `https://github.com/timorpic/hopLink/releases/tag/v2026.12.3` 已发布（`hoplink-debug.apk`，174,698,806 字节）。
- Actions 运行 `47312138846`（tag `v2026.12.3`）成功。
- 真机反馈：暗色模式选中配置卡使用固定浅蓝底、文字为浅色，几乎不可读。
- 修复：配置卡改用 `primaryContainer/onPrimaryContainer`；首页按钮、导入按钮、地区筛选、类型徽章、应用占位图标与编辑器高亮统一使用主题色；新增暗色语义色 `warningColor`/`successColor`；版本 2026.12.4。
- 首页按 Surge 6.0 调整：连接状态 → 出站模式 → 会话统计 → 当前配置 → 策略组 → 快捷操作 → 内核；新增会话卡（开始时间、时长、上下行总量，断开后保留上次会话），不展示实时速率/曲线；版本 2026.12.5。
- Release `v2026.12.5` 已发布：`https://github.com/timorpic/hopLink/releases/tag/v2026.12.5`，附件 `hoplink-debug.apk`（174,715,190 字节）。
- Actions 运行 `47315562127`（tag，9m22s）与 `47315541120`（main，8m41s）均成功。
- Release `v2026.12.2` 已发布：`https://github.com/timorpic/hopLink/releases/tag/v2026.12.2`，附件 `hoplink-debug.apk`（174,829,878 字节）。
- Actions 运行 `47307696458`（tag，9m0s）与 `47307686772`（main，7m38s）均成功。
- 版本 2026.12.6：Release 构建启用正式签名（PKCS#12 密钥由仓库 Secrets 注入，Gradle 读取 `ANDROID_KEYSTORE_*` 环境变量）；流水线同时构建 debug 与 release，Release 页附带 `hoplink-release.apk`。
- 版本 2026.12.6：配置导入（URL/文件）与切换统一经 mihomo `ValidateConfig` 解析校验，规则、策略组与代理引用错误在导入时即报出；校验使用独立 runtime 文件。
- 版本 2026.12.6：首页按 Surge 6 分组卡片重排（状态徽章与主开关、会话、配置、策略、内核分区）。
- Release `v2026.12.6` 已发布：`https://github.com/timorpic/hopLink/releases/tag/v2026.12.6`，附件 `hoplink-release.apk`（166,427,559 字节，正式签名）与 `hoplink-debug.apk`（174,715,186 字节）。
- Actions 运行 `47320022837`（tag `v2026.12.6`，13m9s）与 `47320011680`（main）均成功，release 构建执行 `validateSigningRelease`。

## Verification log

- 本机无 JDK/Android SDK；按全局规则不在本机构建。
- cnb `cnb-n7f-1k8vhvfem`（commit `3b5747a`）：core AAR 与 Gradle 全链路 BUILD SUCCESSFUL。
- 构建产物：`artifacts/hoplink-debug.apk` 157MB，core AAR 50MB（arm64-v8a/armeabi-v7a，已剥离符号）。
- 依赖版本经 Maven/Google 仓库 POM 校验；Gradle wrapper jar SHA-256 与官方 9.9.3 校验值一致。
- 未执行真机测试；VPN 启停与流量仍需在设备上验证。
- `cnb-1b1-1k8vp8d83`（commit `f4a6178`）：Phase 6 全链路 BUILD SUCCESSFUL。
- `cnb-hje-1k8vqsv8h`（commit `0507738`）：Phase 7 全链路 BUILD SUCCESSFUL。
- `cnb-1q8-1k8vre0tm`（commit `db1733b`）：Phase 7 审阅修复全链路 BUILD SUCCESSFUL。
- `cnb-a2u-1k8vt0738`（commit `8745041`）：交付补齐全链路 BUILD SUCCESSFUL。
- `cnb-l1h-1k8vtqct7`（commit `4c1bd9c`）：交付补齐审阅修复全链路 BUILD SUCCESSFUL。
- `cnb-eh1-1k8vuv15s`（commit `53589be`）：多语言版本全链路 BUILD SUCCESSFUL。
- `cnb-qob-1k8vvk0nb`（commit `a610d87`）：多语言审阅修复全链路 BUILD SUCCESSFUL。
- `cnb-5d0-1k901nnbl`（commit `3a0dc86`）：APK 构建与 commit 附件上传成功。
- GitHub Actions `47300918558`（tag `v2026.12.1`）：core AAR、单元测试、APK 构建与 Release 发布成功。
- GitHub Actions `47303603407`（main）：全链路成功。
- GitHub Actions `47307696458`（tag `v2026.12.2`）：Geo 数据内置与解析钩子修复，构建与 Release 发布成功。
- GitHub Actions `47307686772`（main）：Geo 修复全链路成功。
- GitHub Actions `47312138846`（tag `v2026.12.3`）：cmfa 内核修复，构建与 Release 发布成功。
- GitHub Actions `47315562127`（tag `v2026.12.5`）：配色修复与 Surge 风格首页，构建与 Release 发布成功。
- GitHub Actions `47315541120`（main）：全链路成功。
- Tailscale 兼容性静态核查（未在本机构建）：mihomo v1.19.34 源码确认 `adapter/outbound/tailscale.go` 的编译条件为 `with_gvisor && !no_tailscale`，`core/build.sh` 的标签满足；`adapter/parser.go` 接受 `type: tailscale`，构造阶段只校验参数与 `state-dir`，不联网；v2026.12.9 Actions 绿色构建已包含该实现。真机验证未执行。
- GitHub Actions `47731603273`（tag `v2026.12.68`）：单元测试、Release APK 构建与 Release 发布成功（17m04s）。
- 本次改动静态审查 4 轮（critic）：已修复折叠丢失输入、旋转丢失弹窗文本、订阅回滚错配；未在本机编译。
- GitHub Actions `47774120398`（tag `v2026.12.71`）：单元测试、Release APK 构建与 Release 发布成功。
- GitHub Actions `47777129248`（tag `v2026.12.72`）：失败，`installActiveAgeKey` 非 suspend 调用 `activeProfile()`；修复后重新打标签。
- GitHub Actions `47778543055`（tag `v2026.12.72`）：单元测试、Release APK 构建与 Release 发布成功。
- GitHub Actions `47792341948`（tag `v2026.12.73`）：单元测试、Release APK 构建与 Release 发布成功。
- GitHub Actions `47797303668`（tag `v2026.12.74`）：单元测试、Release APK 构建与 Release 发布成功。
- `ProfileBackupTest.roundTripsAllFields` 已加入独立 Age 私钥字段，需远端流水线执行。

## Blockers and risks

- 未在本机构建，改动尚未经过编译与真机验证；需走远端流水线。
- 订阅备份文件包含各订阅的 Age 私钥（明文），导出并分享备份等同于分享私钥；界面未额外提示。
- 折叠 Meta 分组会重置其内部子分组的展开状态；未保存草稿与端口/私钥输入在 Activity 重建后保留，进程被杀后不保留。
- 真机验证需要可安装 APK 的 Android 设备与可用的 mihomo 配置。
- 连接的应用名依赖内核返回的 `processPath`；无法解析时显示“未知应用”。
- 开机自启依赖此前授予的 VPN 授权；未授权时不会自动连接。
- GeoIP/GeoSite 更新需要内核联网下载，失败时返回内核错误。
- 真实背景模糊未启用：haze 会在返回动画中产生残影，已在 v2026.12.62 移除；当前玻璃为半透明模拟。
- 界面语言提供简体中文、繁體中文与 English；其他语言尚无翻译表。
- 设计清单中的真机视觉回归、可用性测试与读屏全流程尚未执行。

## Next step (handoff)

- 在 Android 13 平板安装 `hoplink-arm64-v8a.apk`，按 `docs/testing.md` 验证安装、VPN 启停、通知与快捷磁贴。
- 其余真机回归项见 `TODO.md` 的 P8-03。
