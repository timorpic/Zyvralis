# hopLink 发布说明

Debug 签名构建，用于真机验收；正式签名尚未配置。

## 本次更新

- 随 APK 内置 GeoIP/GeoSite 数据，首次连接不再依赖 GitHub 下载，离线可用。
- 配置解析前安装 socket protect 钩子，避免解析期间的网络请求被 TUN 截断。
- 修复含 GEOIP/GEOSITE 规则的订阅首次启动失败（`can't download MMDB`）。
- 使用 mihomo 的 `cmfa` 构建标签，TUN 启动不再尝试读取 `/data/system/packages.xml`。
- 显式关闭 embed 模式，保留 External Controller 的配置修改与 Geo 更新接口。
- 修复暗色模式下选中配置卡文字不可读：卡片、按钮、标签、徽章与编辑器高亮统一使用主题色。

## 功能

- **内核**：mihomo v1.19.34 以 gomobile AAR 在进程内运行，VpnService 建立 TUN 并交接 fd；External Controller 仅监听 `127.0.0.1`，Secret 运行时生成。
- **首页**：内核状态、当前配置、规则/全局/直连模式、策略组概览、快捷重载与测速；不展示流量卡片与曲线。
- **代理**：Selector/URL-Test/Fallback/Load-Balance 等策略组、节点切换、单组与全部测速、搜索、地区筛选、延迟排序。
- **配置**：URL/本地 YAML 导入、多配置切换、重命名、删除、手动更新、每 6 小时自动更新；更新失败保留原配置。
- **连接**：实时列表、应用名称与图标、目标、上下行、规则、代理链、时长、搜索与筛选、详情、关闭单条或全部。
- **日志**：内核实时日志、等级筛选、搜索、自动滚动、复制、导出。
- **规则**：只读列表、搜索、类型筛选、命中数。
- **设置**：主题、语言（跟随系统/简体中文/English）、通知状态、开机自启、允许局域网、IPv6、应用分流、DNS 摘要、日志级别、内核重启、GeoIP/GeoSite 更新、缓存清理、配置备份与恢复。
- **YAML 编辑器**：行号、语法高亮、查找跳转、多行缩进、YAML 与内核双层校验、保存备份与回滚。

## 构建与安装

GitHub Actions 构建 `app-debug.apk`（双 ABI，Debug 签名），并附加到本 Release：

```bash
adb install -r hoplink-debug.apk
```

## 已知限制

- 尚未完成真机验收，VPN 启停、流量、应用分流与开机自启需按 `docs/testing.md` 验证。
- 配置覆写通过 YAML 编辑器完成，无独立覆写表单。
- URL 订阅配置的本地编辑会被下次订阅更新覆盖。
- 内核随应用版本发布，不提供独立内核下载更新。
- 内核开启进程解析以显示连接所属应用；无法解析或不可见的包显示进程名与字母占位图标。
- `cmfa` 构建使用配置自带 DNS，未配置 nameserver 的配置可能无法解析。
