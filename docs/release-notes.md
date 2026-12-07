# hopLink 发布说明

正式签名的 Release 构建，可覆盖升级同签名的版本。

## 本次更新

- 首页「更多」菜单改为 20dp 圆角、细边与阴影，项目更紧凑，弹层位置更贴近按钮。
- 菜单项改用正文字号，减少对下方内容的遮挡。

## 安装

```bash
adb install -r hoplink-arm64-v8a.apk
```

32 位设备请安装 `hoplink-armeabi-v7a.apk`；架构可用 `adb shell getprop ro.product.cpu.abi` 确认。
