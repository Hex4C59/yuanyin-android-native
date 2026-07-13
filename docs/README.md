# 文档入口

`docs/` 只保存当前有效的项目事实。先从本页选择需要的文档，不要求每轮通读全部内容。

## 每轮必读

| 文档 | 回答的问题 | 更新时机 |
|---|---|---|
| [PROJECT.md](PROJECT.md) | 项目为何存在，哪些范围和架构约束不可偏离？ | 范围或长期架构改变时 |
| [ROADMAP.md](ROADMAP.md) | 当前阶段有哪些任务、依赖和退出条件？ | 计划或任务顺序改变时 |
| [PROGRESS.md](PROGRESS.md) | 现在做到哪里、下一步和阻塞是什么？ | 每个验收单元结束时 |

## 按需读取

| 文档 | 唯一职责 |
|---|---|
| [FEATURES.md](FEATURES.md) | Widget 到原生功能的状态与等价证据 |
| [QUALITY.md](QUALITY.md) | 测试、安全、权限、隐私和本地交付门禁 |
| [DECISIONS.md](DECISIONS.md) | 已批准和待批准的长期决策 |
| [RISKS.md](RISKS.md) | 未关闭风险、影响、缓解措施和状态 |
| [guides/development-loop.md](guides/development-loop.md) | 分层开发反馈、风险等级、定向验证和文档触发条件 |
| [guides/native-audio.md](guides/native-audio.md) | 录音、播放、JNI 和语音算法迁移约束 |
| [reference/development-environment.md](reference/development-environment.md) | 已核验的本机工具链、设备和命令 |
| [reference/p0-baseline.md](reference/p0-baseline.md) | P0清单、契约、旧客户端、语音、设备和密钥证据 |
| [reference/sources.md](reference/sources.md) | 外部官方资料、查询日期和落实项 |

Codex 的执行权限、任务契约和完成报告格式只在根 [AGENTS.md](../AGENTS.md) 维护，项目文档不再复制一份。

## 目录规则

- `docs/` 根目录只放全项目的当前事实源和状态表。
- `guides/` 放需要跨阶段复用的专题实现约束。
- `reference/` 放环境事实、外部资料和可复核证据，不承载项目状态。
- 临时调查结果应进入对应任务的证据目录或 `PROGRESS.md`，不为每次会话新建总结文档。
- 将来需要保留已失效材料时才创建 `archive/`；归档内容不得继续作为当前事实源。
- 每个任务节点验收前清理已废弃且无引用的文件、文档和生成物；只有不可再生成且具备审计、兼容或验收价值的材料才归档。

## 新增与维护

新建文档前必须同时满足：现有文档无法合理容纳、内容有明确维护触发条件、在本索引中有唯一入口。文件名使用稳定的语义名称，不再使用序号表达阅读顺序。

- 计划是可更新基线；实际情况偏离预期时记录证据并评估影响。改变阶段、范围、顺序、依赖或验收条件时先改 `ROADMAP.md`，再按新计划执行。
- 完成功能后更新 `PROGRESS.md` 和 `FEATURES.md`。
- 每个可独立验收的任务节点验证和清理完成后立即提交 Git；不得把多个已完成节点长期堆在工作区。
- 长期选择更新 `DECISIONS.md`；新风险更新 `RISKS.md`。
- 易变化的外部要求注明查询日期；只有未来恢复渠道发布时才重新启用并复核商店要求。
- 状态只使用 `NOT_STARTED`、`IN_PROGRESS`、`BLOCKED`、`VERIFIED`。
