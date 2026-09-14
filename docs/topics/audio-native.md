# 音频与Native当前规范

读取条件：录音、播放、Media3、AudioRecord、JNI、CMake、PLP、黄金样本、ABI或16KB。

- 标准训练交换格式为16kHz、单声道、Signed 16-bit、Little Endian原始PCM；容器转换显式完成，不根据扩展名猜测。
- 播放使用Media3；PCM按需临时封装WAV。录音、播放、中断、焦点与临时文件生命周期须结构化建模。
- 五项语音分析经动态注册JNI窄接口，只接受受管WAV；Native全局状态由Kotlin和Native双层串行保护。
- `hcopyCustom`由纯Kotlin固定配置PLP实现；旧无源码`.so`不进入APK。
- Release仅`arm64-v8a`；Debug/Staging可含`x86_64`。最终APK逐库检查ELF64、依赖白名单和LOAD段至少0x4000对齐。
- 数值等价以P6完整黄金矩阵阈值为准，不能用“可运行”替代。
- ADR-056状态为`VERIFIED`只表示延期顺序获批准，不表示硬件场景通过；它仍阻止P5退出、依赖真实录放的P7节点完成和P8交付。开放项见[当前任务](../tasks/current.md#延期但未豁免门禁)。

详细格式、阈值与命令见[原生音频指南](../guides/native-audio.md)；测试与交付门禁见[QUALITY.md](../QUALITY.md)。
