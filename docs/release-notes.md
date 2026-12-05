# hopLink 发布说明

正式签名的 Release 构建，可覆盖升级同签名的版本。

## 本次更新

- 大屏可用宽度 ≥600dp 时，首页卡片与设置入口改为双栏。
- 首页头部固定，logo 与右上角操作胶囊对齐。
- 底栏选中项增加滑动的玻璃高亮。
- 卡片改为细高光液态玻璃，移除白色块。
- 启动失败时不再断开用户正在使用的其他 VPN。
- 内核库在 APK 内压缩，安装包体积明显减小。

## 安装

```bash
adb install -r hoplink-arm64-v8a.apk
```

32 位设备请安装 `hoplink-armeabi-v7a.apk`；架构可用 `adb shell getprop ro.product.cpu.abi` 确认。
