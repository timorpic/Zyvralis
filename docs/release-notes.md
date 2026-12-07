# hopLink 发布说明

正式签名的 Release 构建，可覆盖升级同签名的版本。

## 本次更新

- 顶层 `proxies` 含 Tailscale 节点时，按 `fake-ip-filter-mode` 自动补齐 real-ip 条目（blacklist 域名、rule 规则），修复节点反复生成 nodekey、无法登录的问题。
- 自动补充只作用于运行时配置，不改写订阅、配置文件与覆写。

## 安装

```bash
adb install -r hoplink-arm64-v8a.apk
```

32 位设备请安装 `hoplink-armeabi-v7a.apk`；架构可用 `adb shell getprop ro.product.cpu.abi` 确认。
