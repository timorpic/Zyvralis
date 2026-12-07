# hopLink 发布说明

正式签名的 Release 构建，可覆盖升级同签名的版本。

## 本次更新

- 修复保存订阅后立即离开页面时，取消下载可能留下新密钥与旧内容不匹配的问题；订阅地址与密钥在下载和校验通过后才落盘。
- 「从剪贴板导入」改用弹窗中填写的 Age 私钥。
- 设置页保存或生成全局 Age 密钥时，不再覆盖当前配置自己的密钥。
- 英文界面的「关闭」按钮不再显示为 “Off”；编辑订阅弹窗的失败说明与实际行为一致。

## 安装

```bash
adb install -r hoplink-arm64-v8a.apk
```

32 位设备请安装 `hoplink-armeabi-v7a.apk`；架构可用 `adb shell getprop ro.product.cpu.abi` 确认。
