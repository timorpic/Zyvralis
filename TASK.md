# TASK.md — 当前任务与交接

## Current task

- **Task**: 发布 v2026.12.79。
- **Status**: `COMPLETED`。
- **Git branch**: `main`。
- **Goal and acceptance criteria**:
  - `app/build.gradle.kts` 版本号为 `versionCode = 20261279`、`versionName = "2026.12.79"`。
  - Release 附件包含 `zyvralis-arm64-v8a.apk` 与 `zyvralis-armeabi-v7a.apk`。
  - 发布说明说明产品更名与旧安装无法覆盖升级。

## Verification

- 更名后的代码已通过云端 CI `48120533119`（3m52s）。
- 发布提交 `0b861d6`，`v2026.12.79` 为签名注解标签并指向该提交；`main` 与 `origin/main` 同步。
- 发布构建 `48122871149` 全绿（9m59s）：`Build core AAR`、`Unit tests`、`Assemble release APK`、`Rename APKs`、`Publish GitHub release` 均 `success`。
- Release：https://github.com/timorpic/Zyvralis/releases/tag/v2026.12.79
- 附件：`zyvralis-arm64-v8a.apk`（49,538,286 字节）、`zyvralis-armeabi-v7a.apk`（49,893,664 字节）。
- Release 标记为 Latest（`isDraft=false`、`isPrerelease=false`）；正文与 `docs/release-notes.md` 一致（GitHub 仅追加一个换行）。
- `app/build.gradle.kts`：`versionCode = 20261279`、`versionName = "2026.12.79"`，与标签一致。
- 已知限制：现有 hopLink 安装无法覆盖升级。


## Completed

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
