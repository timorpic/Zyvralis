# TASK.md — 当前任务与交接

## Current task

- **Task**: 发布 v2026.12.87。
- **Status**: `COMPLETED`。
- **Git branch**: `main`。
- **Goal and acceptance criteria**:
  - `versionCode = 20261287`、`versionName = "2026.12.87"`。
  - `docs/release-notes.md` 更新为本次用户可见变化。
  - 创建签名注解标签 `v2026.12.87` 并推送，触发 `android.yml`。
  - `Build core AAR`、`Unit tests`、`Assemble release APK`、`Publish GitHub release` 通过，Release 附件齐全。

## Verification

- 发布提交 `c9016a2`（`chore: release 2026.12.87`）已推送。
- 签名注解标签 `v2026.12.87` 已创建并推送，GPG 校验通过。
- Actions 运行 `51779335598` 全绿（8m19s）：`Build core AAR`、`Unit tests`、`Assemble release APK`、`Publish GitHub release` 均通过。
- Release 附件：`zyvralis-arm64-v8a.apk`（51,585,726 字节）、`zyvralis-armeabi-v7a.apk`（51,995,696 字节）；正文与 `docs/release-notes.md` 一致。

## Battery optimization verification

- 已完成 P0/P1 代码改动：动态通知按屏幕状态暂停、首页 Hero 计时绑定生命周期、`MihomoStreamClient` 提供 `/traffic` 与 `/connections` WebSocket、首页完整快照降为 15 秒、连接页改用连接推送流，新增 `TrafficResponseTest`。
- critic 两轮审查通过（修复了首页轮询启动竞态与 WebSocket 失败传播）。
- 本机未执行构建；`51779335598` 的 `Unit tests` 与 `Assemble release APK` 已通过。

## Open issue: VPN 过夜后整机无法上网

- **Status**: 等待用户观察复现。
- **Reported symptom**:
  - 2026-12-25 早上反馈：2026-12-24 更新到 v2026.12.85（mihomo v1.19.36）/ v2026.12.86 后保持 VPN 连接过夜，手机无法上网。
  - 关闭 VPN 后立即恢复。
  - Hysteria2 与 VLESS Reality 节点都出现过该现象。
- **Next check on reproduction**:
  - 先不关 VPN：确认首页状态与网络类型、节点测速是否全超时、切换节点能否恢复、清空 DNS 缓存能否恢复、断开重连能否恢复。
  - 确认夜间是否发生 Wi-Fi / 移动网络切换；确认 TUN 栈设置（gvisor/mixed/system）与配置是否依赖系统 DNS。
- **Suspects**:
  - 应用只在启动时调用一次 `MihomoCore.setSystemDns`，未监听网络变化；网络切换后系统 DNS 陈旧可能导致所有节点不可用。
  - 内核或 TUN 转发整体卡死（VPN 仍显示已连接、流量黑洞），且没有健康检查。
  - mihomo 上游 #3633（Hysteria2 QUIC 死锁）只在选中 hy2 时成立；reality 同样复现后可能性下降。
- **Notes**:
  - 日志页日志只保存在内存且仅页面打开时采集，过夜无法回溯；需要时可改为持久化文件日志。

## Previous verification (v2026.12.86)

- 发布提交 `95cfaad`（`chore: release 2026.12.86`）已推送。
- 签名注解标签 `v2026.12.86` 已创建并推送，GPG 校验通过。
- Actions 运行 `51603622286` 全绿（6m36s）：`Build core AAR`、`Unit tests`、`Assemble release APK`、`Publish GitHub release` 均通过。
- Release 附件：`zyvralis-arm64-v8a.apk`（51,579,350 字节）、`zyvralis-armeabi-v7a.apk`（51,989,488 字节）；正文与 `docs/release-notes.md` 一致。

## Previous verification (v2026.12.85)

- 发布提交 `1635275`（`chore: release 2026.12.85`）已推送。
- 签名注解标签 `v2026.12.85` 已创建并推送，GPG 校验通过。
- Actions 运行 `51599462896` 全绿（9m37s）：`Build core AAR`、`Unit tests`、`Assemble release APK`、`Publish GitHub release` 均通过。
- Release 附件：`zyvralis-arm64-v8a.apk`（51,578,658 字节）、`zyvralis-armeabi-v7a.apk`（51,988,788 字节）；正文与 `docs/release-notes.md` 一致。

## Previous verification (v2026.12.84)

- 发布提交 `88cac93`（`chore: release 2026.12.84`）已推送。
- 签名注解标签 `v2026.12.84` 已创建并推送，GPG 校验通过。
- Actions 运行 `51548049530` 全绿（7m17s）：`Build core AAR`、`Unit tests`、`Assemble release APK`、`Publish GitHub release` 均通过。
- Release 附件：`zyvralis-arm64-v8a.apk`（49,550,190 字节）、`zyvralis-armeabi-v7a.apk`（49,905,936 字节）；正文与 `docs/release-notes.md` 一致。

## Previous verification (v2026.12.83)

- 发布提交 `3bb36d5`（`chore: release 2026.12.83`）已推送。
- 签名注解标签 `v2026.12.83` 已创建并推送，GPG 校验通过。
- Actions 运行 `51479583704` 全绿（9m55s）：`Build core AAR`、`Unit tests`、`Assemble release APK`、`Publish GitHub release` 均通过。
- Release 附件：`zyvralis-arm64-v8a.apk`（49,550,486 字节）、`zyvralis-armeabi-v7a.apk`（49,905,400 字节）；正文与 `docs/release-notes.md` 一致。

## Previous verification (v2026.12.82)

- 发布提交 `6935d69`（`chore: release 2026.12.82`）已推送。
- 签名注解标签 `v2026.12.82` 已创建并推送，GPG 校验通过。
- Actions 运行 `51381124290` 全绿（9m38s）：`Build core AAR`、`Unit tests`、`Assemble release APK`、`Publish GitHub release` 均通过。
- Release 附件：`zyvralis-arm64-v8a.apk`（49,550,870 字节）、`zyvralis-armeabi-v7a.apk`（49,906,224 字节）；正文与 `docs/release-notes.md` 一致。

## Previous verification (v2026.12.81)

- 发布提交 `04e2e08`（`chore: release 2026.12.81`）已推送。
- 签名注解标签 `v2026.12.81` 已创建并推送，GPG 校验通过。
- Actions 运行 `51375872359` 全绿（7m8s）：`Build core AAR`、`Unit tests`、`Assemble release APK`、`Publish GitHub release` 均通过。
- Release 附件：`zyvralis-arm64-v8a.apk`（49,547,478 字节）、`zyvralis-armeabi-v7a.apk`（49,902,860 字节）；正文与 `docs/release-notes.md` 一致。

## Previous verification (v2026.12.80)

- 发布提交 `5a7c24c`（`chore: release 2026.12.80`）已推送。
- 签名注解标签 `v2026.12.80` 已创建并推送，GPG 校验通过。
- Actions 运行 `49073352609` 全绿：`Build core AAR`、`Unit tests`、`Assemble release APK`、`Publish GitHub release` 均通过。
- Release 附件：`zyvralis-arm64-v8a.apk`（49,546,786 字节）、`zyvralis-armeabi-v7a.apk`（49,902,180 字节）；正文与 `docs/release-notes.md` 一致。

## Progress

- v2026.12.87 已发布，标签指向 `c9016a2`。

## Plan and spec

- Spec: `docs/superpowers/specs/2026-12-13-air-redesign-design.md`
- Plan: `docs/superpowers/plans/2026-12-13-air-redesign.md`

## Completed

- 发布 v2026.12.87：新增静默日志级别、后台与轮询耗电优化；Actions `51779335598` 全绿，Release 附件 `zyvralis-arm64-v8a.apk` 与 `zyvralis-armeabi-v7a.apk` 齐全，签名注解标签指向 `c9016a2`。
- 耗电优化：动态通知按屏幕状态暂停、首页 Hero 计时绑定生命周期、首页与连接页改用内核 WebSocket 推送（`/traffic`、`/connections`）、首页完整快照降至 15 秒。
- 日志级别新增 `silent`（静默），设置页与日志页均可选择。
- 发布 v2026.12.86：代理页节点列表显示协议类型；Actions `51603622286` 全绿，Release 附件 `zyvralis-arm64-v8a.apk` 与 `zyvralis-armeabi-v7a.apk` 齐全，签名注解标签指向 `95cfaad`。
- 发布 v2026.12.85：升级 mihomo 内核至 v1.19.36；Actions `51599462896` 全绿，Release 附件 `zyvralis-arm64-v8a.apk` 与 `zyvralis-armeabi-v7a.apk` 齐全，签名注解标签指向 `1635275`。
- 发布 v2026.12.84：修复内核版本显示 1.10.0；Actions `51548049530` 全绿，Release 附件 `zyvralis-arm64-v8a.apk` 与 `zyvralis-armeabi-v7a.apk` 齐全，签名注解标签指向 `88cac93`。
- 发布 v2026.12.83：升级 mihomo 内核至 v1.19.35；Actions `51479583704` 全绿，Release 附件 `zyvralis-arm64-v8a.apk` 与 `zyvralis-armeabi-v7a.apk` 齐全，签名注解标签指向 `3bb36d5`。
- 发布 v2026.12.82：继续修复连接页应用识别与 DoH/DoT/DoQ 内部 DNS 上游归类；Actions `51381124290` 全绿，Release 附件 `zyvralis-arm64-v8a.apk` 与 `zyvralis-armeabi-v7a.apk` 齐全，签名注解标签指向 `6935d69`。
- 发布 v2026.12.81：修复订阅地址不可见字符与 HTML 响应误报、补全应用分流应用列表、改进连接页应用识别；Actions `51375872359` 全绿，Release 附件 `zyvralis-arm64-v8a.apk` 与 `zyvralis-armeabi-v7a.apk` 齐全，签名注解标签指向 `04e2e08`。
- 发布 v2026.12.80：Air 界面首个正式版；Actions `49073352609` 全绿，Release 附件 `zyvralis-arm64-v8a.apk` 与 `zyvralis-armeabi-v7a.apk` 齐全，签名注解标签指向 `5a7c24c`。
- Air 视觉重设：全 App 从 Native（暖白 + 琥珀 + 玻璃内容卡）切换到 Air（冷色空气底 + 近不透明白色内容卡 + 玻璃仅控件 + 墨色/jade 数据色）；重写 `DESIGN.md`，同步 README 与 `docs/architecture.md`；分支 `feat/air-redesign` 已 fast-forward 合并到 `main`，CI `49072567875` 全绿，critic 确认的问题已修复。
- SettingsScreen 拆分：原 2192 行拆为 6 个按区块划分的文件，保留入口、Hub、详情、标签与 `UpdateDialog`；纯代码移动，23 处 `private` 改为 `internal`，`@file:OptIn` 仅留在 3 个使用 `FlowRow` 的文件；提交 `47dd998` 已推送，CI `48238356069` 全绿（test job 3m58s）。
- README 文案更新：README.md 与 README.en.md 的介绍段落改为成熟软件表述，去掉「工程骨架」「真机验证」等开发中措辞。
- GitHub issue 模板完善：新增「问题反馈」与「功能建议」中文 issue form，中英文 title 前缀及 labels 统一，提交 `a4f243a` 已推送；4 个模板通过 YAML 解析与 Issue Forms schema 检查，critic 复核无真实问题。
- README 截图更新：使用 Telegram 公告频道提供的 5 个页面 × 明暗两套截图，旧 WebP 截图已删除。
- 发布 v2026.12.79：产品更名 Zyvralis；Actions `48122871149` 全绿（9m59s），Release 附件 `zyvralis-arm64-v8a.apk` 与 `zyvralis-armeabi-v7a.apk` 齐全，签名注解标签指向 `0b861d6`。
- 全量切换到 Zyvralis：applicationId、各模块 namespace、包名、应用类、主题、导航、资源、URL scheme、Go 模块、AAR/APK 名、WorkManager/通知渠道前缀、README 与文档；CI `48120533119` 全绿。
- GitHub 仓库改名为 `timorpic/Zyvralis`，remote、更新检查与文档链接同步更新。
- 发布 v2026.12.78：代理页已选地区改用墨色字，节点延迟改为绿/黄/红语义色；Actions `48106935718` 全绿，Release 附件齐全，签名注解标签指向 `5f7ca10`。
- 界面可读性修复：`NativeFilterChip` 新增可选参数 `selectedLabelColor`（默认仍取 `primary`，未传参的调用方行为不变），`RegionChip` 传入 `onPrimaryContainer`，glow 底选中态由琥珀字改为墨色字，对比度浅色 2.35→12.05、深色 1.23→10.93；`DelayBadge` 三档改用语义色 `successColor()`（<200ms）、`warningColor()`（<500ms）、`error`，替换原先 `<500` 档的 `secondary`（即 glow，浅色仅 1.51:1），浅色下 `warningColor()` 仍为 3.56:1，与 LogsScreen 的 warning 同色、按设计权衡保留；`DESIGN.md` 同步 chips 段与延迟三档措辞。
- 发布 v2026.12.77：卡片内边距统一 18dp，「全部测速」按钮空闲与测速中两态间距稳定；Actions `48078447573` 全绿（9m09s），Release 附件 `hoplink-arm64-v8a.apk`（49,537,934 字节）与 `hoplink-armeabi-v7a.apk`（49,891,520 字节），标签 `v2026.12.77` 为签名注解标签，Release 正文与 `docs/release-notes.md` 一致。
- 界面 token 收口：把工具栏、搜索框、浮动导航栏以及首页剩余的间距字面量改走 `NativeTokens.Space`，新增 `panelInnerGap`（10dp）统一“标题 → 图表”等面板内块间距；配置卡片、服务卡片、代理组卡片、规则行的内容左右内边距统一为 `panelPad`（18dp）。
- 「全部测速」按钮两态间距修复：`Spacer` 从 `testingAll` 分支内移到 if/else 之外，空闲与测速中两态均保留速度与文字之间的 6dp 间距，开始测速时文字不再横向跳动。
- 设计文档对齐实测实现：`DESIGN.md` 改写 chips/tags 的 8pt 内缩、未选中 1pt 细环、选中保留 well 填充仅文字转琥珀、行内状态标签的 13pt/400 文本或 8pt 圆角胶囊（含当前配置琥珀胶囊与日志等级 12% 同色底），并把 status tags 加入 8pt 圆角一栏；`NativeFilterChip` KDoc 说明 28dp 下限承重——Material3 的 32dp 默认最小高度仅在外来最小高度为 0 时生效。
- 依赖安全：`github.com/insomniacslk/dhcp` 升到 `v0.0.0-20260719225207-c76316d4aa82`，关闭 Dependabot 高危告警 #2（PR #7，CI 全绿）。
- 间距与字号收口：旧间距对象的 6 个重复成员改指 `NativeTokens.Space`，3 个独有值升为 Space 成员（`inlineGap`/`rowPad`/`floatingBarInset`），`snackbarAboveFloatingBar()` 移到 `FloatingBarInsets.kt`；`ConnectionsScreen` 的 12sp 下拉标签回到 `labelMedium`（13sp），首页品牌胶囊改用新增 `Type.toolbarPill`（DESIGN.md「Toolbar pill」16pt/600），YAML 编辑器等宽样式取自 `Type.caption`，figures 的内容驱动缩放保留。
- 圆角统一到 `NativeTokens.Radius`：`Shape.kt` 的 small/medium/large/extraLarge 改引 token；7 处 app 字面量按意图映射（4dp/6dp 行内徽标 → `ribbon`；Home 下拉菜单 20dp → `panel`）。
- 应用更新检查：设置 → 内核「检查更新」，调用 GitHub Releases API，展示更新说明并跳转下载页；单元测试覆盖版本比较。
- 开源准备：GPL-3.0 许可与第三方声明、历史重写、公开仓库、旧 Release/tag 清理、PR CI、英文 README、截图、Dependabot PR 处理。
