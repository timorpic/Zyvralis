# Air 视觉重设 — 设计与实施

日期：2026-12-13
状态：已确认

## 1. 意图

把 Zyvralis 从现有的 Native 语言（暖白画布、琥珀强调、内容面板本身是玻璃）整体切换到 **Air**：冷色空气底、近不透明白色内容卡、玻璃只留给控件、墨色为主、jade 只作正向数据信号。

依据是用户提供的 Apple 风格参考规范 `apple.md` 与 4 屏参考图。只借鉴色彩、字体、圆角、排版与层次语言；不使用 Apple 的商标、Logo、图标、文案或任何业务素材。系统命名为 **Air**，不使用参考规范中的产品名。

## 2. 目标 / 非目标 / 反目标

**目标**

- 全部页面一次换完：首页、代理、配置、连接、设置（含 6 个分区）、日志、规则、YAML 编辑器、应用分流、提供者。
- 亮色与深色两套外观。
- 设计 token、材质组件、语义色集中收口在 `:design`，页面只消费。
- 重写 `DESIGN.md` 为 Air 规范；更新设计 token 测试。
- 在 cnb 云端构建通过，单元测试通过。

**非目标**

- 不改业务逻辑、数据层、导航结构、页面信息架构。
- 不新增依赖。
- 不实现真正的背景折射 / 实时模糊玻璃。
- 不重新生成 README 截图（本机无模拟器；需要时另做）。

**反目标**

- 内容卡片继续使用玻璃材质。
- 琥珀、系统蓝、多彩图表残留。
- 全宽实色按钮、图标彩色底块。
- 任何 Apple 商标、Logo、SF Symbols 字体文件或原业务素材。

## 3. 方案

| 方案 | 说明 | 取舍 |
| --- | --- | --- |
| A 全量切换（选定） | token + 组件 + 10 个页面一次完成 | 改动面大，但材质规则只有一套，避免两套语言并存 |
| B 样板先行 | 先做首页与底栏，再铺开 | 返工少，但过渡期界面语言不一致 |
| C 只出文档 | 只重写 DESIGN.md | 不满足“设计我的 App 界面” |

用户选择 A。实施顺序仍是先设计层、后页面，保证同一套组件铺开。

## 4. Token

### 4.1 颜色

| 角色 | Light | Dark |
| --- | --- | --- |
| air（画布） | `#F3F4F6` | `#0B0B0E` |
| air-ice（网格上） | `#E4ECF4` | `#10161C` |
| air-silver（暖侧） | `#F1EEEA` | `#141210` |
| air-mint（低角） | `#E3F0EA` | `#0D1612` |
| surface（内容卡） | `#FFFFFF` @ 0.90 | `#1C1C20` @ 0.94 |
| tile（内嵌块） | `#F4F4F6` | `#26262B` |
| ink | `#111114` | `#F5F5F7` |
| titanium | `#63636A` | `#9C9CA3` |
| titanium-2 | `#9C9CA3` | `#6E6E76` |
| hair | `#111114` @ 0.07 | `#FFFFFF` @ 0.08 |
| rim | `#FFFFFF` 0.90 → 0.20 | `#FFFFFF` 0.16 → 0.03 |
| jade | `#1A9E6F` | `#45C08F` |
| jade-wash | jade @ 0.11 | jade @ 0.14 |
| ember | `#D9480F` | `#FF7A45` |

Material 3 映射：`primary = ink`，`onPrimary = surface`，`primaryContainer = ink`，`onPrimaryContainer = surface`，`secondary = jade`，`secondaryContainer = tile`，`background = air`，`surface = surface`，`onSurface = ink`，`onSurfaceVariant = titanium`，`outline = hair`，`error = ember`。这样 Switch、进度圈、选中态默认落到墨色，不再出现蓝色或琥珀。

### 4.2 语义色

- **jade**：已连接、延迟 < 200 ms、日志流开启、校验通过。只做小面积文字 / 圆点 / wash 底。
- **ember**：连接异常、错误、断开 / 关闭动作、延迟 ≥ 500 ms、日志 warning / error。
- **titanium**：延迟 200–500 ms、中性状态、次要信息。
- **ink + 勾选**：当前配置、当前节点、选中项。选中不再使用强调色。

延迟 200–500 ms 归入中性钛灰，warning 与 error 共用 ember，用字重和 wash 区分。这是“单一强调色”规则下的取舍，记入 Known Issues。

### 4.3 字体

系统字体（Android 为 Roboto / Noto Sans CJK，不引入字体文件）。所有数值等宽。

| 角色 | 字号 / 字重 / 字距 |
| --- | --- |
| Hero 数字 | 56 / SemiBold / -1.5 |
| Hero 单位 | 24 / Medium / 0 |
| 页面大标题 | 32 / Bold / 0 |
| 区块标题 | 20 / SemiBold / 0 |
| 卡片标题 | 17 / SemiBold / 0 |
| 行标题 / 正文 | 16 / Regular / 0 |
| 行值 | 15 / Regular / tabular |
| 标签 | 15 / SemiBold / 0 |
| 说明 | 15 / Regular / 0 |
| 辅助 / 时间戳 | 13 / Regular / 0 |
| Tab 标签 | 10 / SemiBold / 0 |

中文不小于 12sp，不做字距，不用斜体。

### 4.4 圆角与间距

- 圆角：内容卡 26、Hero 卡 28、内嵌块 12（14 内缩）或 16（10 内缩）、图标底 10、状态胶囊 8、按钮 / 分段 / chips / 底栏为 capsule、圆钮为 circle。
- 页面边距 16（Hero 页 20），卡片间距 12，区块间距 28，卡片内边距 16（数据卡 20），行高 54 / 66，工具栏圆钮 44，底栏 62，主按钮 50。
- 连续圆角：Compose 的 `RoundedCornerShape` 是圆弧；当前 BOM 不提供 continuous 曲线，退回圆弧并保留 26 / 16 / 12 的半径与同心关系（记入限制）。

## 5. 材质与组件

### 5.1 三层

1. **Air 背景**：`air` 底 + 三处低对比径向 wash（ice 上、silver 右、mint 左下），ΔL ≤ 6；深色用对应暗色。
2. **内容层**：`ContentSurface` — surface 0.90（无模糊时 0.94），0.5dp 顶部高光边（rim 0.90→0.20），`0 8 18` 黑色 5% 阴影，26 / 28 连续圆角。所有卡片、列表组、图表井、对话框内容用它。
3. **玻璃层**：`GlassSurface` — 仅控件：顶部胶囊 / 圆钮、搜索框、底栏。白色 0.62（深色 `#2C2C30` 0.60）+ rim + 阴影。不叠玻璃、不加额外描边。
4. **墨玻璃**：`InkGlassSurface` — ink 0.90 胶囊 + 白字，只给每屏一个主操作（首页连接 / 停止）。不做全宽实色矩形。

### 5.2 组件改动

- `NativeTokens` → `AirTokens`；`NativeAtmosphere` → `AirBackground`；`NativeShadow` → `SoftShadow`；`NativeFilterChip` → `CapsuleChip`。
- `GlassCard` → `ContentCard`（内容卡）；`GlassSurface` 保留为控件玻璃。`SectionCard`、`ScreenScaffold` 改走 `ContentCard`。
- `CapsuleChip`：未选中 tile 底 + titanium 字 + 1pt hair 环；选中 ink 底 + surface 字 + SemiBold。高度 28dp 下限保留。
- 行：54 / 66dp，18dp 内边距，图标裸钛灰，hairline 内缩 60dp；当前行用 ink 600 + 勾选，不用颜色。
- 工具栏：44dp 玻璃圆钮；次级页返回键为玻璃圆钮；首页品牌胶囊为玻璃，连接动作为墨玻璃。
- 底栏：玻璃胶囊，选中项 tile 胶囊 + ink 图标 / 标签，未选中 titanium；去掉琥珀。
- 底栏上方渐隐层从 120dp / 不透明改为 72dp / 最高 0.55 air，让内容仍从玻璃下经过。
- 图表：活动柱状图放入 tile 井（圆角 16），下行 ink、上行 titanium-2，3 条 hair 横线，无 jade。
- 状态胶囊：8dp 圆角、tile 底、titanium 字；当前配置胶囊 ink 底 + surface 字。

## 6. 页面映射

| 页面 | 关键改动 |
| --- | --- |
| 首页 | 顶栏品牌玻璃胶囊 + 墨玻璃连接胶囊 + 玻璃更多圆钮；Hero 数字 56 等宽墨色；活动 / 网络 / 内核改内容卡；柱状图换 ink / titanium |
| 代理 | 大标题 + 玻璃提供者圆钮；搜索玻璃胶囊；地区 chips 选中墨底白字；策略组内容卡；类型 / 地区 8dp 胶囊；延迟三档 jade / titanium / ember；当前节点 ink + 勾选；“全部测速”玻璃胶囊 |
| 配置 | 大标题 + 玻璃导入圆钮；配置内容卡；当前配置 ink + 勾选；操作按钮改墨玻璃 / 玻璃胶囊；删除 ember |
| 连接 | 大标题 + “全部断开” ember 文本；搜索 / 筛选 chips；连接内容卡；详情玻璃 sheet；关闭 ember |
| 设置 Hub | 大标题 + 分组内容卡；行 54dp；图标裸钛灰；Switch 墨色 |
| 设置分区 | 返回玻璃圆钮；标题 32；表单行内容卡；保存按钮玻璃胶囊 |
| 日志 | 返回玻璃圆钮 + 玻璃动作圆钮；等级 chips 墨底选中；流开启 jade 圆点；日志内容卡 + 等宽 12–13sp；等级色 |
| 规则 | 返回玻璃圆钮；搜索；类型 chips；规则行内容卡；类型 8dp 胶囊；禁用 titanium-2；错误 ember |
| YAML 编辑器 | 返回 / 动作玻璃圆钮；代码内容卡；等宽；单色语法（键 ink 600、字符串 titanium、字面量 ink、注释 titanium-2、错误 ember）；查找高亮 ink 12% |
| 应用分流 | 返回玻璃圆钮；搜索；模式 chips；应用行内容卡；Checkbox 墨色 |
| 提供者 | 返回玻璃圆钮；列表内容卡；动作图标墨色；进度圈墨色 |

## 6.1 已定决策

- 连续圆角：Compose BOM 2026.12.00 无 `ContinuousRoundedCornerShape`，使用 `RoundedCornerShape`，半径不变。
- 信息架构：保留现有动作与筛选，只换外观；页面表中的单数写法按“现有动作逐个换成玻璃 / 胶囊”理解。
- 构建：仓库无 `.cnb.yml`，构建前需确认 cnb 登录与流水线；不新增 CI 配置。
- 参考材料：以本规格为唯一依据，参考图不提交。
- 外围文档：README、`docs/architecture.md` 一并更新；首页 logo 用 ink 着色。

## 7. 实施顺序

1. `:design`：token、Theme、Shape、Type、AirBackground、ContentSurface / GlassSurface / InkGlassSurface、CapsuleChip、ScreenComponents、SoftShadow；更新 `DesignTokenTest`。
2. 导航：FloatingNavigationBar、NavHost 底部渐隐。
3. 首页。
4. 代理、配置、连接。
5. 设置 Hub 与 6 个分区、应用分流。
6. 日志、规则、YAML 编辑器、提供者。
7. 重写 `DESIGN.md`。
8. cnb 构建 + 单元测试，持续修复。
9. critic 复核 diff，修复确认问题。

## 8. 验证

- `DesignTokenTest` 断言新亮 / 暗色值。
- `ArchitectureTest` 保持通过（颜色仍只在 `:design`）。
- `./gradlew testDebugUnitTest assembleDebug` 在 cnb 云端执行，记录实际结果。
- 已知无法本机运行模拟器，视觉效果以组件规则与 token 断言保证；截图更新留待有设备时。

## 9. Known Issues / Limitations

- Compose 没有背景折射 / 采样玻璃；玻璃用半透明填充 + 高光边 + 阴影近似。内容从底栏下经过时，对比度依赖 0.62 填充。
- Android 系统字体不是 SF Pro / PingFang，字号按平台度量微调。
- 延迟 200–500 ms 与日志 warning 共用 ember / titanium 语义，靠字重区分。
- 底部渐隐层保留 0.55 上限，不完全移除，以保护底栏文字可读性。
