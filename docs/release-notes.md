# hopLink 发布说明

正式签名的 Release 构建，可覆盖升级同签名的版本。

## 本次更新

- 设置新增「Meta 特性」：嗅探端口与覆盖、入站端口、认证、监听地址、DNS 全量选项、Hosts、控制器 CORS，保存时只写入改动字段。
- 新增 Age 密钥生成与保存，支持解密 age 加密的配置。
- 高级设置新增 ASN 数据库导入。
- 控制器新增 TLS 监听：导入证书与私钥、校验配对、独立 TLS 端口。

## 安装

```bash
adb install -r hoplink-arm64-v8a.apk
```

32 位设备请安装 `hoplink-armeabi-v7a.apk`；架构可用 `adb shell getprop ro.product.cpu.abi` 确认。
