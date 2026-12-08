# MEMORY.md — 项目长期记忆

## 项目背景

- 产品：Zyvralis，基于 mihomo 内核的 Android 代理客户端。
- 目标：接入真实内核与 Android VpnService，不使用假数据。

## 已确认决策

- 技术栈：Kotlin、Jetpack Compose、Material 3、MVVM、Coroutines/StateFlow、Navigation Compose、Hilt。
- 架构：6 个 Gradle 模块（`:app`、`:data`、`:service`、`:core`、`:common`、`:design`），依赖方向无环。
- 内核：mihomo 以 gomobile 编译为 AAR，在进程内运行；VpnService 传递 TUN fd。
- 用户可见文案统一走 `:common` 的 `t()`；颜色等设计 Token 只在 `:design` 定义。
- 代理、连接、日志、规则与延迟数据均来自内核 API。

## 关键约束

- 界面文案中文；代码标识符英文。
- 不实现的功能明确提示，不放置无效开关。
- 配置更新失败不得覆盖原有可用配置。
