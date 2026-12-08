# TASK.md — 当前任务与交接

## Current task

- **Task**: 发布 v2026.12.78。
- **Status**: `COMPLETED`。
- **Git branch**: `main`。
- **Goal and acceptance criteria**:
  - `app/build.gradle.kts` 版本号为 `versionCode = 20261278`、`versionName = "2026.12.78"`。
  - Release 附件包含 `hoplink-arm64-v8a.apk` 与 `hoplink-armeabi-v7a.apk`。
  - 发布说明覆盖本周期的用户可见变更。

## Verification

- 本轮未在本机重新执行构建或测试；沿用任务方提供的验证结果：`:design:compileDebugKotlin`、`:design:lintDebug`、`:app:compileDebugKotlin` 与 `./gradlew testDebugUnitTest --no-build-cache` 均 EXIT=0，66 个用例全绿（`:app` 18、`:core` 24、`:data` 11、`:common` 7、`:design` 4、`:service` 2）。
- 发布提交 `5f7ca10c541416121ca7b21e5bd41ce5548ca6ab`，`v2026.12.78` 为签名注解标签并指向该提交；本地 `main` 与 `origin/main` 同在该提交。TASK 发布结果回写尚未提交，工作区仅此文档差异。
- Actions `48106935718` 全绿（9m16s），`Unit tests`、`Assemble release APK`、`Rename APKs` 均 `success`；`Publish GitHub release` 步骤在 API 中结论为空，但 Release、Latest 标记与附件均已实际生成。
- Release：https://github.com/timorpic/hopLink/releases/tag/v2026.12.78
- 附件：`hoplink-arm64-v8a.apk`（49,538,042 字节）、`hoplink-armeabi-v7a.apk`（49,891,964 字节）。
- Release 标记为 Latest（`isDraft=false`、`isPrerelease=false`，2026-12-08T16:40:12Z 发布）；正文与 `docs/release-notes.md` 一致（GitHub 仅在末尾追加一个换行）。
- `git diff --check` EXIT=0。
- 对比度数值（地区 chip 浅色 2.35→12.05、深色 1.23→10.93；`DelayBadge` 的 `<500` 档浅色原 1.51:1、现 `warningColor()` 为 3.56:1）由任务方测算，本次未复核。
- 历史记录：v2026.12.77 发布时 Actions `48078447573` 全绿（build 9m09s）；Release https://github.com/timorpic/hopLink/releases/tag/v2026.12.77 ；附件 `hoplink-arm64-v8a.apk`（49,537,934 字节）、`hoplink-armeabi-v7a.apk`（49,891,520 字节）；标签 `v2026.12.77` 为签名注解标签，指向 `e45d560`。

## Completed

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
