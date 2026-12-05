# hopLink 发布说明

正式签名的 Release 构建，可覆盖升级同签名的版本。

## 本次更新

- 修复设置页入口条目重叠。
- 卡片改为不透明填充，消除灰白分层与白色块。
- 大屏 ≥600dp 时首页卡片与设置入口为双栏。
- 首页头部固定，底栏选中项带滑动玻璃高亮。

## 安装

```bash
adb install -r hoplink-arm64-v8a.apk
```

32 位设备请安装 `hoplink-armeabi-v7a.apk`；架构可用 `adb shell getprop ro.product.cpu.abi` 确认。
