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

## L1视觉快速路径

单页面布局、间距、颜色、标题或文案等不改变交互、状态、权限、网络和数据的L1反馈，使用以下默认序列：

1. 只读取直接相关代码、测试和已变化的事实段；同一`IN_PROGRESS`视觉批次中未变化的必读文档用Git状态或哈希确认后复用，不重复展开全文。
2. 一次完成局部实现和必要回归测试。L1不要求先在旧实现上运行Android仪器失败证明；认证、权限、上传、音频、Native等L3逻辑仍保持契约或样本先行。
3. 用一个Gradle调用完成日常验证与可安装包：

```powershell
.\gradlew.bat quickCheck :app:assembleDebug
```

4. 在一个已经运行、与反馈窗口匹配的设备或模拟器上执行一次定向检查，然后覆盖安装并启动最终Debug APK。单项反馈不同时验证真机和模拟器。
5. 继续同批次视觉反馈时保持节点`IN_PROGRESS`；累计三至五项或用户确认方向后，才统一运行`debugGate`、必要的定向仪器、截图、文档更新和Git提交。

单项L1反馈的Codex实际墙钟目标为3-8分钟。终端命令显示的几秒或几分钟不代表完整Codex运行时长；必须以界面`Worked for`为准。超过10分钟时立即向用户报告具体耗时来源，停止非验收必需的截图、双设备、完整回归和重复文档读取。失败后的针对性修复与一次重跑属于必要工作，但不得把每个中间状态都升级为完整节点交付。

以下动作不是L1默认步骤：修复前Android仪器失败运行、完整仪器类、`qualityGate`、双设备矩阵、重复截图、每项视觉反馈单独更新`PROGRESS`或提交。只有用户明确要求、设备特有缺陷、已有自动化无法证明行为或视觉批次收口时才增加，并在执行前说明原因。

## 即时设备反馈

凡修改会进入Android应用的源码、资源或构建配置，当轮代码完成后都要先生成Debug APK，再覆盖安装并启动到本次反馈对应的已连接设备：

```powershell
.\gradlew.bat :app:assembleDebug
adb -s <serial> install -r app/build/outputs/apk/debug/app-debug.apk
adb -s <serial> shell am force-stop com.yuanyin.children.debug
adb -s <serial> shell monkey -p com.yuanyin.children.debug -c android.intent.category.LAUNCHER 1
```

- 必须先用`adb devices -l`确认设备，并在每条ADB命令中显式传入串号。
- 多台设备同时连接时，使用用户已指定或当前反馈上下文对应的设备，并在完成报告中说明；不得默认选择第一台，也不得未经说明安装到全部设备。
- 覆盖安装使用`install -r`保留现有应用数据和合成账号会话；签名不兼容时不得直接卸载主应用。
- 优先复用已经运行的相关模拟器。目标设备不可用时只确认一次连接状态，再按用户指示切换模拟器；不得反复重连、启动多个AVD或把设备恢复尝试扩展成新的验证矩阵。
- 无设备、构建失败或安装失败时立即报告实际状态。
- 仅修改文档或测试文件不需要重新安装。即时安装用于缩短视觉反馈，不替代下述L0-L3验证、仪器测试或节点门禁。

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

同一页面连续的小型布局、间距、颜色或文案反馈保持在一个`IN_PROGRESS`节点中。单项按“L1视觉快速路径”完成一次日常验证和即时APK安装；累计约三至五项或用户确认后，再统一执行`debugGate`、必要的定向仪器、正式截图、事实文档更新和提交。若改动触及交互契约、导航、权限或数据写入，立即按对应更高等级拆分验收。

## 文档与证据触发条件

- `docs/PROGRESS.md`：节点收口、阻塞或计划发生实质偏差时更新。
- `docs/FEATURES.md`：功能状态或验收证据变化时更新。
- `docs/DECISIONS.md`：形成长期技术或产品取舍时更新。
- `docs/RISKS.md`：新增风险、风险状态或缓解证据变化时更新。
- 开发环境与来源记录：环境事实或外部事实来源变化时更新。
- 公开截图和结构化证据：验收条件明确要求，或旧证据已不能代表当前行为时采集。

未形成新事实的重复测试不更新上述文档。已有证据仍能证明当前行为时直接引用，避免重复登录、截图和设备恢复。
