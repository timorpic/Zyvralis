# hopLink 发布说明

正式签名的 Release 构建，可覆盖升级同签名的版本。

## 本次更新

- 首页会话时长字号减半，行高同步收紧。
- 全站列表行距统一为 12dp，面板间距统一为 14dp。
- 手动测速改用订阅同款 cp.cloudflare 地址，减少部分节点测不出延迟。
- 取消订阅更新不再写入“Job was cancelled”错误。
- 深色模式主按钮文字改为墨色，提高对比度。

## 安装

```bash
adb install -r hoplink-arm64-v8a.apk
```

32 位设备请安装 `hoplink-armeabi-v7a.apk`；架构可用 `adb shell getprop ro.product.cpu.abi` 确认。
