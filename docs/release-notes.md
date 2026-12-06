# hopLink 发布说明

正式签名的 Release 构建，可覆盖升级同签名的版本。

## 本次更新

- 底栏加入 haze 背景模糊，卡片从下方滚过时实时模糊。
- 修复 mist 渐变硬边；底栏玻璃不再越出胶囊范围。
- 所有筛选胶囊统一为单行 13sp，放不下自动换行，不再被切到屏幕外。
- 设置、配置等列表文字统一为 15sp，页标题 34sp。
- 只发布 arm64-v8a 与 armeabi-v7a 正式包，不再附带 Debug APK。

## 安装

```bash
adb install -r hoplink-arm64-v8a.apk
```

32 位设备请安装 `hoplink-armeabi-v7a.apk`；架构可用 `adb shell getprop ro.product.cpu.abi` 确认。
