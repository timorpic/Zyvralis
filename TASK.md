# TASK.md — 当前任务与交接

## Current task

- **Task**: 间距与字号收口到 `NativeTokens`：删除第二个间距对象文件，字号回到 `NativeTokens.Type` 档位。
- **Status**: `COMPLETED`。
- **Git branch**: `main`。
- **Goal and acceptance criteria**:
  - `design/.../theme/` 下旧的间距对象文件已删除且不留别名；`NativeTokens.Space` 是唯一间距来源，源码里不再引用旧对象（含注释）。
  - 间距数值零变化：重复成员改写为既有 token，独有值新增 3 个 Space 成员（`inlineGap` 8、`rowPad` 10、`floatingBarInset` 100）。
  - `app/` 里的字号回到 `NativeTokens.Type` 档位，UI 调用面不再留固定字号的 `.copy(fontSize = …)` 覆盖（首页 figures 的内容驱动缩放除外）；`Type.kt` 的 Material 角色映射保留。

## Verification

- `./gradlew :design:compileDebugKotlin` → BUILD SUCCESSFUL，退出码 0。
- `./gradlew :design:lintDebug` → BUILD SUCCESSFUL，退出码 0。
- `./gradlew :app:compileDebugKotlin` → BUILD SUCCESSFUL，退出码 0（仅既有弃用与未用返回值告警）。需本地 `core/libs/hoplink-core.aar`，由 `core/build.sh libs` 生成（59s）。
- 三条命令均以 `--no-daemon` 执行，JDK 21 / Android SDK（`platforms;android-37.2`、`build-tools;37.0.0`）/ NDK `28.2.13676358` 放在 `/tmp/tc`，只用环境变量注入，未写 `local.properties`。最后两处改动仅是注释与导入顺序，不影响编译结果。
- 源码引用检查：在 `app/ service/ data/ common/ design/` 的 `*.kt` 里 grep 旧的间距对象名 → 无匹配（184 处调用行已改写为 `NativeTokens.Space`）。
- 改动文件：`design/.../theme/`（`NativeTokens.kt`、`Shape.kt`、新增 `FloatingBarInsets.kt`、删除旧间距对象文件）、`design/.../component/{ScreenComponents,AdaptiveTwoColumn}.kt`、`app/.../ui/feature/{connections,editor,home,logs,profiles,providers,proxy,rules,settings}/…`、`app/.../ui/common/AppIcon.kt`。

## Completed

- 间距与字号收口：旧间距对象的 6 个重复成员改指 `NativeTokens.Space`，3 个独有值升为 Space 成员（`inlineGap`/`rowPad`/`floatingBarInset`），`snackbarAboveFloatingBar()` 移到 `FloatingBarInsets.kt`；`ConnectionsScreen` 的 12sp 下拉标签回到 `labelMedium`（13sp），首页品牌胶囊改用新增 `Type.toolbarPill`（DESIGN.md「Toolbar pill」16pt/600），YAML 编辑器等宽样式取自 `Type.caption`，figures 的内容驱动缩放保留。
- 圆角统一到 `NativeTokens.Radius`：`Shape.kt` 的 small/medium/large/extraLarge 改引 token；7 处 app 字面量按意图映射（4dp/6dp 行内徽标 → `ribbon`；Home 下拉菜单 20dp → `panel`）。
- 应用更新检查：设置 → 内核「检查更新」，调用 GitHub Releases API，展示更新说明并跳转下载页；单元测试覆盖版本比较。
- 开源准备：GPL-3.0 许可与第三方声明、历史重写、公开仓库、旧 Release/tag 清理、PR CI、英文 README、截图、Dependabot PR 处理。
