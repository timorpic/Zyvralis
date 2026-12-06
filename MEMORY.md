# MEMORY.md — 项目长期记忆

## 项目背景

- 产品：hopLink，基于 mihomo 内核的 Android 代理客户端。
- 定位：现代化、轻量化、专业的 Android 代理工具；参考 Clash for Android 的功能架构、Surge 的专业属性，界面不直接照搬。
- 用户：需要真实可用的 mihomo 客户端，而非 UI Demo。
- 关键约束：功能必须接入真实内核与 Android VpnService；禁止用假数据冒充真实功能。

## 已确认决策

- 技术栈：Kotlin + Jetpack Compose + Material 3 + MVVM + Coroutines/StateFlow + Navigation Compose + Hilt。
- 架构：6 个 Gradle 模块（`:app`、`:data`、`:service`、`:core`、`:common`、`:design`），依赖图无环：`app → design, common, core, service, data`，`data → core, common, service`，`service → core, common`，`core → common`；`design` 与 `common` 不依赖其他业务模块。Gradle 模块依赖本身就是边界约束，跨模块访问必须显式声明依赖。
- 内核集成：gomobile 编译 mihomo 为 AAR，进程内运行；VpnService 建立 TUN 后传 fd；External Controller 仅监听 `127.0.0.1`，Secret 运行时生成；`core/build.sh` 默认输出 `core/libs/hoplink-core.aar`，由 `:core` 消费，AAR 不入库。
- 单一实现：External Controller 的地址与密钥由 `MihomoApiClient` 每次请求时通过注入的 `ControllerEndpoint` provider 解析，仓库不再各自 `configure()`。
- 单一实现：`SettingsStore.snapshot: Flow<AppSettings>` 是持久化设置的唯一聚合来源，单项 Flow 由该快照派生；设置页写入直接调用 `SettingsStore`，`SettingsRepository` 只保留需要编排的行为（例如在线 patch、调度、导入导出）。
- 单一实现：运行配置 YAML 由 `RuntimeConfigFactory` 统一组装，启动、重载与校验共用。
- 单一实现：用户可见文案统一走 `:common` 的 `t()`；时间/流量格式化统一在 `common/Formatters.kt`。
- 单一实现：颜色等设计 Token 只在 `:design` 定义，`ArchitectureTest` 扫描其他模块源码，出现 `Color(0x` 即失败。
- 底部导航为覆盖式悬浮圆角栏，固定五个 Tab：首页 / 代理 / 配置 / 连接 / 设置；日志、规则、内核管理为二级页面。底栏覆盖在内容之上，滚动内容可穿到其下方。每个 Tab 为 24dp 图标 + 10sp 标签，选中态为滑动的胶囊玻璃高亮（半透明填充 + 亮边）配合图标/文字变色及轻微缩放；动效节奏遵循 ColorOS 的短促、跟手、软弹簧原则（160/240/320ms）。首页标题区固定在顶部，内容在其下方独立滚动，不再叠加遮罩。
- 首页按 Surge 6 结构展示实时速率、60 秒柱状图与累计流量（不保留历史曲线数据）。
- 大屏自适应：内容区最大宽度 720dp 居中；可用宽度 ≥600dp 时首页与设置主页为双栏（`AdaptiveTwoColumn`），其余页面保持单栏。
- 日志流按需开启：VPN 连接不自动订阅内核日志；仅日志页可见且开关打开时建立 WebSocket，离开页面或关闭开关即停止，以降低常驻耗电。
- 主题色：Native 设计系统（DESIGN.md）。浅色画布 `#F6F6F4`、玻璃白、amber 强调 `#B4791F`、glow `#F2C97A`；深色画布 `#0B0B0D`、glass `#2C2C30` 60%、amber `#E9B45C`。卡片统一由 `GlassSurface` 渲染：半透明玻璃、0.5dp 上亮下暗描边、柔和阴影。
- 编译与构建只在 CI 云原生构建（GitHub Actions）执行，本机不安装 JDK/Android SDK、不构建。CI 只在推送 `v*` 发布标签时触发；`main` 推送不构建。CI 以 artifact 按 `core` 源码哈希跨 tag 复用内核 AAR，并缓存 Gradle 依赖与构建输出。
- Release 未开启 R8；内核 `libgojni.so` 在 APK 内压缩存储；发布说明保持 3–6 条用户可见变更的简短摘要，不重复完整功能列表。
- 不提交、不推送，除非用户明确授权。
- 设计稿 `desi.png` 仅作视觉参考；其首页流量卡片与需求冲突，以需求为准。

## 关键约束

- 界面文案中文；代码标识符英文。
- 所有页面使用统一 Design Tokens，禁止散落硬编码颜色。
- 不能实现的功能明确提示，不放置无效开关。
- 配置更新失败不得覆盖原有可用配置；编辑前备份。
