# hopLink 发布说明

正式签名的 Release 构建，可覆盖升级同签名的版本。

## 本次更新

- 统一全站间距：页标题 14dp、卡片标题 8dp、卡片内边距 18dp、行距 12dp、面板间距 14dp。
- 设置页标签与胶囊、组与组之间的间距统一。
- 修复 DNS 等超长行值挤压标题、逐字竖排的问题，长值改为标题下方换行。

## 安装

```bash
adb install -r hoplink-arm64-v8a.apk
```

32 位设备请安装 `hoplink-armeabi-v7a.apk`；架构可用 `adb shell getprop ro.product.cpu.abi` 确认。
