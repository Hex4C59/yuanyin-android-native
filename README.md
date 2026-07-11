# 缘音原生 Android 客户端

本仓库用于将缘音 APICloud/YonStudio Widget 客户端迁移为 Kotlin 原生 Android 应用。

当前状态：P1 工程底座已 `VERIFIED`，P2.1 账号密码登录为 `IN_PROGRESS`，等待旧客户端真实账号在新客户端完成一次成功登录验收。原生页面以当前真实Widget的资源、文案、交互和用户结果为复刻基线。执行入口见 [docs/README.md](docs/README.md) 和 [docs/PROGRESS.md](docs/PROGRESS.md)。

核心原则：只重写 Android 客户端，复用现有 Java 后端；业务契约等价、原生自适应 UI、语音结果可验证、密钥不落客户端、按纵向切片渐进迁移。

本地构建入口：

```powershell
tools\gradle\Invoke-LocalBuild.ps1
```
