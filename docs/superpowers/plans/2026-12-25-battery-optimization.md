# Battery Optimization Implementation Plan

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [x]`) syntax for tracking.

**Goal:** 去掉 VPN 后台无效唤醒，并把首页与连接页的轮询改成内核 WebSocket 推送。

**Architecture:** 在 core 模块新增基于 OkHttp WebSocket 的 `MihomoStreamClient`，封装 `/traffic` 与 `/connections` 推送；data 仓库暴露 Flow，ViewModel 在页面可见期间收集；`ProxyVpnService` 的通知流量线程按屏幕状态暂停。

**Tech Stack:** Kotlin、OkHttp WebSocket、kotlinx-serialization、kotlinx-coroutines Flow、Compose lifecycle。

**Spec:** `docs/superpowers/specs/2026-12-25-battery-optimization-design.md`

## Global Constraints

- 不新增第三方依赖。
- 不修改 Go 内核与 AAR。
- 本机不执行编译/构建，验证以单元测试与 CI 为准。
- 保持现有文案与设置项，不新增用户配置。

## Review Focus

- 熄屏瞬间与亮屏瞬间的通知线程唤醒/恢复是否无死锁、无泄漏。
- WebSocket 断开、VPN 停止或页面暂停时是否及时取消收集并关闭 socket。
- 内核 `/traffic` 与 `/connections` 鉴权头是否与 REST 客户端一致。

---

### Task 1: 动态通知按屏幕状态暂停

**Files:**
- Modify: `service/src/main/java/cool/swise/zyvralis/service/ProxyVpnService.kt`

**Interfaces:**
- Produces: `startTrafficUpdates()` 在 `PowerManager.isInteractive == false` 时等待，`ACTION_SCREEN_ON/OFF` 唤醒；`stopTrafficUpdates()` 同时 `notifyAll`。

- [x] 注册/注销屏幕开关广播，在 `onCreate`/`onDestroy` 中管理。
- [x] `startTrafficUpdates` 循环先判断屏幕交互状态，熄屏时 `wait()`，亮屏后立即刷新一次再按 5 秒间隔刷新。
- [x] 检查线程中断与 `stopTrafficUpdates` 不会遗留等待。

### Task 2: 首页 Hero 计时绑定生命周期

**Files:**
- Modify: `app/src/main/java/cool/swise/zyvralis/ui/feature/home/HomeScreen.kt`

**Interfaces:**
- 使用 `LifecycleResumeEffect(startedAt)` 启动计时协程，`onPauseOrDispose` 取消。

- [x] 将 `LaunchedEffect(startedAt)` 改为 `LifecycleResumeEffect(startedAt)` + `rememberCoroutineScope()`。
- [x] 确认 `startedAt == null` 时不启动计时。

### Task 3: `/traffic` WebSocket 与首页改造

**Files:**
- Create: `core/src/main/java/cool/swise/zyvralis/mihomo/MihomoStreamClient.kt`
- Modify: `core/src/main/java/cool/swise/zyvralis/mihomo/MihomoModels.kt`
- Modify: `app/src/main/java/cool/swise/zyvralis/di/MihomoModule.kt`
- Modify: `data/src/main/java/cool/swise/zyvralis/data/repository/ProxyRepository.kt`
- Modify: `app/src/main/java/cool/swise/zyvralis/ui/feature/home/HomeViewModel.kt`
- Test: `core/src/test/java/cool/swise/zyvralis/mihomo/TrafficResponseTest.kt`

**Interfaces:**
- `data class TrafficResponse(val up: Long, val down: Long, val upTotal: Long, val downTotal: Long)`（JSON 字段 `up`/`down`/`upTotal`/`downTotal`）。
- `MihomoStreamClient.traffic(): Flow<TrafficResponse>`
- `MihomoStreamClient.connections(intervalMs: Long = 1000L): Flow<ConnectionsResponse>`
- `ProxyRepository.trafficStream(): Flow<TrafficResponse>`

- [x] 新增 `TrafficResponseTest` 覆盖 JSON 字段解析与缺省值。
- [x] 实现 `MihomoStreamClient`：解析端点、`Authorization: Bearer` 头、`callbackFlow` 中建立 WebSocket，`awaitClose` 关闭。
- [x] 在 `MihomoModule` 提供单例 `MihomoStreamClient`，与 `MihomoApiClient` 共用端点解析。
- [x] `ProxyRepository` 注入 `MihomoStreamClient`，提供 `trafficStream()`，移除 `trafficTotals()`。
- [x] `HomeViewModel` 可见期间收集 traffic 流并更新速率/历史；完整快照改为每 15 秒一次；保留重连退避 2 秒。

### Task 4: 连接页改用 `/connections` WebSocket

**Files:**
- Modify: `data/src/main/java/cool/swise/zyvralis/data/repository/ConnectionRepository.kt`
- Modify: `app/src/main/java/cool/swise/zyvralis/ui/feature/connections/ConnectionsViewModel.kt`

**Interfaces:**
- `ConnectionRepository.connectionsStream(intervalMs: Long = 1000L): Flow<List<ConnectionUi>>`
- `ConnectionsViewModel.startPolling()` 收集上述流，断线后 2 秒重连，`stopPolling()` 取消。

- [x] `ConnectionRepository` 注入 `MihomoStreamClient`，复用 `toUi` 映射并切到 `Dispatchers.IO`。
- [x] `ConnectionsViewModel` 用流收集替换每秒 HTTP 轮询，保留 `refresh()` 手动刷新。

### Task 5: 验证与记录

**Files:**
- Modify: `TASK.md`

- [x] 检查 `git diff`，确认无未使用导入/函数。
- [x] 通过 critic 审查。
- [x] 记录任务状态与验证结论。
