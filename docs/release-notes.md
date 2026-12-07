# hopLink 发布说明

正式签名的 Release 构建，可覆盖升级同签名的版本。

## 本次更新

- 配置页新增「编辑订阅」：URL 订阅可修改地址，并为单个订阅设置独立的 Age 私钥；保存后立即重新下载，失败时地址、密钥与内容一并回滚。
- 「Meta 特性」页改为折叠分组，DNS 与流量嗅探再分小节；端口改为紧凑行，列表与策略字段改用全屏弹窗编辑。
- Age 私钥与公钥改为「查看」弹窗，长内容可横向拖动并复制。
- 控制器 CORS 设置移入控制器 TLS 卡片。
- 订阅备份保留每个订阅的独立 Age 私钥。

## 安装

```bash
adb install -r hoplink-arm64-v8a.apk
```

32 位设备请安装 `hoplink-armeabi-v7a.apk`；架构可用 `adb shell getprop ro.product.cpu.abi` 确认。
