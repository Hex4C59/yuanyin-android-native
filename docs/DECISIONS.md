# 当前决策入口

本文件只路由当前生效规则，不重复88条历史ADR。完整原文、当时状态和提交来源见[历史入口](archive/README.md)。

## 使用方法

1. 先读与任务对应的[主题规范](README.md#按任务加载)。
2. 只有发生冲突、需要解释原因或修改长期取舍时，才读[适用性与替代关系](decisions/applicability.md)及精确历史ADR。
3. `VERIFIED`表示决策在当时已确认，不自动表示所有前提已完成；例如ADR-056的延期决定已验证，但硬件门禁仍开放。

## 当前长期边界

- Kotlin + Jetpack Compose；UI/Data分层、SSOT、UDF；按窗口尺寸适配。
- 只重写Android客户端，复用Java后端；客户端只使用批准公网HTTPS入口。
- 当前本地安装交付；正式包名保留，Debug后缀并存；不做商店、真实短信、微信、真实支付或推送。
- 安全凭据不明文落盘，长期服务端Secret不进入客户端。
- 语音算法以黄金样本等价，旧未验证二进制不进入APK。
- 纵向切片、风险分层、节点级验证与本地提交。
- ADR-089：含Praat衍生核心的Android组合程序按GPL-3.0-or-later交付；APK必须与同提交完整源码及许可材料共同打包。

替代链及待决策见[decisions/applicability.md](decisions/applicability.md)。形成新的长期取舍时追加稳定ADR编号并同时登记适用范围；不得覆盖历史原文。
