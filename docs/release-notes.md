# hopLink 发布说明

正式签名的 Release 构建，可覆盖升级同签名的版本。

## 本次更新

- 卡片改为液态玻璃，首页右上角操作改为悬浮胶囊。
- 日志按需开启，离开日志页立即停止。
- 设置页显示 hopLink 当前版本。
- 内核库在 APK 内压缩存储，安装包体积明显减小。
- 错误与操作提示上移，不再被悬浮底栏遮挡。

## 安装

```bash
adb install -r hoplink-arm64-v8a.apk
```

32 位设备请安装 `hoplink-armeabi-v7a.apk`；架构可用 `adb shell getprop ro.product.cpu.abi` 确认。
