# hopLink 发布说明

正式签名的 Release 构建，可覆盖升级同签名的版本。

## 本次更新

- 全面改用 Native 设计系统：暖白画布、顶部 mist/glow 氛围与玻璃面板。
- 底栏改为浮动玻璃胶囊，选中项为 well pill + amber 图标与标签。
- 首页改为 Hero 会话数字、glow 主按钮与活动/信息面板。
- 设置、代理、连接、日志等页面统一使用同一套颜色、字体与圆角 Token。

## 安装

```bash
adb install -r hoplink-arm64-v8a.apk
```

32 位设备请安装 `hoplink-armeabi-v7a.apk`；架构可用 `adb shell getprop ro.product.cpu.abi` 确认。
