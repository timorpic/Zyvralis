# hopLink 发布说明

正式签名的 Release 构建，可覆盖升级同签名的版本。

## 本次更新

- 修复页面切换重影与 haze 拖影，页面改为瞬时切换、模糊层源消失即清空。
- 连续点击首页左上角 logo 三次进入日志页；抽拉菜单只保留刷新与规则。
- 测速请求超时放宽到 30 秒，包含大量节点的策略组也能返回结果。
- 修正内核日志级别、TUN 栈说明文字的间距。

## 安装

```bash
adb install -r hoplink-arm64-v8a.apk
```

32 位设备请安装 `hoplink-armeabi-v7a.apk`；架构可用 `adb shell getprop ro.product.cpu.abi` 确认。
