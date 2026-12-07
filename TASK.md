# TASK.md — 当前任务与交接

## Current task

- **Task**: 开源准备。
- **Status**: `COMPLETED`。
- **Git branch**: `main`。
- **Goal and acceptance criteria**:
  - 补齐 GPL-3.0 许可证、版权声明与第三方组件声明。
  - 移除第三方参考图及全部历史记录。
  - 补齐贡献、安全与 Issue/PR 模板。
  - 将内部工作记录清理为可公开版本。
  - 构建与发布文档改为面向贡献者。

## Verification

- 仓库已公开：https://github.com/timorpic/hopLink；GitHub 识别为 GPL-3.0。
- `LICENSE`、`NOTICE`、`THIRD-PARTY-NOTICES.md`、`LICENSES/`、`CONTRIBUTING.md`、`SECURITY.md` 与 `.github/` 模板已写入。
- 全历史已移除 `desi.png` 与 `docs/native-reference.jpg`。
- 旧 Release 与标签已删除，仅保留 `v2026.12.74`；发布说明已移除安装章节。
- 已启用 private vulnerability reporting、Dependabot alerts、secret scanning 与 push protection；fork PR 需审批。
- `core/go.sum` 已提交，`gomobile` 固定为 `v0.0.0-20261202152028-1141fba19917`。
- 已新增 PR CI（`.github/workflows/ci.yml`）与英文 README。
- README 已加入 `docs/screenshots/` 下的 5 张产品截图。
- 设置页「高级 → 规则与数据」新增「开源许可」入口。
- 应用图标与 `tv_banner.xml` 为维护者自制素材。
- 已合并 Dependabot 的 setup-go v7、setup-java v6、checkout v7、action-gh-release v3 与 compress 1.18.7；gradle/actions 暂留 v4。
- PR CI `47817869265`（`11b87b5`）全绿：单元测试与 Debug APK 构建通过。

## Follow-ups

- 补充商店/发布页截图（README 已使用产品截图）。
- 如需隐藏提交邮箱，可改为 GitHub noreply 后重写历史。
- 如需签名标签，重新签名 `v2026.12.74`。
