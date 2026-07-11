# 迁移进度

最后更新：2026-07-12

## 当前状态

- 当前阶段：P1 工程底座。
- 当前任务：P1.1 创建Gradle Kotlin DSL工程、版本目录、Gradle Wrapper和本地构建验证任务。
- 总体状态：`IN_PROGRESS`。
- Android工程：尚未创建。
- 当前阻塞：P1.1无阻塞。完整语音矩阵在P6前关闭；旧签名、渠道、供应商轮换与上传方案在P8前关闭。

## 已完成

| 日期 | 任务 | 结果 | 证据 |
|---|---|---|---|
| 2026-07-11 | P0.1 | 创建原生迁移目录与 `docs/` | 工程目录 |
| 2026-07-11 | P0.1 | 建立章程、架构、路线图、矩阵、门禁、风险和决策文档 | `docs/*.md` |
| 2026-07-11 | P0.2部分 | 确认Widget为APICloud `mx-app`，包名 `com.yuanyin.children` | Widget `.yonstudio/.project` |
| 2026-07-11 | P0.2部分 | 归档 `libdetecttone`与 `hcopyCustom`资料 | Widget `native-migration/legacy-audio-modules` |
| 2026-07-11 | 调研 | 核对架构、自适应、目标API、16 KB、权限和签名官方要求 | `docs/reference/sources.md` |
| 2026-07-11 | P0.6部分 | 核验华为 `MRO-W00`平板：Android 12/API 31、ARM64、2800x1840 | `docs/reference/development-environment.md` |
| 2026-07-11 | P1前置环境 | 在 D 盘安装SDK、API 35/36、模拟器、NDK 28.2和CMake，并创建三个AVD | `docs/reference/development-environment.md` |
| 2026-07-11 | P1.6前置验证 | 启动API 35的16 KB模拟器并确认 `PAGE_SIZE=16384` | `docs/reference/development-environment.md` |
| 2026-07-11 | P0.1 | 固化 Codex 任务契约、权限边界、验证和完成报告规则 | `AGENTS.md` |
| 2026-07-11 | P0.1 | 收敛文档职责，顶层文档由 14 份降至 8 份并建立扩展规则 | `docs/README.md` |
| 2026-07-11 | P0.1 | 初始化 Git 仓库并将默认分支设为 `main` | `.git/` |
| 2026-07-11 | P0.2 | 生成120页面、27脚本、20动态模板、模块、权限和导航机器快照 | `evidence/p0/widget-inventory.json` |
| 2026-07-11 | P0.3部分 | 从远程权威文档生成57接口脱敏契约快照 | `evidence/p0/backend-contract.json` |
| 2026-07-11 | P0.3阻塞 | 内网健康检查UP，但公网健康地址返回HTTP 200加403 HTML | `docs/reference/p0-baseline.md` |
| 2026-07-11 | P0.4部分 | 采集旧APK版本、签名证书、五次启动和内存基线 | `docs/reference/p0-baseline.md` |
| 2026-07-11 | P0.5部分 | 用归档ARM64旧模块重复生成一致算法值、WAV和PLP哈希 | `tools/p0/LegacyAudioProbe.java`、`docs/reference/p0-baseline.md` |
| 2026-07-11 | P0.6部分 | 决定最低Android 12/API 31和发布ABI arm64-v8a | `docs/DECISIONS.md#已决定` |
| 2026-07-11 | P0.6阻塞 | 已安装APK证书可识别，但指定目录未找到匹配私钥容器 | `docs/reference/p0-baseline.md` |
| 2026-07-11 | P0.7阻塞 | 确认Widget历史含第三方Secret，后端无短期上传token端点 | `docs/reference/p0-baseline.md` |
| 2026-07-12 | P0.3 | 确认Widget实际使用 `10.10.16.135:5000/lansys`，Nginx和Java健康检查均UP | `docs/reference/p0-baseline.md` |
| 2026-07-12 | P0.4 | 经用户授权使用真机保存账号完成登录和五个主入口采集 | `evidence/private/p0-2026-07-12/`（Git忽略） |
| 2026-07-12 | P0阶段 | 将语音最终等价移至P6、签名/渠道/供应商治理移至P8，P0达到开工条件 | `docs/ROADMAP.md`、`docs/DECISIONS.md` |

## 下一步（严格顺序）

1. P1.1 创建Gradle Kotlin DSL工程、版本目录、Gradle Wrapper和本地构建验证任务，不生成远程CI配置。
2. P1.2 配置开发/测试/发布变体，默认后端为 `http://10.10.16.135:5000/lansys/`。
3. 通过Network Security Config只放行内网后端IP，不全局开放HTTP。
4. P1.3 建立Compose主题和手机/平板自适应空壳。
5. P1.4-P1.6建立网络、日志脱敏、测试和16 KB验证。

## 会话记录模板

每轮实现后追加：

```text
日期：YYYY-MM-DD
任务：P?.?
修改：
验证：
清理：<删除的废弃内容及引用检查；无则说明检查结果>
计划偏差：<原预期与实际情况；无则写无>
计划调整：<调整原因、影响范围和新基线；无则写无>
决策：
风险：
未完成：
下一步：
提交：<hash；提交前记录可写“见包含本记录的提交”，完成报告必须给出实际hash>
```

禁止只写“已完成”；验证栏必须包含命令、报告、截图、设备或样本路径。

## 会话记录

```text
日期：2026-07-11
任务：P0.1
修改：合并项目/架构与质量/安全文档；专题和参考资料分类；Codex规则回归AGENTS.md
验证：rg旧路径结果0处；Markdown本地链接断链0处；顶层文档8份、总计11份；状态值检查通过
决策：根目录只保存全项目当前事实源；不为单次会话新增总结文档
风险：无新增风险
未完成：无
下一步：P0.6 收集目标手机、最低Android版本、CPU ABI和发布渠道
提交：当前目录未初始化Git，无法提交
```

```text
日期：2026-07-11
任务：P0.1
修改：在原生迁移工程根目录初始化Git仓库，默认分支设为main
验证：git rev-parse --show-toplevel；git branch --show-current；git status --short --branch
决策：无新增决策
风险：无新增风险
未完成：尚未创建初始提交
下一步：P0.6 收集目标手机、最低Android版本、CPU ABI和发布渠道
提交：尚未提交，等待初始提交范围确认
```

```text
日期：2026-07-11
任务：P0.2-P0.7
修改：生成Widget与后端机器快照；建立旧音频探针；固定Android 12/API 31与arm64-v8a；记录签名、性能、契约和Secret证据
验证：120页面/27脚本/11训练模板/9评估模板；57唯一接口；两次旧模块输出一致；五次真机启动；APK证书与私钥文件搜索
决策：minSdk=31；发布必须包含arm64-v8a；发布渠道暂不确定
风险：公网代理异常、真实账号污染、黄金矩阵缺失、旧私钥缺失、凭据未轮换
未完成：P0.3、P0.4、P0.5、P0.6、P0.7未达到退出条件，P0总体BLOCKED
下一步：按“下一步（严格顺序）”解除外部阻塞，不创建Android工程
提交：尚未提交
```

```text
日期：2026-07-12
任务：P0.3-P0.7阶段重划
修改：确认内网Java后端地址；授权采集真机真实账号五入口；简化P0；将语音最终等价移至P6，将签名/渠道/供应商治理移至P8
验证：10.10.16.135:5000与:8080健康检查UP；真机登录成功；训练、康复、课程、资讯、我的均加载；私有截图受.gitignore保护
决策：复用现有Java后端，不恢复公网域名，不重写后端；P0达到原生工程开工条件
风险：内网HTTP需最小范围明文例外；私有证据不得进入Git
未完成：Android工程尚未创建
下一步：P1.1创建Gradle Kotlin DSL工程和基础CI
提交：尚未提交
```

```text
日期：2026-07-12
任务：项目执行规则
修改：将路线图明确为可更新执行基线，并补充计划偏差、影响评估和修订流程
验证：AGENTS.md、ROADMAP.md、README.md、DECISIONS.md和PROGRESS.md规则一致
清理：审计仓库文件和旧文档路径，未发现可安全删除的废弃内容；私有证据继续受.gitignore保护
计划偏差：原规则只要求计划变化时更新文档，没有明确要求根据实际证据主动重新规划
计划调整：实际情况偏离预期时先记录证据；涉及阶段、范围、顺序、依赖或验收条件时先修订路线图，再继续实施
决策：实际证据优先于原计划假设；节点验收前清理废弃内容，验收后立即提交Git；两者均不得降低现有门禁
风险：无新增风险
未完成：无
下一步：按更新后的规则执行P1.1
提交：见包含本记录的初始P0提交
```

```text
日期：2026-07-12
任务：P1.1范围调整
修改：记录当前只使用本地Git；P1.1由远程CI改为可重复执行的本地构建验证
验证：git remote -v无输出；AGENTS.md、ROADMAP.md、DECISIONS.md和PROGRESS.md边界一致
清理：未生成.github或其他平台CI文件，无废弃内容需要删除
计划偏差：原P1.1包含基础CI，但当前未选择代码托管平台且用户明确暂不提交GitHub
计划调整：保留Gradle本地构建和测试门禁；远程CI推迟到用户明确指定托管平台后再加入路线图
决策：当前不创建远程仓库、不添加remote、不执行push，仅按节点提交本地main分支
风险：本地提交暂时没有异机备份；不影响P1开发，但需由用户自行保障磁盘数据安全
未完成：P1.1工程实现尚未开始
下一步：按调整后的范围执行P1.1
提交：见包含本记录的本地Git提交
```
