# TASK.md — 当前任务与交接

## Current task

- **Task**: Air 视觉重设，全 App 切换到新的设计语言并重写 `DESIGN.md`。
- **Status**: `COMPLETED`。
- **Git branch**: `main`（`feat/air-redesign` 已 fast-forward 合并）。
- **Goal and acceptance criteria**:
  - 按 `docs/superpowers/specs/2026-12-13-air-redesign-design.md` 与 `docs/superpowers/plans/2026-12-13-air-redesign.md` 实施。
  - 覆盖首页、代理、配置、连接、设置（Hub + 6 分区）、日志、规则、YAML 编辑器、应用分流、提供者；亮色与深色两套。
  - 内容卡改为近不透明白色 + 顶部高光边；玻璃只用于顶栏圆钮、搜索框、底栏等控件；墨色为主，jade 只作正向数据信号。
  - 设计 token、材质组件与语义色集中在 `:design`；`DesignTokenTest` 更新为新值。
  - `DESIGN.md` 重写为 Air 规范。
  - 云端构建与单元测试通过。
  - critic 复核通过；确认的问题已修复。

## Verification

- CI 运行 `49070563197`（`workflow_dispatch`，分支 `feat/air-redesign`）全绿：`Build core AAR`、`Unit tests`、`Assemble debug APK` 均通过。
- 前两轮失败已修复：`SoftShadow.kt` 缺少 `drawIntoCanvas` 导入；`HomeScreen.kt` 缺少 `GlassSurface` 导入。
- 静态检查：`git diff --check` 无空白错误；无重复 import；括号平衡。
- critic 复核：完成。修复 3 项真实问题：日志自动滚动状态不可见（`ToolbarCircle` 增加 `iconTint`）；禁用态无视觉反馈（`CapsuleButton`/`ToolbarCircle` 降至 38% 透明度）；连接页「全部断开」胶囊被拉伸（按 `IntrinsicSize.Max` 收口）；同时为胶囊按钮补 `Role.Button` 语义。
- 筛选/排序 chip 的 checkbox 语义按低优先级记入 `DESIGN.md` Known Issues。
- 修复后 CI 运行 `49072279750`（commit `d5093db`）全绿：`Build core AAR`、`Unit tests`、`Assemble debug APK` 均通过。
- 分支 `feat/air-redesign` 共 5 个提交：`a6b9bdb` 主体、`3e44daa`/`ce0b723` 编译修复、`99bc6fd` critic 修复、`d5093db` 验证记录；`5676dc0` 为完成记录。
- 已 fast-forward 合并到 `main` 并推送；`main` HEAD `5676dc0`，最终 CI `49072567875` 全绿。

## Progress

- `:design`：`AirTokens`、亮/暗色映射、类型与形状、`AirBackground`、`ContentSurface`、`GlassSurface`、`InkGlassSurface`、`ContentCard`、`ContentWell`、`CapsuleChip`、`CapsuleButton`、`ToolbarCircle`、`BackCircle`、`softShadow`；`DesignTokenTest` 更新。
- 导航：悬浮底栏改玻璃胶囊 + tile 选中 pill + ink/titanium；底部渐隐改为 72dp / 0.55。
- 页面：首页、代理、提供者、配置、连接、设置 Hub + 6 分区、应用分流、日志、规则、YAML 编辑器全部切换。
- 文档：`DESIGN.md` 重写为 Air；README 与 `docs/architecture.md` 同步；规格与计划已落盘。

## Plan and spec

- Spec: `docs/superpowers/specs/2026-12-13-air-redesign-design.md`
- Plan: `docs/superpowers/plans/2026-12-13-air-redesign.md`

## Completed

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
