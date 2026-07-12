# 缘音原生 Android 客户端

本仓库用于将缘音 APICloud/YonStudio Widget 客户端迁移为 Kotlin 原生 Android 应用。

当前状态：P1工程底座、P2认证与会话、P3原生主壳与只读业务及P4普通资料编辑/设置已 `VERIFIED`，P4.1头像因后端安全上传能力保持 `BLOCKED`；P5.1-P5.3及P5.4a Android 12模拟器兼容已 `VERIFIED`，P5.4b目标真机硬件验收因无USB设备保持 `BLOCKED`，当前继续P6.1语音算法核心。原生页面以当前真实Widget的资源、文案、交互和用户结果为复刻基线。执行入口见 [docs/README.md](docs/README.md) 和 [docs/PROGRESS.md](docs/PROGRESS.md)。

核心原则：只重写 Android 客户端，复用现有 Java 后端；业务契约等价、原生自适应 UI、语音结果可验证、密钥不落客户端、按纵向切片渐进迁移。

本地构建入口：

```powershell
tools\gradle\Invoke-LocalBuild.ps1
```
