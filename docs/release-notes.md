# hopLink 发布说明

正式签名的 Release 构建，可覆盖升级同签名的版本。

## 本次更新

- 修复玻璃面板内部阴影透出造成的白色块；阴影现裁剪到面板外侧。
- 面板恢复半透明玻璃填充，保留亮边上缘与柔和阴影。
- Native 设计系统：暖白画布、顶部氛围、浮动玻璃胶囊底栏与首页 Hero。

## 安装

```bash
adb install -r hoplink-arm64-v8a.apk
```

32 位设备请安装 `hoplink-armeabi-v7a.apk`；架构可用 `adb shell getprop ro.product.cpu.abi` 确认。
