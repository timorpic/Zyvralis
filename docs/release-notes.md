# hopLink 发布说明

正式签名的 Release 构建，可覆盖升级同签名的版本。

## 本次更新

- 底栏后方增加画布渐隐，白色卡片不再从半透明底栏下透出。
- 底栏下移到系统安全区内，不再显得悬得过高。
- 玻璃面板阴影裁剪到外侧，面板内部保持均匀半透明。

## 安装

```bash
adb install -r hoplink-arm64-v8a.apk
```

32 位设备请安装 `hoplink-armeabi-v7a.apk`；架构可用 `adb shell getprop ro.product.cpu.abi` 确认。
