# 当前进度

最后更新：2026-12-22

总体状态：`IN_PROGRESS`

## 当前焦点

- [P7.5d](tasks/current.md#p75d-完整舌体动画接入)的真机录音验收随康复入口暂时关闭而暂停，主导航以[当前规范](topics/ui-navigation.md)为准。
- 文档治理：DOC-001已完成AI按需上下文重构，当前规则、任务、主题与历史已分层并由离线校验保护。
- 业务主阻塞：P7.4b评估上传正式HTTPS multipart及服务端绑定未关闭。
- 独立阻塞：P3.16缺后端`userType`安全持久化契约。
- 延期门禁：P7.5c的原生180秒真实超时已在Android 12真机关闭；ADR-056要求的Galaxy及Android 12手机外部音频场景仍阻止P5、相关P7节点和P8交付。

完整活动任务、恢复条件及严格顺序只在 [tasks/current.md](tasks/current.md) 维护。

## 状态入口

- 阶段目标与依赖：[ROADMAP.md](ROADMAP.md)
- 当前任务契约：[tasks/current.md](tasks/current.md)
- 功能等价：[FEATURES.md](FEATURES.md)
- 风险与关闭条件：[RISKS.md](RISKS.md)
- 当前生效决策：[DECISIONS.md](DECISIONS.md)
- 历史原文与Git来源：[archive/README.md](archive/README.md)

## 最近交付事实

2026-12-22 `0.1.6-debug` 已在华为平板覆盖安装并从应用内核对版本。[听觉分辨播放响应实测](../evidence/p7/auditory-playback-2026-12-22.md)记录了本次优化与验证范围。

2026-12-22 [双模式课程回归](../evidence/p7/course-regression-2026-12-22.md)修复跨课程串页、老人专项训练错配和部分课程无法加载的问题。真实训练写入和外部音频设备的验收范围未变。

2026-09-15 R-021客户端兼容已从UI下沉到`core.media`并以精确策略、MockWebServer及Galaxy S23六文件播放/seek/重播回归验证；同日认证curl复测仍证明公网代理向1024字节206响应转发完整文件且六文件HTTP/2均`PROTOCOL_ERROR`，因此风险保持`IN_PROGRESS`，等待代理管理员修复后移除兼容。R-027已完成网络与播放器构造解耦，但仍缺错误、离页释放、旋转和后台矩阵，保持`IN_PROGRESS`。

2026-09-15 P7.5c以设备本地TLS无响应端点验证康复专用OkHttp客户端在`180.118`秒只超时一次并释放调用；生产HTTPS和证书校验未放宽。当前仅华为Android 12平板在线且不具备蜂窝通话能力，R-018转为外部设备阻塞，未冒充耳机、路由或真实来电验收。

2026-09-14 DOC-001完成当前/历史分离、任务路由、主题规范、决策适用性和离线文档校验；未重新验证Android、设备或后端业务事实。

2026-07-17最后一个业务文档节点为P7.4b题目媒体与布局纠偏：声强/音长/音高使用Widget实际主图，执行页完成自适应布局；Android候选仍因服务端上传缺口保持`BLOCKED`。原验证与提交来源见历史入口，本次文档重构不重新声明其设备或接口证据。

未形成任务状态、阻塞、顺序或交付事实变化时，不更新本文件。
