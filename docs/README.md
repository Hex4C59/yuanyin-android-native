# 文档任务路由

目标：让AI先识别任务，再加载最小正确上下文。链接是可用依赖，不代表必须递归读取。历史目录默认禁止加载。

## 默认加载协议

1. 常驻读取根`AGENTS.md`的权限与硬边界。
2. 从本页选择一个最接近的任务路由。
3. 读取该路由的任务/主题与风险门禁，再读取精确源码和测试。
4. 只有事实缺失、冲突、验收需要或用户要求追溯时，才读取引用证据或`archive/`。
5. 当目标、允许范围、当前契约、依赖/阻塞、禁止事项和验证方式齐备且无相关冲突时停止扩展上下文。

## 按任务加载

| 任务 | 必读 | 条件读取 | 默认不读 |
|---|---|---|---|
| 了解项目架构/开始阅读源码 | [项目架构](ARCHITECTURE.md)、[项目基线](PROJECT.md) | 按关注链路读取对应主题和源码 | 进度流水、历史、完整ADR |
| 查询当前进度/下一步 | [PROGRESS.md](PROGRESS.md)、[当前任务](tasks/current.md) | [ROADMAP.md](ROADMAP.md)仅问阶段时 | 历史、环境、完整ADR |
| 局部Compose视觉/文案 | [UI与导航](topics/ui-navigation.md)、[开发流程](guides/development-loop.md)的L1段、直接代码/测试 | 当前任务仅当页面属活动节点；设备文档只读“当前真机”段 | ROADMAP、历史、全部QUALITY/ADR |
| 共享导航/状态 | [UI与导航](topics/ui-navigation.md)、[QUALITY.md](QUALITY.md)、直接代码/测试 | [决策适用性](decisions/applicability.md)仅冲突时 | 历史会话 |
| 登录/注册/会话/模式 | [认证与会话](topics/auth-session.md)、[QUALITY.md](QUALITY.md)、直接任务/代码/测试 | P3.16时读[当前任务](tasks/current.md) | 无关音频与历史 |
| 网络/媒体/上传/后端写入 | [网络与上传](topics/network-upload.md)、[QUALITY.md](QUALITY.md)、对应任务/契约/测试 | 评估上传读[当前任务](tasks/current.md)；媒体播放再读音频主题 | 无关UI历史 |
| 音频/JNI/PLP/16KB | [音频与Native](topics/audio-native.md)、[原生音频指南](guides/native-audio.md)、[QUALITY.md](QUALITY.md) | 环境只读相关设备/命令段；追溯阈值才读证据 | 全部进度历史 |
| 训练模板 | [训练主题](topics/training.md)、对应功能行、直接任务/代码/测试 | 涉及录放再读音频；涉及上传再读网络 | 其他模板历史 |
| 评估或康复 | [评估与康复](topics/evaluation-rehab.md)、对应任务/代码/测试 | 上传/录放按风险追加主题 | 无关训练历史 |
| 构建、SDK、ADB或设备 | [环境参考](reference/development-environment.md)相关章节、[开发流程](guides/development-loop.md) | 交付读QUALITY；Native读音频 | 业务历史 |
| 发布/权限/密钥/本地交付 | [QUALITY.md](QUALITY.md)、[PROJECT.md](PROJECT.md) | 对应主题、风险和来源 | 完成流水 |
| 解释历史原因/审计 | 当前主题、[决策适用性](decisions/applicability.md)、[历史入口](archive/README.md)的精确对象 | 原始证据 | 其他历史块 |
| 维护文档系统 | [文档维护](guides/documentation.md)、[当前任务](tasks/current.md) | [迁移基线](archive/migration-baseline.md) | Android业务源码 |

## 事实所有权

- 项目范围/长期架构：[PROJECT.md](PROJECT.md)
- 阶段目标/依赖：[ROADMAP.md](ROADMAP.md)
- 当前P任务/阻塞/顺序：[tasks/current.md](tasks/current.md)
- 功能等价状态：[FEATURES.md](FEATURES.md)
- 风险状态/关闭条件：[RISKS.md](RISKS.md)
- 当前决策入口：[DECISIONS.md](DECISIONS.md)
- 测试、安全与交付门禁：[QUALITY.md](QUALITY.md)
- 环境、来源、历史证据：`reference/`、`archive/`，不得承载当前状态

同一事实只能在所有者处定义；其他文档只写短说明和链接。发生冲突时，先按事实类型回到所有者，不按“哪个文件更新更晚”猜测。
