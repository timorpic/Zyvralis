# ROADMAP.md — 项目计划

## Stage goals

1. Phase 1 项目基础：Gradle 工程、设计系统、导航、五个 Tab 的页面骨架（真实可编译）。
2. Phase 2 内核接入：mihomo AAR 构建、VpnService、启停生命周期、External Controller 通信、状态同步。
3. Phase 3 核心代理：首页真实状态、策略组/节点切换、延迟测试、Rule/Global/Direct。
4. Phase 4 配置管理：URL/文件导入、多配置、切换、手动与自动更新。
5. Phase 5 连接与日志：实时连接列表与详情、关闭连接、实时日志与筛选。
6. Phase 6 高级功能：DNS 设置、规则浏览、YAML 编辑器、配置覆写、GeoIP/GeoSite 更新。
7. Phase 7 测试与优化：cnb 流水线出 APK、性能与生命周期验证、UI 适配。

## Milestones

- M1：cnb 流水线可产出 Debug APK（Phase 1 完成）。
- M2：真机 VPN 启停可用，首页状态来自内核（Phase 2-3）。
- M3：订阅导入与切换可用（Phase 4）。
- M4：连接与日志页面接入真实 API（Phase 5）。
- M5：高级功能与优化完成（Phase 6-7）。

## Long-term plan

- 内核版本可更新（可靠来源时）。
- 配置编辑器增强（校验、备份恢复）。
- 更多平台能力适配（IPv6、应用分流、局域网）。
