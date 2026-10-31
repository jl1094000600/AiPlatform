# 平台需要修复的缺陷

**最新复验：** 原19项对应失败断言全部转绿；16项在自动化范围通过，DEF-007/012/013部分修复。补充和真实操作确认7类待修复问题，见[复验报告](REPAIR_VERIFICATION_2026-10-31.md)。下文“当前结果”是首次发现时的原始记录；最新处置也记录在defects.json。

基线：`00978f0`；2026-10-31。本轮保留业务代码，不将失败用例改成通过。以下19项归并了多条失败断言；其中明确标注了条件性健壮性、界面及内部合同问题，不能一概视为外部安全漏洞。

优先级：P1优先修复，影响核心功能、隔离、幂等、恢复或治理；P2常规功能与边界修复；P3内部合同改进。未发现或宣称P0已证实漏洞。

| 编号 | 优先级 | 分类 | 问题 |
|---|---|---|---|
| DEF-001 | P1 | 已复现 | [讨论页默认参数被后端拒绝](#def-001) |
| DEF-002 | P1 | 已复现 | [草稿无法从页面确认执行](#def-002) |
| DEF-003 | P1 | 已复现 | [跨项目私聊与协作内容污染](#def-003) |
| DEF-004 | P2 | 条件性健壮性缺口 | [HTTP200业务错误被显示为空成功](#def-004) |
| DEF-005 | P1 | 已复现 | [讨论响应丢失后重试可能重复落库](#def-005) |
| DEF-006 | P2 | 界面权限缺口 | [只读用户仍能提交执行操作](#def-006) |
| DEF-007 | P2 | 已复现 | [计费筛选非法输入静默成功](#def-007) |
| DEF-008 | P2 | 已复现 | [账单CSV没有转义导致串列或伪行](#def-008) |
| DEF-009 | P1 | 已复现 | [Prompt样例更新删除未校验父资源](#def-009) |
| DEF-010 | P3 | 内部异常合同缺口 | [空ASR会话ID抛NPE](#def-010) |
| DEF-011 | P2 | 已复现 | [记忆策略允许保存不可解析枚举](#def-011) |
| DEF-012 | P1 | 已复现 | [工作流生产入口未接租约恢复链路](#def-012) |
| DEF-013 | P1 | 已复现 | [有效工作流租约可被另一worker覆盖](#def-013) |
| DEF-014 | P1 | 已复现 | [审批等待状态心跳不能续租](#def-014) |
| DEF-015 | P1 | 已复现 | [非数值Embedding被转成零向量写入](#def-015) |
| DEF-016 | P1 | 已复现 | [后续策略将高风险降为中风险](#def-016) |
| DEF-017 | P1 | 已复现 | [无效阻断策略可静默失效](#def-017) |
| DEF-018 | P2 | 已复现 | [禁用空标题规则导致质量标准保存NPE](#def-018) |
| DEF-019 | P2 | 已复现 | [负预算产生负Token账目](#def-019) |

## DEF-001

**讨论页默认参数被后端拒绝**（P1，已复现）

**复现：** 打开项目作战室，加载共享讨论。

**当前结果：** 页面发送limit=100，后端MAX_LIMIT=50，加载失败。

**正确结果：** 默认请求符合后端分页合同并显示消息。

**代码：** [front/src/views/ProjectWarRoom.vue](../front/src/views/ProjectWarRoom.vue#L1046)。

**测试：** [ProjectCollaborationScenarios.test.js](../front/src/__tests__/ProjectCollaborationScenarios.test.js)：`COL-F01`。

**修复建议 / 验收：** 统一分页上限；增加页面请求到真实Controller的成功链路；对应失败测试转绿后执行平台完整回归。

## DEF-002

**草稿无法从页面确认执行**（P1，已复现）

**复现：** 新建或获得DRAFT草稿，选择Agent后点击确认执行。

**当前结果：** 请求只有expectedVersion和幂等键；缺agentId，后端必填校验拒绝。

**正确结果：** 用户能选择Agent，确认时携带agentId及可选处理人。

**代码：** [front/src/views/ProjectWarRoom.vue](../front/src/views/ProjectWarRoom.vue#L1164)。

**测试：** [ProjectCollaborationScenarios.test.js](../front/src/__tests__/ProjectCollaborationScenarios.test.js)：`COL-F02`。

**修复建议 / 验收：** 增加明确的Agent选择和确认交互，按冻结DTO提交参数；对应失败测试转绿后执行平台完整回归。

## DEF-003

**跨项目私聊与协作内容污染**（P1，已复现）

**复现：** A项目开始私聊或加载讨论/草稿，切换到B，再完成A的旧响应；另检查未发送输入。

**当前结果：** 协作状态未清空，旧响应覆盖B；私聊旧输入也保留，可能被错误转入B的草稿。

**正确结果：** 项目切换清空私密会话、输入和协作数据，旧请求不能更新当前项目。

**代码：** [front/src/views/ProjectWarRoom.vue](../front/src/views/ProjectWarRoom.vue#L485)。

**测试：** [ProjectCollaborationScenarios.test.js](../front/src/__tests__/ProjectCollaborationScenarios.test.js)：`COL-F03`, `COL-F04`, `COL-F05`, `COL-F06`, `COL-F18`。

**修复建议 / 验收：** 为协作各区使用项目版本/请求代次校验；切换时清空状态与私聊组件输入；对应失败测试转绿后执行平台完整回归。

## DEF-004

**HTTP200业务错误被显示为空成功**（P2，条件性健壮性缺口）

**复现：** 受控接口返回HTTP200且信封code=403、data=null。

**当前结果：** 讨论/草稿变空，协调结果被当作数据，私聊显示无回答；未显示业务错误。

**正确结果：** 按业务code判断成功，保留真实失败信息。

**代码：** [front/src/views/ProjectWarRoom.vue](../front/src/views/ProjectWarRoom.vue#L1040)。

**测试：** [ProjectCollaborationScenarios.test.js](../front/src/__tests__/ProjectCollaborationScenarios.test.js)：`COL-F08`, `COL-F09`, `COL-F10`, `COL-F11`。

**修复建议 / 验收：** 复用projectResponseData解包；此项为故障响应注入证据，不宣称当前这些接口固定返回该错误组合；对应失败测试转绿后执行平台完整回归。

## DEF-005

**讨论响应丢失后重试可能重复落库**（P1，已复现）

**复现：** 服务器已保存讨论但响应丢失，用户原内容重试。

**当前结果：** 每次生成新的幂等键，服务器无法识别同一次发送重试。

**正确结果：** 同一发送操作重试复用身份，成功或切换项目后再清理。

**代码：** [front/src/views/ProjectWarRoom.vue](../front/src/views/ProjectWarRoom.vue#L1064)。

**测试：** [ProjectCollaborationScenarios.test.js](../front/src/__tests__/ProjectCollaborationScenarios.test.js)：`COL-F14`。

**修复建议 / 验收：** 保留待发送内容及幂等键，服务端继续验证相同键的内容一致性；对应失败测试转绿后执行平台完整回归。

## DEF-006

**只读用户仍能提交执行操作**（P2，界面权限缺口）

**复现：** 以只有view权限的用户打开协作区，点击协调、创建或确认草稿。

**当前结果：** 页面没有执行权限门禁，仍提交写请求，最终依赖后端403。

**正确结果：** 只读用户看不到可用的执行按钮，过期点击也在客户端阻止并解释原因。

**代码：** [front/src/views/ProjectWarRoom.vue](../front/src/views/ProjectWarRoom.vue#L1074)。

**测试：** [ProjectCollaborationScenarios.test.js](../front/src/__tests__/ProjectCollaborationScenarios.test.js)：`COL-F15`。

**修复建议 / 验收：** 将canExecute传递到子面板并校验处理函数；后端权限不能放宽；这不是已证实的后端越权；对应失败测试转绿后执行平台完整回归。

## DEF-007

**计费筛选非法输入静默成功**（P2，已复现）

**复现：** 提交startDate晚于endDate，或source=bad-source。

**当前结果：** 反向日期返回空趋势；未知来源查询两个账本，扩大结果。

**正确结果：** 非法条件返回明确客户端错误，不改变筛选含义。

**代码：** [backend/src/main/java/com/aipal/service/BillingService.java](../backend/src/main/java/com/aipal/service/BillingService.java#L126)。

**测试：** [BillingBusinessScenariosTest.java](../backend/src/test/java/com/aipal/service/BillingBusinessScenariosTest.java)：`reversedDateRangeIsRejectedInsteadOfReturningAnEmptySuccess`, `unknownLedgerSourceCannotSilentlyBroadenTheQuery`。

**修复建议 / 验收：** 校验日期顺序和来源枚举，并对查询范围设明确上限；对应失败测试转绿后执行平台完整回归。

## DEF-008

**账单CSV没有转义导致串列或伪行**（P2，已复现）

**复现：** 用户名含逗号、双引号或换行后导出账单。

**当前结果：** 直接拼接原始字段，导出后列数或记录数改变。

**正确结果：** CSV字段按标准转义，导出再解析保持原始字段与记录数。

**代码：** [backend/src/main/java/com/aipal/service/BillingService.java](../backend/src/main/java/com/aipal/service/BillingService.java#L105)。

**测试：** [BillingBusinessScenariosTest.java](../backend/src/test/java/com/aipal/service/BillingBusinessScenariosTest.java)：`billExportQuotesCommasQuotesAndNewlines`。

**修复建议 / 验收：** 使用CSV写入器或统一正确转义；另补公式前缀的产品策略与验收；对应失败测试转绿后执行平台完整回归。

## DEF-009

**Prompt样例更新删除未校验父资源**（P1，已复现）

**复现：** 在Prompt A的URL传入Prompt B的caseId进行更新或删除。

**当前结果：** 校验A存在后直接按caseId写B的样例，没有验证所属Prompt。

**正确结果：** 父子资源不匹配时拒绝，B数据不改变。

**代码：** [backend/src/main/java/com/aipal/service/PromptEngineeringService.java](../backend/src/main/java/com/aipal/service/PromptEngineeringService.java#L203)。

**测试：** [PromptBusinessScenariosTest.java](../backend/src/test/java/com/aipal/service/PromptBusinessScenariosTest.java)：`updateCannotUseAnotherPromptsTestCaseId`, `deleteCannotUseAnotherPromptsTestCaseId`。

**修复建议 / 验收：** 查询和更新均绑定promptId与caseId，并保留租户授权；不从该证据推断跨租户拦截器失效；对应失败测试转绿后执行平台完整回归。

## DEF-010

**空ASR会话ID抛NPE**（P3，内部异常合同缺口）

**复现：** 调用requireSession(null,token)。

**当前结果：** ConcurrentHashMap.get(null)抛NullPointerException。

**正确结果：** 非法会话输入统一受控拒绝。

**代码：** [backend/src/main/java/com/aipal/service/RealtimeAsrSessionService.java](../backend/src/main/java/com/aipal/service/RealtimeAsrSessionService.java#L48)。

**测试：** [RealtimeAsrBusinessScenariosTest.java](../backend/src/test/java/com/aipal/service/RealtimeAsrBusinessScenariosTest.java)：`invalidSessionIdIsAControlledClientError`。

**修复建议 / 验收：** 查询前校验sessionId；现有WebSocket入口已catch RuntimeException，因此不是已证实的未捕获外部500；对应失败测试转绿后执行平台完整回归。

## DEF-011

**记忆策略允许保存不可解析枚举**（P2，已复现）

**复现：** 提交未知recallMode或scopeType并保存。

**当前结果：** 策略正常写入，策略解析/回退无法保证符合用户选择。

**正确结果：** 只允许支持的枚举与合法scopeKey，非法输入无写入。

**代码：** [backend/src/main/java/com/aipal/service/memory/MemoryPolicyService.java](../backend/src/main/java/com/aipal/service/memory/MemoryPolicyService.java#L43)。

**测试：** [MemoryPolicyBusinessScenariosTest.java](../backend/src/test/java/com/aipal/service/memory/MemoryPolicyBusinessScenariosTest.java)：`invalidRecallModeIsRejected`, `unknownScopeTypeCannotCreateAnUnresolvablePolicy`。

**修复建议 / 验收：** 按RecallMode和MemoryScopeType及支持的策略范围验证，并补旧数据迁移；对应失败测试转绿后执行平台完整回归。

## DEF-012

**工作流生产入口未接租约恢复链路**（P1，已复现）

**复现：** 从triggerWorkflow启动执行并检查执行前的租约领取，再模拟进程退出。

**当前结果：** 正常入口从未调用acquireLease；恢复扫描也未接生产定时入口，重启后存在残留RUNNING风险。

**正确结果：** 执行实际领取、续租，过期扫描在可信租户上下文运行并关闭孤儿状态。

**代码：** [backend/src/main/java/com/aipal/service/WorkflowExecutionServiceImpl.java](../backend/src/main/java/com/aipal/service/WorkflowExecutionServiceImpl.java#L128)。

**测试：** [WorkflowExecutionServiceImplTest.java](../backend/src/test/java/com/aipal/service/WorkflowExecutionServiceImplTest.java)：`productionEntryAcquiresARecoveryLeaseBeforeRunning`。

**修复建议 / 验收：** 接数据库CAS领取、owner/fencing、心跳与恢复调度；按可幂等边界决定失败关闭或续跑；对应失败测试转绿后执行平台完整回归。

## DEF-013

**有效工作流租约可被另一worker覆盖**（P1，已复现）

**复现：** 数据库中worker-a持有未过期租约，worker-b调用领取。

**当前结果：** owner变成worker-b，无原租约和终态条件。

**正确结果：** 有效owner保持不变，竞争者明确得知领取失败。

**代码：** [backend/src/main/java/com/aipal/service/WorkflowReliabilityService.java](../backend/src/main/java/com/aipal/service/WorkflowReliabilityService.java#L162)。

**测试：** [WorkflowDatabaseScenariosTest.java](../backend/src/test/java/com/aipal/service/WorkflowDatabaseScenariosTest.java)：`leaseCannotBeStolenFromALiveOwner`。

**修复建议 / 验收：** 领取使用原子条件更新，只允许空闲/过期可领取状态；返回领取结果并防止旧worker写入；对应失败测试转绿后执行平台完整回归。

## DEF-014

**审批等待状态心跳不能续租**（P1，已复现）

**复现：** WAITING_APPROVAL状态下由当前owner心跳，然后执行过期扫描。

**当前结果：** heartbeat仅更新RUNNING，等待状态租约不变并可能被回收为FAILED。

**正确结果：** 合法审批等待持续受租约保护，非owner不能续租。

**代码：** [backend/src/main/java/com/aipal/service/WorkflowReliabilityService.java](../backend/src/main/java/com/aipal/service/WorkflowReliabilityService.java#L169)。

**测试：** [WorkflowDatabaseScenariosTest.java](../backend/src/test/java/com/aipal/service/WorkflowDatabaseScenariosTest.java)：`approvalPauseContinuesRenewingItsWorkersLease`。

**修复建议 / 验收：** 续租状态包含合法WAITING状态并与取消、超时和终态竞争测试一起验证；对应失败测试转绿后执行平台完整回归。

## DEF-015

**非数值Embedding被转成零向量写入**（P1，已复现）

**复现：** Embedding响应返回字符串和null组成的vector。

**当前结果：** asDouble把非法值转为0，导入显示SUCCESS，非法向量写入向量库。

**正确结果：** 非数字、非有限值、维度不一致均失败且不写入。

**代码：** [backend/src/main/java/com/aipal/service/RagService.java](../backend/src/main/java/com/aipal/service/RagService.java#L275)。

**测试：** [RagBusinessScenariosTest.java](../backend/src/test/java/com/aipal/service/RagBusinessScenariosTest.java)：`nonnumericEmbeddingValuesAreRejectedInsteadOfConvertedToZero`。

**修复建议 / 验收：** 校验每个向量元素、维度、index和批次数量，保持失败记录与重试幂等；对应失败测试转绿后执行平台完整回归。

## DEF-016

**后续策略将高风险降为中风险**（P1，已复现）

**复现：** 先命中CRITICAL，再命中MAJOR策略。

**当前结果：** riskScore仍高但riskLevel被覆盖为MEDIUM。

**正确结果：** 风险取所有命中项最高等级，与规则顺序无关。

**代码：** [backend/src/main/java/com/aipal/service/AiOutputGovernanceService.java](../backend/src/main/java/com/aipal/service/AiOutputGovernanceService.java#L282)。

**测试：** [GovernanceBusinessScenariosTest.java](../backend/src/test/java/com/aipal/service/GovernanceBusinessScenariosTest.java)：`laterMajorMatchCannotDowngradeACriticalFinding`。

**修复建议 / 验收：** 按风险等级单调合并，并同时验证风险分数和阻断状态不回退；对应失败测试转绿后执行平台完整回归。

## DEF-017

**无效阻断策略可静默失效**（P1，已复现）

**复现：** 保存错误正则或拼错detectorType的阻断策略后扫描。

**当前结果：** 创建不校验正则/枚举；匹配错误返回false，相当于规则永不命中。

**正确结果：** 创建时拒绝无效策略；已存在坏策略执行时显式失败关闭。

**代码：** [backend/src/main/java/com/aipal/service/AiOutputGovernanceService.java](../backend/src/main/java/com/aipal/service/AiOutputGovernanceService.java#L239)。

**测试：** [GovernanceBusinessScenariosTest.java](../backend/src/test/java/com/aipal/service/GovernanceBusinessScenariosTest.java)：`malformedBlockingRegexIsRejectedAtPolicyCreation`, `unknownDetectorCannotSilentlyDisableABlockingPolicy`。

**修复建议 / 验收：** 保存时编译正则并验证配置schema和枚举，执行异常形成可见阻断错误；对应失败测试转绿后执行平台完整回归。

## DEF-018

**禁用空标题规则导致质量标准保存NPE**（P2，已复现）

**复现：** 创建质量标准并包含enabled=false且无title的规则。

**当前结果：** 校验允许禁用规则无标题，写入阶段仍调用title.trim()。

**正确结果：** 按合同允许禁用空规则或明确400拒绝，不能内部NPE。

**代码：** [backend/src/main/java/com/aipal/service/CodeQualityService.java](../backend/src/main/java/com/aipal/service/CodeQualityService.java#L257)。

**测试：** [DeliveryConfigurationScenariosTest.java](../backend/src/test/java/com/aipal/service/DeliveryConfigurationScenariosTest.java)：`blankDisabledRuleDoesNotCrashStandardCreation`。

**修复建议 / 验收：** 对齐校验和持久化归一化，保证整个标准与规则事务原子性；对应失败测试转绿后执行平台完整回归。

## DEF-019

**负预算产生负Token账目**（P2，已复现）

**复现：** 对空候选传入-1或-100的Token预算。

**当前结果：** remaining被归零，但tokenCount仍用原负预算计算。

**正确结果：** 已使用Token非负且不超过归一化预算。

**代码：** [backend/src/main/java/com/aipal/service/memory/MemoryBudgetAllocator.java](../backend/src/main/java/com/aipal/service/memory/MemoryBudgetAllocator.java#L23)。

**测试：** [MemoryBudgetAndTraceScenariosTest.java](../backend/src/test/java/com/aipal/service/memory/MemoryBudgetAndTraceScenariosTest.java)：`invalidNegativeBudgetCannotProduceNegativeTokenAccounting`。

**修复建议 / 验收：** 使用统一归一化预算计算分配与已用量，非法候选Token同样校验；对应失败测试转绿后执行平台完整回归。

## 尚需开发或真实环境补证的功能边界

- 独立 runner、构建/扫描/部署/训练执行隔离和完整容器加固仍需落地与验收。当前部分入口仍使用宿主进程；文件API测试通过不能替代命令执行隔离。
- 工作流试运行、节点Trace、审批等待和取消的完整页面操作仍需收口；后端API存在不代表界面业务闭环。
- H2事务、协议替身、权限切面和MockMvc不能替代真实MySQL竞争、Redis故障、容器崩溃、浏览器及UAT。
- 发布版本覆盖与在途执行冻结语义需最终统一，并以完整业务链验证；现有哈希不一致拒绝不等于用户期望的历史快照永远可执行。
- 以上边界单列为功能/验收缺口，没有为了增加缺陷数量而将未执行场景记为已证实错误。
