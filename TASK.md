# TASK.md — 当前任务与交接

## Current task

- **Task**: 发布 v2026.12.75。
- **Status**: `COMPLETED`。
- **Git branch**: `main`。
- **Goal and acceptance criteria**:
  - 版本号 `20261275` / `2026.12.75`。
  - Release 附件包含 arm64-v8a 与 armeabi-v7a APK。
  - 发布说明包含「检查更新」与「开源许可」入口。

## Verification

- Actions `47825175912` 全绿（build 9m21s）。
- Release：https://github.com/timorpic/hopLink/releases/tag/v2026.12.75
- 附件：`hoplink-arm64-v8a.apk`（49,538,670 字节）、`hoplink-armeabi-v7a.apk`（49,891,976 字节）。
- 发布说明无安装章节。

## Completed

- 应用更新检查：设置 → 内核「检查更新」，调用 GitHub Releases API，展示更新说明并跳转下载页；单元测试覆盖版本比较。
- 开源准备：GPL-3.0 许可与第三方声明、历史重写、公开仓库、旧 Release/tag 清理、PR CI、英文 README、截图、Dependabot PR 处理。
