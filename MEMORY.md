# MEMORY.md — 项目长期记忆

## 项目背景

- 产品：hopLink，基于 mihomo 内核的 Android 代理客户端。
- 定位：现代化、轻量化、专业的 Android 代理工具；参考 Clash for Android 的功能架构、Surge 的专业属性，界面不直接照搬。
- 用户：需要真实可用的 mihomo 客户端，而非 UI Demo。
- 关键约束：功能必须接入真实内核与 Android VpnService；禁止用假数据冒充真实功能。

## 已确认决策

- 技术栈：Kotlin + Jetpack Compose + Material 3 + MVVM + Coroutines/StateFlow + Navigation Compose + Hilt。
- 架构：单模块 `app`，包级分层（ui / data / mihomo / service / design），依赖单向。
- 内核集成：gomobile 编译 mihomo 为 AAR，进程内运行；VpnService 建立 TUN 后传 fd；External Controller 仅监听 `127.0.0.1`，Secret 运行时生成。
- 底部导航固定五个 Tab：首页 / 代理 / 配置 / 连接 / 设置；日志、规则、内核管理为二级页面。
- 首页按 Surge 6 结构展示实时速率、60 秒柱状图与累计流量（不保留历史曲线数据）。
- 主题色：Baby Blue 色板（见 DESIGN.md 6.1）。
- 编译与构建只在 cnb 云原生构建执行，本机不安装 JDK/Android SDK、不构建。
- 不提交、不推送，除非用户明确授权。
- 设计稿 `desi.png` 仅作视觉参考；其首页流量卡片与需求冲突，以需求为准。

## 关键约束

- 界面文案中文；代码标识符英文。
- 所有页面使用统一 Design Tokens，禁止散落硬编码颜色。
- 不能实现的功能明确提示，不放置无效开关。
- 配置更新失败不得覆盖原有可用配置；编辑前备份。
