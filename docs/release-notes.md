# hopLink 发布说明

正式签名的 Release 构建，可覆盖升级同签名的版本。

## 本次更新

- 首页连接开关移到顶栏，改为两个独立玻璃胶囊：「启动 / 停止」和「更多」；更多菜单向下弹出刷新与规则，品牌胶囊始终保留。
- 连接页的「应用 / 规则 / 代理 / 排序」改为单行排列，窄屏可横向滚动查看完整筛选值。
- 设置中的「启动」卡片更名为「启动设置」。

## 安装

```bash
adb install -r hoplink-arm64-v8a.apk
```

32 位设备请安装 `hoplink-armeabi-v7a.apk`；架构可用 `adb shell getprop ro.product.cpu.abi` 确认。
