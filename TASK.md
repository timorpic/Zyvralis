# TASK.md — 当前任务与交接

## Current task

- **Task**: 修复界面可读性缺陷。
- **Status**: `COMPLETED`。
- **Git branch**: `main`。
- **Goal and acceptance criteria**:
  - 地区 chip 选中态（glow 底）改用墨色字，浅色与深色主题下均清晰可读。
  - 延迟档位不再用 glow 作字色，改为三档语义色。

## Verification

- 以下验证记录由任务方提供，本次文档同步未重新执行构建或测试：
  - `:design:compileDebugKotlin`：EXIT=0。
  - `:design:lintDebug`：EXIT=0。
  - `:app:compileDebugKotlin`：EXIT=0。
  - `./gradlew testDebugUnitTest`：EXIT=0；66 个用例全绿（`:app` 18、`:core` 24、`:data` 11、`:common` 7、`:design` 4、`:service` 2）。
  - 上述四条均带 `--no-build-cache` 真执行。
  - `NativeFilterChip` 高度经 Robolectric 实测为 28.0dp；对照无 `heightIn` 的 `FilterChip` 为 32.0dp。
- 对比度数值（地区 chip 浅色 2.35→12.05、深色 1.23→10.93；`DelayBadge` 的 `<500` 档浅色原 1.51:1、现 `warningColor()` 为 3.56:1）由任务方测算，本次未复核。
- 本次更新前 `git status --short` 无输出，工作区干净。
- 发布结果复核（只读，`gh` 与 `git` 取证，未重新执行构建或测试）：`HEAD` 与 `origin/main` 同为 `a9a95f1`（`a9a95f16ace8337db1c38fed91580762e6655c7b`），工作区仍干净。
- 发布提交前 `main` 与 `origin/main` 同为 `ae763a7`（`ae763a74a58a0c5f0f7c26d3a1506ca96ba8b7ce`）。
- Actions `48078447573` 全绿（build 9m09s）。
- Release：https://github.com/timorpic/hopLink/releases/tag/v2026.12.77
- 附件：`hoplink-arm64-v8a.apk`（49,537,934 字节）、`hoplink-armeabi-v7a.apk`（49,891,520 字节）。
- 标签 `v2026.12.77` 为签名注解标签。
- 标签对象 `44464e6d4413315b3daf615f30fb8635d9417a56` 指向 commit `e45d5609bde98b7246ac85976515afb4b172638a`（`docs: correct the 2026.12.77 release note`）；`git cat-file -t` 返回 `tag`，内容含 `tagger` 与 `-----BEGIN PGP SIGNATURE-----` 块。标签之后的 `a9a95f1` 仅改 `TASK.md`。
- Actions `48078447573`（`push`，headBranch `v2026.12.77`，headSha `e45d560`）2026-12-08T14:11:15Z 创建、14:20:24Z 结束；`Unit tests`、`Assemble release APK`、`Rename APKs`、`Publish GitHub release` 四个 step 均 `success`。
- Release 正文与 `docs/release-notes.md` 当前内容逐字一致（GitHub 仅在末尾追加一个换行）。
- Release 标记为 Latest（`isDraft=false`、`isPrerelease=false`，2026-12-08T14:20:07Z 发布）；`v2026.12.76` 仍保留，远端标签只有 `v2026.12.76` 与 `v2026.12.77`。
- `app/build.gradle.kts`：`versionCode = 20261277`、`versionName = "2026.12.77"`，与标签一致。
- 上一个 release `v2026.12.76`：Actions `47983759107` 全绿（build 9m18s）；Release https://github.com/timorpic/hopLink/releases/tag/v2026.12.76；附件 `hoplink-arm64-v8a.apk`（49,537,278 字节）、`hoplink-armeabi-v7a.apk`（49,890,884 字节）；标签 `v2026.12.76` 为签名注解标签。
- 本轮已完成的验证（未重新执行构建或测试，沿用任务方提供的结果）：全量单元测试 66 个用例全绿（`:app` 18、`:core` 24、`:data` 11、`:common` 7、`:design` 4、`:service` 2），`./gradlew testDebugUnitTest` EXIT=0。
- `:design:compileDebugKotlin`、`:design:lintDebug`、`:app:compileDebugKotlin` 均 EXIT=0。

## Completed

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
