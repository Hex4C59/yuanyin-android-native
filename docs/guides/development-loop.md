# 分层开发反馈流程

本流程把快速反馈与正式交付分开，目标是在不降低安全和交付门禁的前提下，避免每次小改动都重复三变体构建、完整仪器回归、双真机、截图和全套文档维护。

## 命令阶梯

实现中的默认入口：

```powershell
.\tools\gradle\Invoke-LocalBuild.ps1
```

该脚本默认复用Gradle Daemon并运行`quickCheck`。需要单个测试时直接缩小范围：

```powershell
.\gradlew.bat :app:testDebugUnitTest --tests "com.yuanyin.children.ExampleTest"
```

功能达到可验收候选状态后运行：

```powershell
.\gradlew.bat debugGate
```

节点交付或高风险改动运行可重复的完整门禁：

```powershell
.\tools\gradle\Invoke-LocalBuild.ps1 -Tasks qualityGate -NoDaemon
```

`-NoDaemon`用于最终可重复验证，不用于每次日常编辑。

## 选择验证强度

- L0只检查直接受影响的文档、链接、格式或测试，不构建应用，也不采集设备截图。
- L1先跑相关测试和`quickCheck`，候选时跑`debugGate`；视觉改动只在相关窗口或一台目标设备做定向检查。
- L2增加定向仪器测试和一台相关设备；共享影响较大或节点收口时补`qualityGate`。
- L3从契约或样本开始，节点关闭前必须完成`qualityGate`及相关完整仪器、真实契约和真机矩阵。
- 无法确定等级时按较高等级处理；不得把认证、权限、上传、音频、Native、构建或交付拆小后伪装为L1。

## 定向仪器测试

先构建并安装Debug应用与测试包，再用类或方法过滤器运行目标用例：

```powershell
.\gradlew.bat :app:assembleDebug :app:assembleDebugAndroidTest
adb -s <serial> install -r app/build/outputs/apk/debug/app-debug.apk
adb -s <serial> install -r app/build/outputs/apk/androidTest/debug/app-debug-androidTest.apk
adb -s <serial> shell am instrument -w -r -e class <class[#method]> com.yuanyin.children.debug.test/androidx.test.runner.AndroidJUnitRunner
```

仪器测试结束后仍须按`docs/QUALITY.md`恢复设备上的主Debug应用。只有L3、共享影响较大的L2或里程碑关闭才默认运行完整仪器套件。

## 视觉反馈批次

同一页面连续的小型布局、间距、颜色或文案反馈保持在一个`IN_PROGRESS`节点中。先用预览、定向测试或一台相关设备确认方向，累计约三至五项或用户确认后，再统一执行`debugGate`、正式截图、事实文档更新和提交。若改动触及交互契约、导航、权限或数据写入，立即按对应更高等级拆分验收。

## 文档与证据触发条件

- `docs/PROGRESS.md`：节点收口、阻塞或计划发生实质偏差时更新。
- `docs/FEATURES.md`：功能状态或验收证据变化时更新。
- `docs/DECISIONS.md`：形成长期技术或产品取舍时更新。
- `docs/RISKS.md`：新增风险、风险状态或缓解证据变化时更新。
- 开发环境与来源记录：环境事实或外部事实来源变化时更新。
- 公开截图和结构化证据：验收条件明确要求，或旧证据已不能代表当前行为时采集。

未形成新事实的重复测试不更新上述文档。已有证据仍能证明当前行为时直接引用，避免重复登录、截图和设备恢复。
