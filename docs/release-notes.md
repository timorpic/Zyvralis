# Zyvralis 发布说明

正式签名的 Release 构建。

## 本次更新

- 升级 mihomo 内核至 v1.19.36，新增 Naive 协议（出站、入站与 UoT）和 Sudoku v2 支持。
- 支持 Tailscale 出站 `advertise-tags`，分组延迟测试可保留当前固定选择。
- 修复 Linux 双栈套接字下 UID/PROCESS-NAME 规则漏匹配 IPv4、trojan ws 分享链接 host 参数丢失、旧版 SS 分享链接 base64 解码等问题。
