# Air 视觉重设 Implementation Plan

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development (recommended) or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** 把 Zyvralis 全部界面从 Native（暖白 + 琥珀 + 玻璃内容卡）切换到 Air（冷色空气底 + 墨色内容卡 + 玻璃控件），并重写 `DESIGN.md`。

**Architecture:** 先改 `:design` 的 token 与材质组件，再把导航和 10 个页面逐个换成新组件，最后重写设计文档。页面只消费组件，不新增颜色字面量。

**Tech Stack:** Kotlin、Jetpack Compose、Material 3、Hilt、Navigation Compose。

**Spec:** `docs/superpowers/specs/2026-12-13-air-redesign-design.md`

## Global Constraints

- 颜色只在 `:design` 定义；`app` 不出现 `Color(0x...)`（`ArchitectureTest` 强制）。
- 文案继续走 `t()`；不新增用户可见硬编码文案。
- 不改业务逻辑、数据层、导航结构；不新增依赖。
- 不使用 Apple 商标、Logo、图标、SF Symbols 字体或原业务素材。
- 不在本机执行编译 / 构建；构建放 cnb 云端（需登录）。
- 未经授权不 commit / push / tag / release；改动留在工作树。
- 每个任务结束跑一次 `testDebugUnitTest`（云端）或至少保证 Kotlin 编译面无未解析符号。

---

### Task 1: Air token、主题映射、类型与形状

**Files:**
- Rename: `design/src/main/java/cool/swise/zyvralis/design/theme/NativeTokens.kt` → `AirTokens.kt`
- Modify: `design/src/main/java/cool/swise/zyvralis/design/theme/Color.kt`
- Modify: `design/src/main/java/cool/swise/zyvralis/design/theme/Type.kt`
- Modify: `design/src/main/java/cool/swise/zyvralis/design/theme/Shape.kt`
- Modify: `design/src/test/java/cool/swise/zyvralis/DesignTokenTest.kt`

**Interfaces:**
- Produces: `object AirTokens` with `Light` / `Dark` `Palette`, `Radius`, `Space`, `Type`.
- Produces: `LightColorScheme` / `DarkColorScheme` mapped to ink/jade/ember.
- Produces: `successColor()` → jade, `warningColor()` → ember, `syntaxStringColor()` → titanium, `syntaxLiteralColor()` → ink.

- [ ] **Step 1: 重写 `AirTokens.kt`**

Palette 字段：`air, airIce, airSilver, airMint, surface, surfaceSolid, tile, ink, ink2, ink3, hairline, rim, jade, jadeWash, ember, glass, glassSolid, onInk, shadow`。值按 spec 4.1。`Radius = { ribbon=8, inner=12, tile=16, panel=26, hero=28, iconWell=10 }`。`Space` 按 spec 4.4（`panelGap=12`、`sectionGap=28`、`panelPad=16`、`heroPad=20`、`tabBar=62`、`toolbar=44`、`button=50`、`floatingBarInset=100`）。`Type` 按 spec 4.3。

- [ ] **Step 2: 重写 `Color.kt` 映射**

`primary=ink, onPrimary=surface, primaryContainer=ink, onPrimaryContainer=surface, secondary=jade, secondaryContainer=tile, onSecondaryContainer=ink2, background=air, surface=surfaceSolid, onSurface=ink, surfaceVariant=tile, onSurfaceVariant=ink2, outline=hairline, error=ember`。深色用 Dark palette，`onPrimary=air`。

- [ ] **Step 3: 重写 `Type.kt` 与 `Shape.kt`**

Typography 映射到新 `AirTokens.Type`；Shapes：`small=ribbon 8, medium=tile 16, large=panel 26, extraLarge=hero 28`。

- [ ] **Step 4: 更新 `DesignTokenTest`**

断言 Light：`air=0xFFF3F4F6`、`tile=0xFFF4F4F6`、`ink=0xFF111114`、`ink2=0xFF63636A`、`ink3=0xFF9C9CA3`、`jade=0xFF1A9E6F`、`ember=0xFFD9480F`。Dark：`air=0xFF0B0B0E`、`tile=0xFF26262B`、`ink=0xFFF5F5F7`、`ink2=0xFF9C9CA3`、`jade=0xFF45C08F`、`ember=0xFFFF7A45`。断言 `Radius.panel == 26.dp`、`Radius.inner == 12.dp`。

- [ ] **Step 5: 编译检查**

Run（cnb）：`./gradlew :design:compileDebugKotlin testDebugUnitTest`
Expected：PASS。

---

### Task 2: 材质与基础组件

**Files:**
- Create: `design/.../component/AirBackground.kt`（替代 `NativeAtmosphere.kt`）
- Create: `design/.../component/ContentSurface.kt`
- Create: `design/.../component/InkGlassSurface.kt`
- Create: `design/.../component/ContentCard.kt`（替代 `GlassCard.kt`）
- Create: `design/.../component/ContentWell.kt`
- Create: `design/.../component/ToolbarControls.kt`
- Modify: `design/.../component/GlassSurface.kt`
- Rename: `NativeShadow.kt` → `SoftShadow.kt`（`nativeShadow` → `softShadow`）
- Rename: `NativeFilterChip.kt` → `CapsuleChip.kt`（`NativeFilterChip` → `CapsuleChip`）
- Modify: `design/.../component/ScreenComponents.kt`

**Interfaces:**
- `AirBackground(modifier)`
- `ContentSurface(modifier, shape = MaterialTheme.shapes.large, contentColor, content)`
- `GlassSurface(modifier, shape = RoundedCornerShape(50), tint, contentColor, content)` — 仅控件
- `InkGlassSurface(modifier, shape = RoundedCornerShape(50), content)`
- `ContentCard(modifier, shape, contentColor, content)`
- `ContentWell(modifier, shape = RoundedCornerShape(AirTokens.Radius.tile), content)`
- `ToolbarCircle(icon, contentDescription, onClick, modifier)`；`BackCircle(onClick, contentDescription, modifier)`
- `CapsuleChip(selected, onClick, label, modifier)` — 选中 ink 底 surface 字；未选中 tile 底 titanium 字 + hairline
- `softShadow(shape, blur, offsetY, color)`

- [ ] **Step 1:** `AirBackground` 画 air 底 + 三处径向 wash（ice 上、silver 右、mint 左下），深色降 alpha。
- [ ] **Step 2:** `ContentSurface`：surface 0.90（深色 0.94）+ rim 0.5dp 渐变 + `softShadow(18, 8, black 5%)`。
- [ ] **Step 3:** `GlassSurface`：白 0.62（深色 `#2C2C30` 0.60）+ rim + 阴影；删除 `clear` 参数。
- [ ] **Step 4:** `InkGlassSurface`：ink 0.90 填充，`onInk` 文字。
- [ ] **Step 5:** `CapsuleChip`：28dp 下限、8dp 横内边距、13sp Medium；选中 ink/surface，未选中 tile/titanium + 0.5dp hairline。
- [ ] **Step 6:** `ScreenComponents`：`SectionCard` 用 `ContentCard`；`ScreenScaffold` 标题用 `largeTitle`，新增可选 `onBack: (() -> Unit)? = null` 渲染 `BackCircle`。
- [ ] **Step 7:** 编译检查（同 Task 1）。

---

### Task 3: 导航与底栏

**Files:**
- Modify: `app/.../ui/navigation/FloatingNavigationBar.kt`
- Modify: `app/.../ui/navigation/ZyvralisNavHost.kt`

**Interfaces:**
- Consumes: `GlassSurface`, `AirTokens`, `softShadow`.

- [ ] **Step 1:** 底栏改玻璃胶囊，选中 pill 用 `tile`，选中图标/标签 `ink`，未选中 `titanium`；按压 0.97。
- [ ] **Step 2:** `NativeAtmosphere` → `AirBackground`；底部渐隐层改 72dp、air 0 → 0.55。
- [ ] **Step 3:** 编译检查。

---

### Task 4: 首页

**Files:**
- Modify: `app/.../ui/feature/home/HomeScreen.kt`

- [ ] **Step 1:** 顶栏：品牌玻璃胶囊、更多玻璃圆钮；连接动作断开时 `InkGlassSurface`（“启动”），已连接时 `GlassSurface`（“停止” + jade 圆点），忙碌时玻璃胶囊 + 墨色进度圈。
- [ ] **Step 2:** Hero：eyebrow 15/600 titanium；计时 56/600 ink 等宽（长于 5 字符降 40）；状态 20/600；说明 15 titanium。
- [ ] **Step 3:** 活动卡改 `ContentSurface`（hero 28），图表放 `ContentWell` 16，柱状图下行 ink、上行 titanium2，3 条 hair 横线；stamps 用 caption/17。
- [ ] **Step 4:** 网络 / 内核列表改 `ContentSurface` 26，行高 54，hairline 内缩。
- [ ] **Step 5:** 编译检查。

---

### Task 5: 代理与提供者

**Files:**
- Modify: `app/.../ui/feature/proxy/ProxyScreen.kt`
- Modify: `app/.../ui/feature/providers/ProvidersScreen.kt`

- [ ] **Step 1:** `GlassCard` → `ContentCard`；提供者入口改 `ToolbarCircle`。
- [ ] **Step 2:** 地区 chips 用 `CapsuleChip` 默认选中态（ink/surface）。
- [ ] **Step 3:** `DelayBadge`：<200 jade、<500 titanium、≥500 ember；`TypeBadge`/`RegionLabel` 用 tile 底 + titanium 字 + 8dp。
- [ ] **Step 4:** 当前节点 ink + 勾选；“全部测速”玻璃胶囊 ink 字。
- [ ] **Step 5:** 提供者页列表内容卡、动作图标 ink、进度圈 ink、返回玻璃圆钮。
- [ ] **Step 6:** 编译检查。

---

### Task 6: 配置与连接

**Files:**
- Modify: `app/.../ui/feature/profiles/ProfilesScreen.kt`
- Modify: `app/.../ui/feature/connections/ConnectionsScreen.kt`

- [ ] **Step 1:** 配置页 `GlassCard` → `ContentCard`；导入按钮改 `InkGlassSurface` 或 `ToolbarCircle`；当前配置 ink + 勾选；删除 ember。
- [ ] **Step 2:** 连接页 `GlassCard` → `ContentCard`；筛选 chips 新选中态；关闭 / 全部断开 ember；详情 sheet 玻璃 28。
- [ ] **Step 3:** 编译检查。

---

### Task 7: 设置 Hub、6 个分区与应用分流

**Files:**
- Modify: `app/.../ui/feature/settings/SettingsScreen.kt`
- Modify: `app/.../ui/feature/settings/SettingsSections.kt`
- Modify: `app/.../ui/feature/settings/SettingsNetworkSection.kt`
- Modify: `app/.../ui/feature/settings/SettingsMetaSection.kt`
- Modify: `app/.../ui/feature/settings/SettingsController.kt`
- Modify: `app/.../ui/feature/settings/SettingsRows.kt`
- Modify: `app/.../ui/feature/settings/SplitTunnelScreen.kt`

- [ ] **Step 1:** Hub 与分区卡片改 `ContentCard`；行图标裸 titanium；Switch 墨色；返回改 `BackCircle`。
- [ ] **Step 2:** 端口 / 表单等 `Button` 改玻璃胶囊或墨玻璃；危险动作 ember。
- [ ] **Step 3:** 应用分流：搜索玻璃胶囊、模式 chips、应用行内容卡、Checkbox 墨色、返回圆钮。
- [ ] **Step 4:** 编译检查。

---

### Task 8: 日志、规则、YAML 编辑器

**Files:**
- Modify: `app/.../ui/feature/logs/LogsScreen.kt`
- Modify: `app/.../ui/feature/rules/RulesScreen.kt`
- Modify: `app/.../ui/feature/editor/YamlEditorScreen.kt`

- [ ] **Step 1:** 日志：返回 / 动作圆钮、等级 chips、流开启 jade 圆点、日志内容卡、等宽 12–13sp、等级色（debug titanium2 / info ink / warning ember / error ember）。
- [ ] **Step 2:** 规则：返回圆钮、搜索、类型 chips、规则内容卡、类型 8dp 胶囊、禁用 titanium2、错误 ember。
- [ ] **Step 3:** 编辑器：返回 / 动作圆钮、代码 `ContentSurface`、单色语法（键 ink 600、字符串 titanium、字面量 ink、注释 titanium2、错误 ember）、查找高亮 ink 12%。
- [ ] **Step 4:** 编译检查。

---

### Task 9: 重写 DESIGN.md

**Files:**
- Modify: `DESIGN.md`

- [ ] **Step 1:** 按 spec 重写为 Air 规范：frontmatter token、主题、色板、语义色、字体、圆角、材质三层、组件、页面蓝图、Do/Don't、实现说明与已知限制。
- [ ] **Step 2:** 确认文档中的 token 值与 `AirTokens` 一致。

---

### Task 10: 云端构建、测试与复核

**Files:** 无新增。

- [ ] **Step 1:** cnb 登录（用户授权），运行 `./gradlew testDebugUnitTest assembleDebug`。
- [ ] **Step 2:** 失败持续修复，直到全绿。
- [ ] **Step 3:** critic 复核 diff，修复确认的 critical / high 问题。
- [ ] **Step 4:** 更新 `TASK.md`、`TODO.md`，记录实际结果与限制。

---

## Review Focus

1. 深色模式下墨玻璃主按钮的文字对比（`onInk` 必须随明暗切换）。
2. 底栏内容从玻璃下经过时，长列表最后一行是否被遮挡（`floatingBarInset` 与渐隐层）。
3. 选中 chip / 当前节点在浅色下的对比度（ink 底 surface 字）。
4. 延迟三档在浅色与深色下是否可区分（jade / titanium / ember）。
5. 窄屏 360dp 下 56sp 计时数字是否溢出。
