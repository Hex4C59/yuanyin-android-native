# 当前任务契约

最后更新：2026-11-11

本文件是P任务当前状态的唯一详细入口；`PROGRESS.md`只提供短指针。状态只使用`NOT_STARTED`、`IN_PROGRESS`、`BLOCKED`、`VERIFIED`。

## DOC-001 文档按需上下文重构

状态：`VERIFIED`

目标：隔离当前规则与历史证据，让AI按任务读取最小正确上下文，不改变业务事实、产品范围或门禁。

允许修改：当前仓库`README.md`、`AGENTS.md`、`docs/`、`tools/docs/`。

禁止修改：Android业务源码/资源/构建配置、Widget、Java后端、`D:\AGENTS.md`、私有证据、Git远程配置。

验收：当前任务无需读取历史即可理解；编号和历史来源可追溯；链接、替代关系、状态和任务路由离线校验通过；五类冷启动场景无旧事实误用。

## P7.4b 六类发音评估执行

状态：`BLOCKED`

已完成：Android客户端候选支持六入口直达真实题目、标准音、录音、P6分析、PCM/PLP上传、重试与清理。

阻塞：正式HTTPS入口对有效非空PCM multipart仍由Nginx返回HTML 403且未到Java；服务端`Clear_Eval`/`Fluency_Eval`状态应按Widget真实契约为`1`；孤儿清理尚未绑定`partID + turn`。

恢复条件：后端精确放行受控评估multipart并修正绑定；通过匿名、跨用户、跨题、跨轮次、损坏PCM/PLP、记录失败零残留验收；随后逐项完成真实麦克风、上传、`recordEval`、失败恢复及精确回滚。不得回退七牛凭据、冒用训练上传端点或绕过归属校验。

后续依赖：P7.4c单轮结果依赖真实P7.4b记录；P7.4d使用独立child/elder合成账号，不绕过P3.16。

## P3.16 登录用户模式切换

状态：`BLOCKED`

阻塞：课程、训练和评估要求请求`roletype`与账号`userType`一致，而现有`POST /user/{id}`忽略`userType`。

恢复条件：受会话保护的后端契约仅允许本人`child`/`elder`持久化；客户端在成功后以`GET /user/{id}`读回同一用户和目标模式，之后才更新Keystore会话并失效课程/训练上下文。失败、忽略或读回不一致时保持原模式与会话。

## P7.5d 完整舌体动画接入

状态：`IN_PROGRESS`

目标：按2026-11-11用户确认，将当前Web的完整舌体动画接入Android，正常参考与本次录音并排显示，保留原生录音、会话、上传和声音回放。当前任务明确授权同步新增Java代理和AI轨迹接口；不改评估、课程、数据库结构或旧Widget接口。

事实来源：Android基线`1d9bfc74`、后端基线`e994cda9`及当前Web工作树。复用文件的精确哈希保存在`app/src/main/assets/tongue-motion/viewer-manifest.json`。

验收：真实推理结果经Java返回客户端；模板一致；标准音与本次录音可回听并驱动两侧动画；切换、失败重试、离页清理明确；通过单测、相关契约和完整质量门禁；按设备实际支持的方式，以显式串号安装并验证。当前鸿蒙平板沿卓易通路径核对；HDC操作不能替代独立Android设备的仪器测试。当前尚未完成真机验收，历史P5/P7/P8外部音频门禁保持不变。

本轮证据：三个变体各250项单测通过，`qualityGate`通过；Java相关12项、AI相关10项通过；合成账号与标准音经正式HTTPS入口完成推理（75.531秒）。详见[接口与模型验证](../../evidence/p7.5d-mobile-motion-2026-11-11.md)。用户已要求继续开发；2026-11-12经MTP回读校验与正常安装界面完成平板更新，关于页核对`0.1.1-debug`，但用户确认动画区域空白。当前修复候选`0.1.2-debug`已通过完整门禁及Android API35的2项定向仪器测试，已传入平板并回读校验，尚待平板解锁后确认安装及显示。详见[平板核查记录](../../evidence/p7.5d-tablet-webview-2026-11-12.md)。实际设备与兼容环境见[当前真机记录](../reference/development-environment.md#当前真机)。下一步先依照候选的加载状态定位空白，再完成真实录音、并排动画和回听；模拟器结果不替代本次平板验收。

范围与实现契约见[康复规范](../topics/evaluation-rehab.md#康复)。只允许本地提交，不推送远程。

## 延期但未豁免门禁

- P5.4b2a2 `BLOCKED`：Galaxy S23人工听感、有线/USB-C/蓝牙输入输出与路由变化、真实来电及恢复。
- P5.4b2b `BLOCKED`：Android 12/API31手机同类场景，当前缺设备。
- ADR-056只允许继续实现；上述事项仍阻止P5退出、依赖真实录放的P7节点标记`VERIFIED`及P8交付。
- P7.3g `IN_PROGRESS`：真实`recordTraining`副作用核验与精确回滚待执行。
- P7.5c `BLOCKED`：Android 12真机已验证单次TLS multipart在`180.118`秒由原生OkHttp调用边界超时、无自动重试且调用归零；软件收尾完成。仍须关闭P5.4b2a2/b的Galaxy S23真实耳机/路由/来电和Android 12手机同矩阵，当前只有不具备蜂窝通话能力的Android 12平板在线。

## 严格下一步

1. 由Java后端关闭P7.4b的公网multipart与绑定缺口。
2. 关闭P7.4b真实验收，再实施P7.4c/P7.4d。
3. 收尾P7.3g和P3.16；恢复P7.5c延期硬件验收，最后进入P8。
