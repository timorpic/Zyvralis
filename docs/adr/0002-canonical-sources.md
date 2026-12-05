# ADR 0002：控制器、设置与格式化的单一来源

- 状态：已接受
- 日期：2026-12-05

## 背景

External Controller 的地址与密钥曾在五个仓库里各自通过 `api.configure(...)` 写入；设置页用十五级 `combine` 拼装同一批持久化值，并在单项 Flow 与界面状态里重复默认值；启动、重载与校验各自重复读取同一组设置并组装运行 YAML；时间格式化存在三份不同实现。

## 决策

- `MihomoApiClient` 构造时接收 `suspend () -> ControllerEndpoint`，每次请求解析端口与密钥。Hilt 只在 `app` 的 `MihomoModule` 里提供该解析器；仓库不再配置客户端。
- `SettingsStore.snapshot: Flow<AppSettings>` 是持久化设置的唯一聚合来源，单项 Flow 由它派生并做 `distinctUntilChanged`。设置页直接渲染该快照。
- 设置页的纯持久化写入直接调用 `SettingsStore`；`SettingsRepository` 只保留需要编排的行为（在线 patch、订阅调度、导入导出、Geo 操作）。
- `RuntimeConfigFactory` 统一读取设置并组装运行 YAML；启动、重载与配置校验共用。
- 用户可见文案统一走 `common` 的 `t()`；时间与流量格式化统一在 `common/Formatters.kt`。
- 颜色只在 `design` 定义。`ArchitectureTest` 扫描其余模块源码，出现 `Color(0x` 或日期格式化实现即失败。

## 后果

- 控制器端点每次请求解析一次设置，DataStore 在内存中缓存读取，代价可忽略；换来的是没有隐藏的可变全局配置。
- `SettingsRepository` 变薄，设置页与存储之间的调用链少一层。
- 架构约束进入单元测试，随 `testDebugUnitTest` 在每个模块执行。
