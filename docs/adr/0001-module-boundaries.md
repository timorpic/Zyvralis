# ADR 0001：多模块边界

- 状态：已接受
- 日期：2026-12-05

## 背景

工程原为单 Gradle 模块 `app`，`ui`、`data`、`mihomo`、`service`、`design` 只靠包路径约定分层。编译器无法阻止反向依赖或跨层直接访问，模块职责与实际依赖容易继续漂移。

## 决策

拆为六个 Gradle 模块，依赖方向固定为：

```
app -> design, common, core, service, data
data -> core, common, service
service -> core, common
core -> common
design、common 不依赖业务模块
```

- `app`：Compose 页面、ViewModel、导航、`MainActivity`、应用启动类、`BootReceiver`、Hilt 组合根与应用资源。
- `data`：仓库、设置存储、订阅调度、运行配置组装。
- `service`：`ProxyVpnService`、隧道旁路路由、通知；服务声明与前台服务权限归本模块。
- `core`：Go 桥接、mihomo External Controller 客户端、配置与运行 YAML、订阅下载、Geo 数据；`gomobile` 产物由本模块消费。
- `common`：国际化、格式化、隧道相关共享常量。
- `design`：设计 Token 与共享 Compose 组件。

模块依赖图是编译期约束：任何跨模块引用都必须显式声明依赖，反向依赖无法通过编译。

## 后果

- 内核 AAR 的构建与消费都归 `core`：`core/build.sh` 输出 `core/libs/zyvralis-core.aar`，CI 在 Gradle 之前执行 `cd core && ./build.sh libs`。
- 新增 5 个 `build.gradle.kts`，构建配置略有重复；换来的是可执行的模块边界。
- `data -> service` 仍存在，因为 `ProxyRepository` 负责启动和停止隧道；`service` 不反向依赖 `data`，避免了环。

## 备选方案

- 保持单模块并用静态检查约束包依赖：能发现部分问题，但无法阻止新增的直接引用，约束强度不足。
- 只拆 `ui` 与 `core`：`data` 与 `service` 仍共享 `app` 的类路径，重复实现会继续扩散。
