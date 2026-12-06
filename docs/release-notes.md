# hopLink 发布说明

正式签名的 Release 构建，可覆盖升级同签名的版本。

## 本次更新

- 移除 haze 背景模糊，修复页面返回时的残影；底栏恢复为纯半透明玻璃。
- 关闭系统预测返回预览，避免透明页面在返回动画中叠加。
- 保留提供者节点测速结果、设置页分类卡片等上一版修复。

## 安装

```bash
adb install -r hoplink-arm64-v8a.apk
```

32 位设备请安装 `hoplink-armeabi-v7a.apk`；架构可用 `adb shell getprop ro.product.cpu.abi` 确认。
