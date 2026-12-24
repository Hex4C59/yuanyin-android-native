# 原生音频与语音算法迁移

## 已有材料

固定来源：`D:\Projects\Applications\Yuanyin-Web\frontend\widget\native-migration\legacy-audio-modules`。

- `libdetecttone`：Java包装、JNI/C++源码、FFT、Pitch、Sound、SVM、模型、测试PCM和多ABI成品。
- `hcopyCustom`：旧Java包装、PCM/WAV转换、`config-plp`和预编译 `libhello-jni.so`；未找到HCopy/HTK底层源码。
- ARM64参考哈希记录在归档README中。

## 首要原则

- 先冻结输入格式和输出契约，再写新封装。
- 算法运行在线程池/受控Dispatcher，不阻塞主线程。
- JNI只传递路径、明确的音频元数据和结构化结果，不持有Activity/ViewModel。
- JNI异常转换为受控错误，不允许native crash直接终止流程。
- 临时PCM/WAV/PLP文件有生命周期、容量上限和清理策略。

## P0黄金样本

至少覆盖：静音、环境噪声、低/正常/高音高、短/正常/长音、不同音强、每个声调、六个元音、异常或截断文件。每个样本记录：

- 原始文件SHA-256、采样率、声道、位深、帧数和时长。
- 旧Loader插件方法、参数、返回值、耗时和设备。
- 生成WAV/PLP文件SHA-256与关键头信息。
- 后端最终评分和错误响应。

黄金样本只能使用已授权的测试录音，并从生产用户数据隔离。

## 录音格式

迁移前必须确认旧 `audioRecorder`输出的真实字节序和编码，不相信扩展名。目标接口至少显式声明：sample rate、channel count、PCM encoding、endianness、buffer size和输出容器。

P5.1已冻结原生平台契约：16 kHz、单声道、Signed 16-bit、Little Endian、Raw PCM，默认录音上限10秒。`AudioCapture`只产出显式原始PCM，WAV封装和旧包装器的字节序变换属于后续独立转换步骤，不能由文件扩展名或调用场景隐式决定。

当前Widget调查发现训练主流程写入 `fs://audio/test.pcm` 并在10秒停止；康复流程存在 `.wav`路径但未显式声明录音格式，旧转换包装器还会在写WAV前交换字节。P5.2必须用Android实际录音验证上述原生契约，P6再用黄金样本决定旧算法边界是否需要兼容变换。

P5.2使用 `AudioRecord` 的 `VOICE_RECOGNITION`源实现上述格式，文件只写入应用私有 `cache/audio`。API 35手机模拟器已生成10秒、320000字节的 `.pcm`；取消、系统静音、输入设备变化和应用退后台均删除半成品。`VOICE_RECOGNITION`在目标厂商设备上的实际处理链与录音质量仍由P5.4验证，证据不符时必须调整来源配置。

## 播放平台

P5.3锁定Media3 1.10.1。`AudioPlayback`只接受 `AudioFileStore`管理的非空本地文件或现有内网URL校验器批准的 `http://10.10.16.135` 资源；WAV先校验RIFF/WAVE头，Raw PCM按ADR-036格式写入临时WAV后播放并在完成、停止、替换或失败时删除。内网媒体复用业务OkHttp的会话、脱敏日志和仅Wi-Fi拦截器。

Media3的64 MiB LRU缓存只用于远端资源，本地文件不复制到媒体缓存。设置页清缓存先停止播放器并释放 `SimpleCache`，再删除应用缓存；后续播放必须能重新创建播放器和缓存。可见Activity退后台时暂停，不提供后台持续播放。API 35模拟器已验证10秒PCM本地完成、暂停/继续、退后台暂停、内网MP3首次缓存、飞行模式离线复播、清空后重建缓存及错误恢复；真实扬声器、耳机、锁屏和来电仍由P5.4关闭。

P5.4a在Android 12/API 31无窗口模拟器完成最低系统安装、29项仪器测试、10秒/320000字节PCM生成和本地播放。播放期间标准WAV为320044字节，完成后只保留原PCM，清缓存后目录为空。模拟器使用虚拟输入且该轮关闭主机音频后端，因此不能用来评价录音内容、扬声器或耳机；这些项目保持P5.4b `BLOCKED`，目标真机通过USB接入后恢复。

P5.4b2a1在Galaxy S23 `SM-S9110` Android 16/API 36 ARM64/4 KB手机完成Debug安装、10秒/320000字节真实PCM、Media3本地播放完成、锁屏时进行中文件2→1清理和完整仪器回归0失败。该状态证据不证明录音主观清晰度。依据ADR-056，听感、有线/USB-C/蓝牙耳机输入输出与录音中路由变化、真实蜂窝来电中断/恢复，以及Android 12手机同矩阵延期到后续功能实现后；延期不等于通过，相关P5/P7/P8状态不得提前关闭。

## `libdetecttone`方案

1. 将纯C++算法与JNI入口分离。
2. 用CMake和受支持NDK构建arm64-v8a。
3. 建立静音、音高、音长、音强和声调的独立API。
4. 固定SVM模型版本和哈希。
5. 与旧Loader逐样本比较，再批准误差阈值。

### P6.1纯C++核心

P6.1从归档 `libdetecttone/android-module-source` 迁入Praat衍生音频、Pitch、SVM和业务编排源码，排除绑定旧Java类名的JNI入口与历史预编译 `.so`。工程固定NDK `28.2.13676358`、CMake 3.22.1和C++17，构建 `yuanyin_audio_core` 共享库及仅供验证的 `yuanyin_audio_core_probe`；Release只包装arm64-v8a，Debug/Staging额外包装x86_64。

归档Android源码并非最终发布行为：其 `GetEnergy` 对整段音频求均方值，只得到 `68.7164701128725`；旧ARM64发布库在符号地址 `0x2a898` 的指令实际按有声音高帧遍历 `i*60+1` 起的249个样本、保留全局最大平方值，再计算 `10*log10(max/400*10^12)`。历史本地测试源码保留了同一窗口算法草稿。迁移实现以发布库指令和固定样本为准，并增加数组边界、空指针、文件错误、内存释放和SVM失败返回保护。

固定样本验证结果：静音 `1`、音高 `135.14011716294561`、音长 `7.5499999999999998`、音强 `84.900958805336174`、声调 `1`；输入PCM和生成WAV哈希分别为 `42f7e78e24db42c9e15a4a548564de8cba3fc9c51574327c17291b74e83f6578` 与 `5df387fb5f1fcb907a6e5e88da33f04c96b5cb87dcec8754f184b7cbad149e16`。缺失文件返回 `-1019`，损坏WAV返回 `-1003`。声调范围与模型哈希分别为 `d78ddc8927c5a8ba8472df900faf6dfb093e186da9f88a9950994fb62991fb1a`、`df67fbb323dfc8b87fc8fc066e05a94e270f4c498bf8935d9da8a6964bc0fbc9`。

复现命令：

```powershell
.\tools\audio\Invoke-NativeAudioCoreProbe.ps1 -Serial emulator-5554
```

该脚本零警告构建arm64-v8a/x86_64、检查所有ELF LOAD段至少 `0x4000` 对齐、在设备ABI上运行黄金与异常探针并清理设备临时文件。2026-07-12在API 35 x86_64的4 KB与16 KB模拟器均通过；P6.2 JNI随后在两种页大小通过，P6.3又在ARM64/4 KB平板与x86_64/16 KB环境完成PLP/JNI联合验证。P6.4新增 `verifyNativeLibraries` 对最终三变体APK逐库检查白名单、ELF64机器、动态依赖和0x4000 LOAD对齐。SVM代码仍含全局工作状态，所有入口必须经Kotlin与Native双层串行化，不允许并发进入Native核心。

Praat衍生文件保留GPL-2.0-or-later版权头。P6.1只证明技术迁移，任何APK分发前仍须关闭R-015许可合规风险。

### P6.2 JNI与Kotlin网关

P6.2新增独立 `yuanyin_audio_jni` 共享库，通过 `JNI_OnLoad`/`RegisterNatives` 动态注册五个只接收文件路径的窄接口。静音返回旧值及前后边界，音高、音长、音强返回数值，声调接收WAV、特征文件、缩放文件、范围和模型五条路径；所有接口将C++异常收敛为状态码。旧核心仍含全局SVM工作状态，因此Native入口共享互斥锁，Kotlin `DefaultVoiceAnalyzer` 再以 `Mutex` 串行资源准备、调用和清理，禁止业务代码直接并发进入绑定层。

Kotlin网关只接受 `AudioFileStore` 管理、声明为WAV且满足固定16 kHz、单声道、16-bit PCM规范的文件，不根据扩展名猜测Raw PCM，也不在JNI内隐式转换；结构损坏和不支持格式在进入JNI前分别映射为 `InvalidWav` 与 `UnsupportedFormat`，算法长度边界仍保留Native状态码。成功结果使用 `SilenceDetection`、`VoicePitchHz`、`VoiceDurationSeconds`、`VoiceStrength`、`VoiceTone` 类型表达；文件、资源、Native状态和加载异常映射为结构化失败，协程取消继续向上传播。

声调范围与模型随APK资产发布，首次使用时提取到 `noBackupFilesDir/voice-analysis/v1`，每次按P6.1固定SHA-256验证，缺失或损坏时重新写入。特征和缩放文件位于 `cache/voice-analysis`，无论成功、Native失败还是绑定异常都在 `finally` 删除。`AppContainer` 惰性创建分析器，普通启动路径不会预加载Native库。

`NativeVoiceAnalyzerInstrumentedTest` 使用旧包装器行为生成固定WAV，真实调用五个JNI入口并覆盖模型损坏自修复、非法WAV和临时文件清理。P6.5又增加21个正常样本及缺失、损坏、错误采样率、立体声、过短输入；2026-07-12在ARM64/4 KB平板与API 35 x86_64/16 KB模拟器完整36项仪器测试通过。

## `hcopyCustom`本地重写

采用客户端纯Kotlin本地实现生成PLP，不封装旧无源码 `libhello-jni.so`，也不新增后端PLP服务。P6.3已冻结旧包装器WAV、`config-plp`和HTK 3.4.1输出契约：16 kHz单声道16-bit PCM WAV、25 ms窗、10 ms帧移、预加重0.97、Hamming、24通道功率滤波器、12阶LPC、12个倒谱系数、C0与归一化能量，共14维；输出为大端压缩 `PLP_0_E_C_K`，含A/B向量和CRC。

固定旧ARM64样本产生830帧，旧PLP SHA-256为 `e815f6bc6cccffcaee48e784a88897098c9cd77310d99d657e5dec5f27127dee`。原生实现对全部830x14解压值的RMSE为 `6.36e-5`、最大绝对偏差 `6.21e-4`。P6.5扩为21个样本后，最坏 `tone-4` 的RMSE为 `1.095e-4`、最大偏差 `4.084e-4`；完整矩阵批准门禁为RMSE `<1.5e-4`且最大偏差 `<5e-4`，ARM64/4 KB平板与x86_64/16 KB模拟器结果一致。

## P6.5完整黄金矩阵

`GenerateGoldenAudioMatrix.java`确定性生成静音、噪声、低/中/高音高、短/中/长时长、安静/正常/响亮音强、四条声调轮廓和六个元音共21个非用户WAV。`Invoke-LegacyAudioMatrix.ps1`在ARM64平板上为每个样本启动独立旧Loader进程，隔离旧库全局状态，并冻结五项标量、PLP及哈希。测试资产可由生成器逐字节复现，不包含用户录音。

原生标量门禁为：静音和声调精确相等，音高/音强绝对误差不超过 `1e-6`，音长不超过 `1e-9`。旧发布库把全零样本错误报告为非静音1，但Widget训练流程明确把0作为静音失败，因此原生保留正确值0；旧包装器对无有效语音返回NaN或零值，原生统一返回 `TooShort`。这是有旧业务代码和异常契约支撑的缺陷修正，不计为等价漂移。

复现入口：

```powershell
javac -d $env:TEMP\yuanyin-p65 tools\audio\GenerateGoldenAudioMatrix.java
java -cp $env:TEMP\yuanyin-p65 GenerateGoldenAudioMatrix evidence\private\p6.5-matrix
.\tools\audio\Invoke-LegacyAudioMatrix.ps1 -Serial 3KQYD25913200387 -InputDirectory evidence\private\p6.5-matrix -OutputDirectory evidence\private\p6.5-legacy-results
```

私有工作目录只用于重新采集并受Git忽略；长期门禁资产位于 `app/src/androidTest/assets/audio/matrix*`。每轮测试删除受管WAV、PLP输出和声调工作文件，模型哈希资产按设计保留在no-backup目录。

## 16 KB页大小

历史 `.so`不能因“arm64可加载”就视为可发布。官方要求预编译共享库也要16 KB ELF对齐；NDK r28+默认生成16 KB对齐库。P6必须：

- 用NDK r28+重建有源码的库。
- 检查APK/AAB内每个 `.so` 的ELF对齐和打包对齐。
- 在Android 15+ 16 KB环境安装并运行所有算法路径。
- 对无源码库取得兼容版本或替换，不能跳过检查。

## 音频场景测试

P7.3a听觉分辨不录音，只复用P5.3/P5.4b1已验证的前台内网示范音播放：用户可播放单项或按页面顺序播放两项，翻页、返回和完成都会停止播放。它不申请麦克风、不上传语音。依据ADR-056，P5.4b2延期场景不再阻塞录音模板和P7.2c的实现，但仍是这些节点标记`VERIFIED`、P5退出及P8交付的前置条件。

P7.3b听觉辨识同样不录音。题干自然结束后解锁图片；点击图片先播放该图片的内网发音，再把成功或失败反馈音作为同一活动播放的后继媒体串行播放。两段期间不接受重复选择，反馈完成或任一段失败后恢复；停止、翻页和离页会同时丢弃后继媒体。答对视频保持静音，避免与音频链重叠；答错不自动重播题干。选项未显式提供`sound_url`时，只能在Repository批准的内网边界按已验证的图片同目录/同名MP3约定补齐。

P7.2c-a/P7.3c气息训练复用同一16 kHz单声道PCM捕获器。`LeveledAudioCapture`以`StateFlow`提供可合并的界面当前值，同时以`SharedFlow`逐缓冲区提供不可因相同输入而丢失次数的判定样本；PCM16 RMS按-90..0 dBFS映射到0..100。训练保留Widget最近5项、至少3项、平均值大于45且当前值小于100的触发条件和10秒上限。华为Android 12平板与Galaxy Android 16手机已用另一台设备播放公开确定性音源，分别验证真实麦克风触发、动作动画、自动停止和私有文件清理；这只关闭当前设备子切片，不替代ADR-056的人工听感、耳机、真实来电和Android 12手机门禁。

P7.3d音长训练在提示音自然结束后录制最多5秒同格式Raw PCM，通过共享`PcmWavUploadPreparer`只封装为应用私有16 kHz单声道Signed 16-bit Little-endian RIFF WAV，再调用P6 `VoiceAnalyzer.detectDuration`；该WAV不上传，分析成功、失败和离页取消均删除Raw/WAV。有效结果限制在0.5至5.0秒并由播放器再取媒体实际时长下限，零值按Widget回退2秒。华为Android 12平板横向和Galaxy Android 16手机用应用内公开确定性音源经真实扬声器/麦克风分别得到4.0秒和4.7秒，树动画、缓存清理、空`voiceURL`完成和后端精确回滚均通过；这仍不替代ADR-056延期的人工听感、耳机、真实来电和Android 12手机门禁。

P7.3g音高控制使用同一受管Raw PCM与WAV链路，领读`ba`自然结束后允许用户点击图片播放标准音或开始最长10秒录音。停止后调用P6 `VoiceAnalyzer.detectPitch`，有效结果按Widget当前公式`max(0.5, (pitchHz-200)/18.18)`控制反馈视频时长，并由播放器限制在媒体实际时长内；Native失败或过短输入删除Raw/WAV并保留重试，成功和离页也删除全部私有音频。录音不上传，旧源码中未调用且错误指向评估记录的七牛/PLP分支不迁移。华为Android 12平板已用公开固定音高样本经真实扬声器/麦克风得到440.3 Hz并启动动画；真实完成记录和ADR-056外部场景仍未关闭。

P7.5元音康复复用16 kHz单声道Signed 16-bit Little-endian Raw PCM捕获与受控RIFF WAV封装。2026-07-16按用户确认将单次录音上限从5秒缩短为3秒；ViewModel录音配置与页面提示共享同一秒数事实源，自动停止后仍只产生一次带会话AI请求。格式、服务端最短录音拒绝、失败保留重试、成功/重录/离页清理和180秒请求边界不变；历史5秒双真机证据只代表此前版本，不覆盖当前3秒配置。

2026-09-15在华为Android 12平板以设备本地TLS服务接收真实multipart后保持无响应，康复专用OkHttp客户端在`180.118`秒产生`InterruptedIOException`，连接只建立一次且运行/排队调用均归零。测试专用证书只由该仪器用例信任，生产Network Security Config继续禁止明文且只使用系统证书。该结果关闭P7.5c的软件超时项，不替代ADR-056要求的Galaxy S23真实外设/来电和Android 12手机矩阵。

- 麦克风权限首次拒绝、永久拒绝、设置中撤销。
- 录音时切后台、锁屏、来电、输入设备变化和进程终止。
- 需要持续后台录音时，单独评审麦克风前台服务、通知、启动时机和Android 14+限制；默认训练流程只允许用户可见状态下启动录音。
- 蓝牙/有线耳机插拔与输入设备变化。
- 磁盘不足、文件损坏、零字节、超长录音和并发点击。
- 播放音频焦点、完成、暂停、seek、网络中断和缓存失效。
- Release构建的native crash必须能用上传的符号文件还原到函数和源码位置。
