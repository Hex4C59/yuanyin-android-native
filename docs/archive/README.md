# 历史文档入口

本目录只保存审计和兼容考证信息，不是当前规则或任务状态源。AI 默认不得读取本目录；只有当前任务或主题文档明确要求追溯原因、原始证据或提交来源时才按精确链接读取。

## DOC-001 前的完整原文

文档重构前的完整历史由本地 Git 不可变对象保留，不复制第二份可漂移正文：

- `docs/PROGRESS.md`：blob `b59586dae6a8692a6bff11887cae93476960bb66`，最后变更提交 `5d537558fb12a0103b79f33724a82a011ce23236`。
- `docs/DECISIONS.md`：blob `b87ba3ecfa32493e8c96e38901de029fb9bdd737`，最后变更提交 `be632bec7fd63966aa04a529d7e1a6d7b709dc3d`。

只读恢复示例：`git show <blob>`。这些对象包含原始会话顺序、失败记录、证据路径以及“见包含本记录的提交”等原始措辞；DOC-001 的提交不得冒充对应业务实现提交。

迁移基线、范围与保真要求见 [migration-baseline.md](migration-baseline.md)。
