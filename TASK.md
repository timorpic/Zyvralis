# TASK.md — 当前任务与交接

## Current task

- **Task**: 应用更新检查。
- **Status**: `COMPLETED`。
- **Git branch**: `main`。
- **Goal and acceptance criteria**:
  - 设置 → 内核「检查更新」调用 GitHub Releases API 获取最新版本。
  - 比较 `tag_name` 与 `BuildConfig.VERSION_NAME`，展示更新说明。
  - 有新版本时打开 Release 下载页；无更新或失败时给出明确提示。
  - 版本比较有单元测试。

## Verification

- 新增 `UpdateRepository`：请求 `/releases/latest`，解析 `tag_name`、`body`、`html_url`。
- 设置页「内核 → 版本与状态」新增「检查更新」，结果用弹窗展示。
- `UpdateRepositoryTest` 覆盖新版、同版、旧版与异常标签。
- Release API 返回结构已用 `gh api` 核对。
- CI run `47822492077`（commit `9737dcb`）全绿：单元测试与 Debug APK 构建通过。

## Completed

- 开源准备：GPL-3.0 许可与第三方声明、历史重写、公开仓库、旧 Release/tag 清理、PR CI、英文 README、截图、Dependabot PR 处理。
