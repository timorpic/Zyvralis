# hopLink 发布说明

正式签名的 Release 构建，可覆盖升级同签名的版本。

## 本次更新

- 设置页按分类拆分卡片：入口四张卡，外观/启动与网络/内核/高级各拆成 2–3 张。
- 代理与连接页搜索框改为 44dp 胶囊，高度与整体更协调。
- 三击首页 logo 进入日志；抽拉菜单只保留刷新与规则。
- 页面切换与 haze 拖影修复；测速超时放宽到 30 秒。

## 安装

```bash
adb install -r hoplink-arm64-v8a.apk
```

32 位设备请安装 `hoplink-armeabi-v7a.apk`；架构可用 `adb shell getprop ro.product.cpu.abi` 确认。
