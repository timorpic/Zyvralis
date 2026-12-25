# 后台与轮询耗电优化设计

## 目标

在不改变用户可见刷新体验的前提下，去掉 VPN 运行期间的无效后台唤醒，并降低亮屏轮询的请求数量与解析成本。

## 现状问题

1. `ProxyVpnService.startTrafficUpdates` 默认开启动态通知，每 5 秒新建一次 `/traffic` HTTP 请求并更新通知；熄屏期间仍持续运行。
2. `HomeScreen` 的 Hero 计时 `LaunchedEffect` 未绑定生命周期，页面退到后台后仍每秒唤醒。
3. `HomeViewModel` 每 1 秒调用 `/connections` 获取流量总量，每 3 秒调用 `/proxies`、`/connections`、`/configs`、`/version` 获取完整快照。
4. `ConnectionsViewModel` 每 1 秒新建 HTTP 请求拉取 `/connections` 并解析全部连接。

## 决策

- 动态通知按屏幕状态启停：熄屏暂停流量刷新线程，亮屏立即恢复，不新增设置项。
- 首页速率数据改用内核 `/traffic` WebSocket（每秒推送 `up`/`down`/`upTotal`/`downTotal`），完整快照降为 15 秒一次。
- 连接页改用内核 `/connections?interval=1000` WebSocket 推送，断开后自动重连。
- 保留 `find-process-mode: always`，因为连接页应用名与 PROCESS-NAME 规则依赖它。
- 不新增依赖，WebSocket 使用现有 OkHttp。

## 验收标准

- 熄屏期间 `zyvralis-traffic` 线程不发起请求、不更新通知；亮屏后 5 秒内恢复通知流量显示。
- 首页退到后台后计时协程停止，回到前台立即恢复。
- 首页可见时每秒流量速率仍实时更新，策略组/模式等快照信息在 15 秒内刷新。
- 连接页可见时仍每秒刷新连接列表，页面暂停后 WebSocket 断开。
- 单元测试覆盖 `/traffic` 帧解析；CI 的 `Unit tests` 与 `Assemble debug APK` 通过。
