# hopLink 发布说明

正式签名的 Release 构建，可覆盖升级同签名的版本。

## 本次更新

- 最低支持版本下调到 Android 13（API 33），Android 13 及以上设备均可安装。
- 恢复 Android 14 以下的前台服务与快捷磁贴兼容处理；功能与 `v2026.12.67` 一致。

## 安装

```bash
adb install -r hoplink-arm64-v8a.apk
```

32 位设备请安装 `hoplink-armeabi-v7a.apk`；架构可用 `adb shell getprop ro.product.cpu.abi` 确认。
