# 缘音原生 Android 客户端

本仓库将现有 APICloud/YonStudio Widget 客户端迁移为 Kotlin + Jetpack Compose 原生 Android 应用。

AI或开发者先从 [文档任务路由](docs/README.md) 选择当前任务需要的最小上下文；不要从本页推断项目状态。当前执行摘要见 [PROGRESS.md](docs/PROGRESS.md)，范围和长期边界见 [PROJECT.md](docs/PROJECT.md)。

本地快速构建入口：`tools\gradle\Invoke-LocalBuild.ps1`。具体使用时机见 [开发反馈流程](docs/guides/development-loop.md)。

## 当前平板的连接与安装方式

2026-11-11已核对：这台华为平板使用鸿蒙系统，已有通过卓易通运行Android APK的验收记录。连接时使用HDC；不能仅因`adb devices`为空就判断现有安卓客户端不能使用或必须重写鸿蒙端。设备、系统、卓易通版本和本轮授权结果以[当前真机记录](docs/reference/development-environment.md#当前真机)为准。

本机HDC入口：

```powershell
& 'D:/Dev/Dependencies/remote-desktop/hdc-6.0/hdc.exe' list targets -v
& 'D:/Dev/Dependencies/remote-desktop/hdc-6.0/hdc.exe' -t 3KQYD25913200387 shell param get const.product.model
```

只选择该平板的USB记录，不选择枚举出的COM/UART设备。若状态为`Unauthorized`，执行`hdc kill -r`重新触发连接，用户在解锁的平板上点“允许USB调试”；仍无弹框时关闭再开启平板USB调试。本轮已通过这一路径授权并读回型号，后续每次仍需实查连接状态。

APK应沿用文件传输、文件管理器与卓易通的正常安装入口，保留原应用数据。当前HDC的`install`用于鸿蒙HAP/HSP，不能直接替代`adb install`安装Android APK。卓易通中的录音、声音回放和WebView表现必须另外实测，HDC连通不等于Android仪器测试通过。

## 本轮完整舌体动画接入

代码入口为`rehab/`、`core/media/TongueMotionWebView.kt`及`tools/tongue-viewer/`。客户端复用当前Web的完整舌体绘制组件，正常参考与本次录音并排显示，录音、上传和声音播放由原生层负责；Java及AI服务新增内联轨迹接口。

当前进度、已通过检查与未完成真机项见[任务P7.5d](docs/tasks/current.md#p75d-完整舌体动画接入)、[接口与模型验证](evidence/p7.5d-mobile-motion-2026-11-11.md)和[平板核查记录](evidence/p7.5d-tablet-webview-2026-11-12.md)。本轮开发包位于`app/build/outputs/apk/debug/app-debug.apk`；安装成功、接口联调和模拟器测试均须与平板实际动画及录放验收区分。
