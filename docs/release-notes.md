# hopLink 发布说明

正式签名的 Release 构建，可覆盖升级同签名的版本。

## 本次更新

- 页面切换改为整屏瞬时切换，不再出现前后页面叠加重影。
- 连续点击首页左上角 logo 三次进入日志页。
- 首页右上角抽拉菜单只保留刷新与规则，设置使用底部菜单。

## 安装

```bash
adb install -r hoplink-arm64-v8a.apk
```

32 位设备请安装 `hoplink-armeabi-v7a.apk`；架构可用 `adb shell getprop ro.product.cpu.abi` 确认。
