# 功能等价矩阵

证据至少包含自动化测试、截图/录屏、接口记录或黄金样本之一。没有证据不得标记 `VERIFIED`。

| 领域 | Widget基线 | 原生目标 | 状态 | 证据/备注 |
|---|---|---|---|---|
| 启动 | onboarding -> login | 原生启动与会话分流 | NOT_STARTED | P0真机登录、五入口、启动和内存基线已固定；私有截图不入Git |
| 登录 | 密码/短信/微信 | 原生认证与会话 | NOT_STARTED | 微信后置 |
| 注册 | 手机+验证码+密码 | 原生注册 | NOT_STARTED |  |
| 补资料 | 头像到城市 | 可恢复的步骤流 | NOT_STARTED |  |
| 主壳 | 训练/康复/课程/资讯/我的 | 自适应主导航 | NOT_STARTED |  |
| 版本模式 | 儿童/老人等 | 单一状态源驱动 | NOT_STARTED | 确认成人版规则 |
| 课程 | 列表/详情/购买 | 原生课程流 | NOT_STARTED |  |
| 资讯 | 列表/详情/帮助 | 原生列表-详情 | NOT_STARTED |  |
| 个人资料 | 查看与编辑 | 原生资料编辑 | NOT_STARTED |  |
| 学习记录 | 列表与训练入口 | 原生记录 | NOT_STARTED |  |
| 评估记录 | 列表与结果 | 原生记录与图表 | NOT_STARTED |  |
| 设置 | 网络/缓存/升级/关于/退出 | 原生设置 | NOT_STARTED | `mam`不直接迁移 |
| 音频播放 | `audioStreamer` | Media3/音频焦点 | NOT_STARTED |  |
| PCM录音 | `audioRecorder` | AudioRecord | NOT_STARTED | 旧包装器按16kHz/单声道/16位处理，仍需真实录音核验 |
| 静音检测 | `libdetecttone.isSilence` | NDK实现 | NOT_STARTED | 单一样本已固定，完整黄金矩阵缺失 |
| 音高 | `ShowVoicePitch` | NDK实现 | NOT_STARTED | 单一样本已固定，完整黄金矩阵缺失 |
| 音长 | `ShowToneDuration` | NDK实现 | NOT_STARTED | 单一样本已固定，完整黄金矩阵缺失 |
| 音强 | `ShowVoiceStrength` | NDK实现 | NOT_STARTED | 单一样本已固定，完整黄金矩阵缺失 |
| 声调 | `ShowTone` | NDK+模型 | NOT_STARTED | 单一样本与模型哈希已固定，四声样本缺失 |
| PLP | `hcopyCustom` | 待决策 | BLOCKED | 缺底层源码 |
| 训练模板 | 动态 `stageEnName` | 显式模板注册表 | NOT_STARTED | 逐模板验收 |
| 评估模板 | 动态模板 | 显式模板注册表 | NOT_STARTED | 逐模板验收 |
| 元音康复 | a/o/e/i/u/v | 原生媒体+录音+AI结果 | NOT_STARTED | 等待态与失败恢复 |
| 头像裁剪 | `imageCrop` | Photo Picker+裁剪 | NOT_STARTED | 最小化存储权限 |
| 城市选择 | `UIActionSelector` | 原生分级选择器 | NOT_STARTED | 数据版本化 |
| 七牛上传 | 客户端含密钥 | 后端短期token | BLOCKED | 远程后端无短期token端点，暴露密钥尚未轮换 |
| 推送 | `ajpush` | 极光Android SDK | NOT_STARTED | 通知权限与渠道 |
| 微信 | `wxPlus/wxPayPlus` | 微信原生SDK | NOT_STARTED | 后端支付签名 |
| 短信 | `smsVerification` | 后端短信接口 | NOT_STARTED | 不下发供应商Secret |

新增功能前先在本表登记；删除旧功能需要产品决策记录。
