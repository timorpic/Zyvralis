# TASK.md — 当前任务与交接

## Current task

- **Task**: 发布 v2026.12.76。
- **Status**: `COMPLETED`。
- **Git branch**: `main`。
- **Goal and acceptance criteria**:
  - 版本号 `20261276` / `2026.12.76`。
  - Release 附件包含 arm64-v8a 与 armeabi-v7a APK。
  - 发布说明覆盖本周期用户可见变更。

## Verification

- Actions `47983759107` 全绿（build 9m18s）。
- Release：https://github.com/timorpic/hopLink/releases/tag/v2026.12.76
- 附件：`hoplink-arm64-v8a.apk`（49,537,278 字节）、`hoplink-armeabi-v7a.apk`（49,890,884 字节）。
- 标签 `v2026.12.76` 为签名注解标签。

## Completed

- 依赖安全：`github.com/insomniacslk/dhcp` 升到 `v0.0.0-20260719225207-c76316d4aa82`，关闭 Dependabot 高危告警 #2（PR #7，CI 全绿）。
- 间距与字号收口：旧间距对象的 6 个重复成员改指 `NativeTokens.Space`，3 个独有值升为 Space 成员（`inlineGap`/`rowPad`/`floatingBarInset`），`snackbarAboveFloatingBar()` 移到 `FloatingBarInsets.kt`；`ConnectionsScreen` 的 12sp 下拉标签回到 `labelMedium`（13sp），首页品牌胶囊改用新增 `Type.toolbarPill`（DESIGN.md「Toolbar pill」16pt/600），YAML 编辑器等宽样式取自 `Type.caption`，figures 的内容驱动缩放保留。
- 圆角统一到 `NativeTokens.Radius`：`Shape.kt` 的 small/medium/large/extraLarge 改引 token；7 处 app 字面量按意图映射（4dp/6dp 行内徽标 → `ribbon`；Home 下拉菜单 20dp → `panel`）。
- 应用更新检查：设置 → 内核「检查更新」，调用 GitHub Releases API，展示更新说明并跳转下载页；单元测试覆盖版本比较。
- 开源准备：GPL-3.0 许可与第三方声明、历史重写、公开仓库、旧 Release/tag 清理、PR CI、英文 README、截图、Dependabot PR 处理。
