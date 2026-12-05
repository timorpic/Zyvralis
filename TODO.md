# TODO.md — 已确认任务

## PENDING

- P8-03 真机回归（含新 UI）：VPN 启停、策略组、订阅、连接、日志、应用分流、开机自启、浅色/深色主题与悬浮底栏（按 `docs/testing.md`）。

## IN_PROGRESS

- P7-29 Tailscale（升级 mihomo Alpha 修复）、Surge 首页、UID 应用名、连接端口解析；Release `v2026.12.23`，Actions `47474460611` 全绿。
- P7-01 真机测试：VPN 启停、流量、策略组切换与测速已验证；Tailscale 在设备授权后正常。

## BLOCKED

- 无记录。

## COMPLETED

- P9-04 升级 mihomo 至 Alpha `8800161758a6`（2026-12-04）并发布 `v2026.12.33`；Actions `47518281535` 全绿。
- P9-03 修复白色遮罩、图标裁切与底栏描边；选中 Tab 圆形高亮、顶部操作胶囊；CI 改为仅发布 tag 构建；发布 `v2026.12.32`，Actions `47516415171` 全绿。
- P9-02 玻璃卡片、近白浅色背景、折叠首页操作、无波纹底栏、状态栏焦点重设与飞鸟图标；发布 `v2026.12.31`，Actions `47511415126` 全绿。
- P9-01 状态栏主题适配、Flexoki 浅/深色板、悬浮圆角底栏与 ColorOS 动效；发布 `v2026.12.30`，Actions `47502503314` 全绿。
- P8-04 合并架构重构到 `main` 并发布 `v2026.12.29`；Release 附件三个 APK，tag 构建 `47493847515` 的编译、测试与打包全绿。
- P8-02 架构治理：六模块拆分、控制器/设置/运行时配置/格式化单一实现、策略组职责拆分、架构约束测试、复审修复；Actions `47487835026` 全绿（19m06s，全模块单测、Debug/Release APK）。
- P8-01 抽出 `:design` 模块并加入架构约束测试；Actions `47482700738` 全绿。
- P7-28 首页精简与整行启停按钮、历史 Intent 防重放、cmfa 系统 DNS 注入；Release `v2026.12.20`，Actions `47391664659` 全绿。
- P7-27 ColorOS 风格动效：按压回弹、页面转场、状态文字切换；Release `v2026.12.19`，Actions `47380770476` 全绿。
- P7-26 真机闪退修复：release 关闭 R8、日志 WebSocket 地址与重连、go.** JNI keep；Release `v2026.12.19`。
- P7-23 CMFA 功能对齐批次 7：应用快捷方式、帮助入口、Geo 文件导入；Release `v2026.12.13`，Actions `47349585656` 全绿。
- P7-25 安装包体积优化：gobind 命名空间隔离、按 ABI 拆分；R8 因真机启动崩溃已关闭（arm64 约 98MB）；Release `v2026.12.16`。
- P7-24 首页实时上下行速率与电源按钮尺寸；Release `v2026.12.14`，Actions `47353272951` 全绿。
- P7-22 CMFA 功能对齐批次 6：动态通知；Release `v2026.12.12`，Actions `47345374266` 全绿。
- P7-20 CMFA 功能对齐批次 5：代理与规则提供者页、系统代理；Release `v2026.12.11`，Actions `47343013055` 全绿。
- P7-18 CMFA 功能对齐批次 4：订阅自动更新周期；设置页拆分入口与分区页；Release `v2026.12.10`，Actions `47340709983` 全绿。
- P7-16 CMFA 功能对齐批次 3：安装链接导入与 START/STOP/TOGGLE 外部控制；Release `v2026.12.9`，Actions `47336147869` 全绿。
- P7-14 CMFA 功能对齐批次 2：每配置覆写、创建副本、剪贴板导入、备份含覆写；Release `v2026.12.8`，Actions `47333965902` 全绿。
- P7-13 CMFA 功能对齐批次 1：TUN 栈、旁路私有网络、DNS 劫持、允许绕过 VPN；Release `v2026.12.7`，Actions `47330969201` 全绿。
- P7-12 正式签名 Release、mihomo 配置校验、Surge 6 分组卡片首页；Release `v2026.12.6`，Actions `47320022837` 全绿。
- P7-11 暗色配色修复与 Surge 6.0 风格首页（会话统计卡）；Release `v2026.12.5`。
- P7-10 修复 TUN 启动读取 packages.xml 权限错误：内核改用 `cmfa` 标签并关闭 embed 模式；Release `v2026.12.3`。
- P7-09 修复含 GEOIP/GEOSITE 规则的订阅首次启动失败：内置 Geo 数据并在解析前安装 protect 钩子；Release `v2026.12.2` 已发布。
- P7-08 仓库与构建迁移到 GitHub：Actions 构建 APK，Release `v2026.12.1` 附带 `hoplink-debug.apk`。
- P7-07 APK 发布为 commit 附件，可在提交页附件区下载安装；`cnb-5d0-1k901nnbl` 全绿。
- P7-06 多语言：跟随系统/简体中文/English，全部界面、错误、通知与地区标签本地化；`cnb-eh1-1k8vuv15s`、`cnb-qob-1k8vvk0nb` 全绿。
- P7-05 交付缺口补齐：连接应用图标与进程解析、编辑器查找跳转与多行缩进、只读请求重试、6 个测试类、发布说明；`cnb-a2u-1k8vt0738`、`cnb-l1h-1k8vtqct7` 全绿。
- P7-04 cnb 构建 Phase 7 变更：`cnb-hje-1k8vqsv8h`、`cnb-1q8-1k8vre0tm` 全绿。
- P7-02 Debug APK 由 cnb 流水线产出并记录构建方法。
- P7-03 生命周期与性能优化：前台轮询/日志流、键盘与系统栏内边距、大屏限宽、大文件编辑器降级；新增真机测试清单。
- P6-05 cnb 构建 Phase 6 变更：`cnb-1b1-1k8vp8d83` 全绿。
- P6-01 设置页：主题、开机自启、允许局域网、IPv6、应用分流、日志级别与内核重启。
- P6-02 规则浏览与搜索、类型筛选。
- P6-03 YAML 编辑器：行号、高亮、查找、缩进、校验、备份与回滚。
- P6-04 GeoIP/GeoSite 更新、Fake-IP/DNS 缓存清理、配置备份导出与恢复。
- P5-01 连接列表与详情、关闭单条/全部。
- P5-02 日志页面：实时流、等级筛选、搜索、复制、导出。
- P4-01 配置导入（URL/文件）、多配置管理、切换校验。
- P4-02 订阅手动更新与定时更新，失败不覆盖旧配置。
- P2-02 VpnService、前台服务、TUN fd 交接。
- P2-03 External Controller 客户端与状态同步。
- P3-01 首页接入真实内核状态、配置、模式、策略组。
- P3-02 代理页策略组与节点切换、单组/全部测速、搜索与筛选。
- P2-01 cnb 流水线 gomobile 构建 mihomo AAR（arm64-v8a / armeabi-v7a）。
- P1-04 cnb 云原生构建打通：单元测试与 Debug APK 构建通过。
- P1-01 项目初始化（模板落地、文档补全）。
- P1-02 Gradle 工程骨架与设计系统。
- P1-03 导航与五个 Tab 页面。
