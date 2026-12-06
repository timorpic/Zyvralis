# hopLink 发布说明

正式签名的 Release 构建，可覆盖升级同签名的版本。

## 本次更新

- 订阅配置新增流量/到期信息，可按单个订阅设置或关闭自动更新。
- 覆写支持 `prepend-` / `append-` 增补规则、节点与策略组；规则页可启用/禁用单条规则。
- 设置新增控制器端口/密钥/局域网访问与混合端口；快捷设置提供 hopLink 磁贴。
- 应用分流可选择系统应用；TUN 增加 UDP 超时；重新启用平板双栏并收紧列表卡片高度。
- 仅支持 Android 16（API 36）及以上；新增繁體中文与 Android TV 启动入口。

## 安装

```bash
adb install -r hoplink-arm64-v8a.apk
```

32 位设备请安装 `hoplink-armeabi-v7a.apk`；架构可用 `adb shell getprop ro.product.cpu.abi` 确认。
