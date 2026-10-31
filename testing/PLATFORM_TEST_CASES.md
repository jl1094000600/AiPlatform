# 平台完整业务场景用例

最新复验与使用过程细化见[修复验收报告](REPAIR_VERIFICATION_2026-10-31.md)和[画板36条操作用例](USER_JOURNEY_ACCEPTANCE.md)。本文件保留173个主场景的设计基线。

基线：`00978f0`；2026-10-31。范围遵循用户确认：平台内 Agent 管理与运行治理保留，独立 Agent 业务能力暂缓。

覆盖 21 个业务域、173 个已识别场景。每项是业务验收单元，不把 356 条路由乘以模板维度虚增为已执行用例。实际自动化结果见 [RESULTS.md](RESULTS.md)。

状态：AUTOMATED＝有直接断言；PARTIAL＝部分自动化；DESIGNED＝已设计待实施；ENVIRONMENT＝待真实环境或浏览器执行。AUTOMATED 不表示通过。

## AUTH 登录、用户、租户与权限

平台入口：`AuthController`, `UserController`, `TenantManagementController`。

### AUTH-01 登录与当前用户

**优先级 / 状态：** P1 / PARTIAL

**前置：** 使用隔离测试数据；建立租户 A/B、授权用户和无权限用户，业务资源归属于明确租户。

**步骤：** 使用正确、错误、空密码分别登录，再查询当前用户

**预期：** 有效凭据返回可用令牌；无效凭据不创建会话；响应不含密码哈希

**证据入口：** [AuthControllerWebMvcTest.java](../backend/src/test/java/com/aipal/controller/AuthControllerWebMvcTest.java), [TenantAuthServiceTest.java](../backend/src/test/java/com/aipal/service/TenantAuthServiceTest.java), [TenantManagementControllerSecurityTest.java](../backend/src/test/java/com/aipal/controller/TenantManagementControllerSecurityTest.java), [PlatformHttpAccessScenariosTest.java](../backend/src/test/java/com/aipal/controller/PlatformHttpAccessScenariosTest.java)。具体执行状态以测试报告为准。

### AUTH-02 令牌边界

**优先级 / 状态：** P1 / PARTIAL

**前置：** 使用隔离测试数据；建立租户 A/B、授权用户和无权限用户，业务资源归属于明确租户。

**步骤：** 携带过期、篡改、缺失的 JWT 请求保护接口

**预期：** 返回未认证，业务数据库及外部系统无写入

**证据入口：** [AuthControllerWebMvcTest.java](../backend/src/test/java/com/aipal/controller/AuthControllerWebMvcTest.java), [TenantAuthServiceTest.java](../backend/src/test/java/com/aipal/service/TenantAuthServiceTest.java), [TenantManagementControllerSecurityTest.java](../backend/src/test/java/com/aipal/controller/TenantManagementControllerSecurityTest.java), [PlatformHttpAccessScenariosTest.java](../backend/src/test/java/com/aipal/controller/PlatformHttpAccessScenariosTest.java)。具体执行状态以测试报告为准。

### AUTH-03 租户切换与隔离

**优先级 / 状态：** P0 / PARTIAL

**前置：** 使用隔离测试数据；建立租户 A/B、授权用户和无权限用户，业务资源归属于明确租户。

**步骤：** 同一用户从 A 切到 B，重放 A 的资源 ID 和请求

**预期：** 每个请求使用当前有效租户，不能读取或修改 A 的资源

**证据入口：** [AuthControllerWebMvcTest.java](../backend/src/test/java/com/aipal/controller/AuthControllerWebMvcTest.java), [TenantAuthServiceTest.java](../backend/src/test/java/com/aipal/service/TenantAuthServiceTest.java), [TenantManagementControllerSecurityTest.java](../backend/src/test/java/com/aipal/controller/TenantManagementControllerSecurityTest.java)。具体执行状态以测试报告为准。

### AUTH-04 成员撤权

**优先级 / 状态：** P0 / PARTIAL

**前置：** 使用隔离测试数据；建立租户 A/B、授权用户和无权限用户，业务资源归属于明确租户。

**步骤：** 禁用用户、移除 sys_user_tenant 或撤销角色后重放请求

**预期：** 权限立即按有效状态判定，不依赖旧页面缓存

**证据入口：** [AuthControllerWebMvcTest.java](../backend/src/test/java/com/aipal/controller/AuthControllerWebMvcTest.java), [TenantAuthServiceTest.java](../backend/src/test/java/com/aipal/service/TenantAuthServiceTest.java), [TenantManagementControllerSecurityTest.java](../backend/src/test/java/com/aipal/controller/TenantManagementControllerSecurityTest.java)。具体执行状态以测试报告为准。

### AUTH-05 管理员授权边界

**优先级 / 状态：** P1 / PARTIAL

**前置：** 使用隔离测试数据；建立租户 A/B、授权用户和无权限用户，业务资源归属于明确租户。

**步骤：** 普通管理员和平台管理员分别访问租户、用户、角色、菜单

**预期：** 只开放各自管理范围，项目成员门禁仍成立

**证据入口：** [AuthControllerWebMvcTest.java](../backend/src/test/java/com/aipal/controller/AuthControllerWebMvcTest.java), [TenantAuthServiceTest.java](../backend/src/test/java/com/aipal/service/TenantAuthServiceTest.java), [TenantManagementControllerSecurityTest.java](../backend/src/test/java/com/aipal/controller/TenantManagementControllerSecurityTest.java)。具体执行状态以测试报告为准。

### AUTH-06 用户与角色维护

**优先级 / 状态：** P1 / DESIGNED

**前置：** 使用隔离测试数据；建立租户 A/B、授权用户和无权限用户，业务资源归属于明确租户。

**步骤：** 创建、修改、停用用户，分配和删除角色，重复用户名提交

**预期：** 唯一性与引用约束生效；失败无半成品关系

### AUTH-07 权限迁移重复执行

**优先级 / 状态：** P0 / DESIGNED

**前置：** 使用隔离测试数据；建立租户 A/B、授权用户和无权限用户，业务资源归属于明确租户。

**步骤：** 对空库与已有角色库执行权限种子两次，再重启

**预期：** 菜单与权限不重复，显式撤权策略符合约定

### AUTH-08 真实登录浏览器闭环

**优先级 / 状态：** P1 / ENVIRONMENT

**前置：** 使用隔离测试数据；建立租户 A/B、授权用户和无权限用户，业务资源归属于明确租户。

**步骤：** 浏览器登录、刷新、切换租户、退出并后退页面

**预期：** 登录状态与接口一致，退出后敏感数据清理

## AGENT Agent 生命周期、配置、注册与心跳

平台入口：`AgentController`, `AgentConfigController`, `AgentRegistryController`, `HeartbeatController`, `AgentGraphEdgeController`。

### AGENT-01 Agent 创建与启停

**优先级 / 状态：** P1 / PARTIAL

**前置：** 使用隔离测试数据；建立租户 A/B、授权用户和无权限用户，业务资源归属于明确租户。

**步骤：** 创建 Agent、编辑配置、停用后发起新任务

**预期：** 字段与版本正确；停用资源不能承接新任务

**证据入口：** [AgentRegistryTenantIsolationTest.java](../backend/src/test/java/com/aipal/service/AgentRegistryTenantIsolationTest.java), [AgentRegistryCacheTenantIsolationTest.java](../backend/src/test/java/com/aipal/service/AgentRegistryCacheTenantIsolationTest.java), [HeartbeatAuthenticatorTest.java](../backend/src/test/java/com/aipal/security/HeartbeatAuthenticatorTest.java)。具体执行状态以测试报告为准。

### AGENT-02 注册与心跳隔离

**优先级 / 状态：** P0 / PARTIAL

**前置：** 使用隔离测试数据；建立租户 A/B、授权用户和无权限用户，业务资源归属于明确租户。

**步骤：** A/B 使用相同 Agent code、注册键和心跳键

**预期：** 缓存、注册记录和心跳均限定到正确租户

**证据入口：** [AgentRegistryTenantIsolationTest.java](../backend/src/test/java/com/aipal/service/AgentRegistryTenantIsolationTest.java), [AgentRegistryCacheTenantIsolationTest.java](../backend/src/test/java/com/aipal/service/AgentRegistryCacheTenantIsolationTest.java), [HeartbeatAuthenticatorTest.java](../backend/src/test/java/com/aipal/security/HeartbeatAuthenticatorTest.java)。具体执行状态以测试报告为准。

### AGENT-03 心跳认证

**优先级 / 状态：** P1 / PARTIAL

**前置：** 使用隔离测试数据；建立租户 A/B、授权用户和无权限用户，业务资源归属于明确租户。

**步骤：** 发送有效、无效、缺失及旧心跳凭据

**预期：** 只接受合法心跳，非法请求不刷新存活时间

**证据入口：** [AgentRegistryTenantIsolationTest.java](../backend/src/test/java/com/aipal/service/AgentRegistryTenantIsolationTest.java), [AgentRegistryCacheTenantIsolationTest.java](../backend/src/test/java/com/aipal/service/AgentRegistryCacheTenantIsolationTest.java), [HeartbeatAuthenticatorTest.java](../backend/src/test/java/com/aipal/security/HeartbeatAuthenticatorTest.java)。具体执行状态以测试报告为准。

### AGENT-04 心跳状态迁移

**优先级 / 状态：** P1 / DESIGNED

**前置：** 使用隔离测试数据；建立租户 A/B、授权用户和无权限用户，业务资源归属于明确租户。

**步骤：** 心跳超时后恢复发送并刷新 Agent 列表

**预期：** 在线、离线、恢复状态一致，实例不重复

### AGENT-05 运行时配置快照

**优先级 / 状态：** P1 / PARTIAL

**前置：** 使用隔离测试数据；建立租户 A/B、授权用户和无权限用户，业务资源归属于明确租户。

**步骤：** 更新工具、Skill、模型和 Prompt 后重跑旧 Run

**预期：** 旧执行使用冻结快照，新执行绑定新配置

**证据入口：** [AgentRegistryTenantIsolationTest.java](../backend/src/test/java/com/aipal/service/AgentRegistryTenantIsolationTest.java), [AgentRegistryCacheTenantIsolationTest.java](../backend/src/test/java/com/aipal/service/AgentRegistryCacheTenantIsolationTest.java), [HeartbeatAuthenticatorTest.java](../backend/src/test/java/com/aipal/security/HeartbeatAuthenticatorTest.java)。具体执行状态以测试报告为准。

### AGENT-06 图关系与版本引用

**优先级 / 状态：** P1 / DESIGNED

**前置：** 使用隔离测试数据；建立租户 A/B、授权用户和无权限用户，业务资源归属于明确租户。

**步骤：** 新增、删除、改动 Agent 边和版本，传入失效资源

**预期：** 拒绝无效及跨租户关联，已有执行引用保持可追踪

### AGENT-07 并发注册与删除

**优先级 / 状态：** P1 / DESIGNED

**前置：** 使用隔离测试数据；建立租户 A/B、授权用户和无权限用户，业务资源归属于明确租户。

**步骤：** 并发重复注册、注销同一实例并清理缓存

**预期：** 无幽灵实例、重复主记录或错误租户缓存

## A2A A2A 消息、会话与调用图谱

平台入口：`A2AController`, `A2AGraphController`。

### A2A-01 请求响应关联

**优先级 / 状态：** P1 / PARTIAL

**前置：** 使用隔离测试数据；建立租户 A/B、授权用户和无权限用户，业务资源归属于明确租户。

**步骤：** 发送同步和异步消息，使用合法 correlationId 返回响应

**预期：** 响应只完成对应请求，payload 与调用记录一致

**证据入口：** [A2ASessionKeyTenantIsolationTest.java](../backend/src/test/java/com/aipal/service/A2ASessionKeyTenantIsolationTest.java), [AgentGraphIntegrationTest.java](../backend/src/test/java/com/aipal/integration/AgentGraphIntegrationTest.java)。具体执行状态以测试报告为准。

### A2A-02 会话跨租户隔离

**优先级 / 状态：** P0 / PARTIAL

**前置：** 使用隔离测试数据；建立租户 A/B、授权用户和无权限用户，业务资源归属于明确租户。

**步骤：** A/B 重用 sessionId、messageId 和 correlationId

**预期：** 流、待响应表、回调及查询互不串用

**证据入口：** [A2ASessionKeyTenantIsolationTest.java](../backend/src/test/java/com/aipal/service/A2ASessionKeyTenantIsolationTest.java), [AgentGraphIntegrationTest.java](../backend/src/test/java/com/aipal/integration/AgentGraphIntegrationTest.java)。具体执行状态以测试报告为准。

### A2A-03 重复与乱序消息

**优先级 / 状态：** P1 / DESIGNED

**前置：** 使用隔离测试数据；建立租户 A/B、授权用户和无权限用户，业务资源归属于明确租户。

**步骤：** 重放同一消息，先发送重复响应再发送合法响应

**预期：** 业务副作用最多一次，未知响应不会完成其他请求

### A2A-04 目标下线与超时

**优先级 / 状态：** P1 / DESIGNED

**前置：** 使用隔离测试数据；建立租户 A/B、授权用户和无权限用户，业务资源归属于明确租户。

**步骤：** 调用离线 Agent、无响应 Agent 和处理中断连接

**预期：** 任务及时终止并清理待响应资源，错误可追踪

### A2A-05 图谱与调用链

**优先级 / 状态：** P1 / PARTIAL

**前置：** 使用隔离测试数据；建立租户 A/B、授权用户和无权限用户，业务资源归属于明确租户。

**步骤：** 创建多 Agent、多任务调用并按会话和任务查询

**预期：** 节点边聚合、耗时、过滤和空结果正确

**证据入口：** [A2ASessionKeyTenantIsolationTest.java](../backend/src/test/java/com/aipal/service/A2ASessionKeyTenantIsolationTest.java), [AgentGraphIntegrationTest.java](../backend/src/test/java/com/aipal/integration/AgentGraphIntegrationTest.java)。具体执行状态以测试报告为准。

### A2A-06 流重连与游标

**优先级 / 状态：** P1 / DESIGNED

**前置：** 使用隔离测试数据；建立租户 A/B、授权用户和无权限用户，业务资源归属于明确租户。

**步骤：** 断开订阅后带最后事件游标重新连接

**预期：** 事件不丢失、不跨租户，重复事件可识别

### A2A-07 Redis 故障与恢复

**优先级 / 状态：** P1 / ENVIRONMENT

**前置：** 使用隔离测试数据；建立租户 A/B、授权用户和无权限用户，业务资源归属于明确租户。

**步骤：** 消息发布、消费过程中中断真实 Redis 后恢复

**预期：** 错误显式、无错误成功状态，恢复策略不会重复执行

### A2A-08 大消息与积压

**优先级 / 状态：** P1 / DESIGNED

**前置：** 使用隔离测试数据；建立租户 A/B、授权用户和无权限用户，业务资源归属于明确租户。

**步骤：** 发送边界大小及超限消息，并制造消费者积压

**预期：** 输入受限、队列有界，调用方获得可解释失败

## RUN Agent Run、工具与工作区

平台入口：`AgentRunController`, `AgentToolController`, `WorkspaceController`。

### RUN-01 执行状态闭环

**优先级 / 状态：** P1 / PARTIAL

**前置：** 使用隔离测试数据；建立租户 A/B、授权用户和无权限用户，业务资源归属于明确租户。

**步骤：** 创建任务并经历 QUEUED、RUNNING、成功或失败

**预期：** 状态、产物、Trace、事件一致，终态不可复活

**证据入口：** [AgentRunApprovalWaitingPathTest.java](../backend/src/test/java/com/aipal/service/AgentRunApprovalWaitingPathTest.java), [AgentRunTerminalReclaimTest.java](../backend/src/test/java/com/aipal/service/AgentRunTerminalReclaimTest.java), [PosixWorkspaceFilesTest.java](../backend/src/test/java/com/aipal/agent/runtime/workspace/PosixWorkspaceFilesTest.java)。具体执行状态以测试报告为准。

### RUN-02 预算与队列上限

**优先级 / 状态：** P1 / PARTIAL

**前置：** 使用隔离测试数据；建立租户 A/B、授权用户和无权限用户，业务资源归属于明确租户。

**步骤：** 耗尽步数、Token、子任务数和租户并发限额

**预期：** 超限拒绝或终止，不超发任务；资源最终释放

**证据入口：** [AgentRunApprovalWaitingPathTest.java](../backend/src/test/java/com/aipal/service/AgentRunApprovalWaitingPathTest.java), [AgentRunTerminalReclaimTest.java](../backend/src/test/java/com/aipal/service/AgentRunTerminalReclaimTest.java), [PosixWorkspaceFilesTest.java](../backend/src/test/java/com/aipal/agent/runtime/workspace/PosixWorkspaceFilesTest.java)。具体执行状态以测试报告为准。

### RUN-03 工具审批

**优先级 / 状态：** P1 / PARTIAL

**前置：** 使用隔离测试数据；建立租户 A/B、授权用户和无权限用户，业务资源归属于明确租户。

**步骤：** 分别批准、拒绝、超时一个需审批工具

**预期：** 批准仅执行一次；拒绝和超时无工具副作用

**证据入口：** [AgentRunApprovalWaitingPathTest.java](../backend/src/test/java/com/aipal/service/AgentRunApprovalWaitingPathTest.java), [AgentRunTerminalReclaimTest.java](../backend/src/test/java/com/aipal/service/AgentRunTerminalReclaimTest.java), [PosixWorkspaceFilesTest.java](../backend/src/test/java/com/aipal/agent/runtime/workspace/PosixWorkspaceFilesTest.java)。具体执行状态以测试报告为准。

### RUN-04 审批与取消竞争

**优先级 / 状态：** P1 / DESIGNED

**前置：** 使用隔离测试数据；建立租户 A/B、授权用户和无权限用户，业务资源归属于明确租户。

**步骤：** 批准、拒绝、取消、超时同时竞争同一工具调用

**预期：** 一个合法终态和一次副作用；审批失败不继续执行

### RUN-05 快照与密钥边界

**优先级 / 状态：** P0 / PARTIAL

**前置：** 使用隔离测试数据；建立租户 A/B、授权用户和无权限用户，业务资源归属于明确租户。

**步骤：** 运行后更换模型密钥、版本，读取用户可见 Trace

**预期：** 旧执行快照一致，响应与日志不泄漏秘密

**证据入口：** [AgentRunApprovalWaitingPathTest.java](../backend/src/test/java/com/aipal/service/AgentRunApprovalWaitingPathTest.java), [AgentRunTerminalReclaimTest.java](../backend/src/test/java/com/aipal/service/AgentRunTerminalReclaimTest.java), [PosixWorkspaceFilesTest.java](../backend/src/test/java/com/aipal/agent/runtime/workspace/PosixWorkspaceFilesTest.java)。具体执行状态以测试报告为准。

### RUN-06 文件路径逃逸

**优先级 / 状态：** P0 / PARTIAL

**前置：** 使用隔离测试数据；建立租户 A/B、授权用户和无权限用户，业务资源归属于明确租户。

**步骤：** 首次写入、中文大文件、软链接替换、FIFO、越界路径

**预期：** 正常文件完整写入，逃逸失败关闭，外部哨兵不改变

**证据入口：** [AgentRunApprovalWaitingPathTest.java](../backend/src/test/java/com/aipal/service/AgentRunApprovalWaitingPathTest.java), [AgentRunTerminalReclaimTest.java](../backend/src/test/java/com/aipal/service/AgentRunTerminalReclaimTest.java), [PosixWorkspaceFilesTest.java](../backend/src/test/java/com/aipal/agent/runtime/workspace/PosixWorkspaceFilesTest.java)。具体执行状态以测试报告为准。

### RUN-07 容器崩溃与回收

**优先级 / 状态：** P0 / ENVIRONMENT

**前置：** 使用隔离测试数据；建立租户 A/B、授权用户和无权限用户，业务资源归属于明确租户。

**步骤：** 运行中杀容器、杀 backend、打满内存与 PID

**预期：** 任务失败可见，容器与卷无孤儿，重试不重复副作用

### RUN-08 事件分页与流重连

**优先级 / 状态：** P1 / DESIGNED

**前置：** 使用隔离测试数据；建立租户 A/B、授权用户和无权限用户，业务资源归属于明确租户。

**步骤：** 在执行中分页拉取工具调用、Trace 和事件并重连

**预期：** 游标稳定、无跨租户，字段与前端契约一致

### RUN-09 取消权限隔离

**优先级 / 状态：** P0 / PARTIAL

**前置：** 使用隔离测试数据；建立租户 A/B、授权用户和无权限用户，业务资源归属于明确租户。

**步骤：** 租户 B 和无权用户取消 A 的 Run

**预期：** 访问被拒绝，A 的状态和工作区不变化

**证据入口：** [AgentRunApprovalWaitingPathTest.java](../backend/src/test/java/com/aipal/service/AgentRunApprovalWaitingPathTest.java), [AgentRunTerminalReclaimTest.java](../backend/src/test/java/com/aipal/service/AgentRunTerminalReclaimTest.java), [PosixWorkspaceFilesTest.java](../backend/src/test/java/com/aipal/agent/runtime/workspace/PosixWorkspaceFilesTest.java)。具体执行状态以测试报告为准。

## WF 工作流编排、版本、执行和治理

平台入口：`WorkflowController`。

### WF-01 四节点业务链

**优先级 / 状态：** P1 / PARTIAL

**前置：** 使用隔离测试数据；建立租户 A/B、授权用户和无权限用户，业务资源归属于明确租户。

**步骤：** 保存 START、AGENT、CONDITION、END 并分别走真和假分支

**预期：** 只执行命中分支，节点输入输出和最终结果正确

**证据入口：** [WorkflowDatabaseScenariosTest.java](../backend/src/test/java/com/aipal/service/WorkflowDatabaseScenariosTest.java), [WorkflowTryRunAndNodeTraceTest.java](../backend/src/test/java/com/aipal/service/WorkflowTryRunAndNodeTraceTest.java), [WorkflowCanvas.test.js](../front/src/__tests__/WorkflowCanvas.test.js)。具体执行状态以测试报告为准。

### WF-02 图协议与变量边界

**优先级 / 状态：** P1 / PARTIAL

**前置：** 使用隔离测试数据；建立租户 A/B、授权用户和无权限用户，业务资源归属于明确租户。

**步骤：** 输入重复节点、断边、环、未知引用、缺失变量和非法类型

**预期：** 保存、发布、触发入口一致拒绝，不创建可执行脏图

**证据入口：** [WorkflowDatabaseScenariosTest.java](../backend/src/test/java/com/aipal/service/WorkflowDatabaseScenariosTest.java), [WorkflowTryRunAndNodeTraceTest.java](../backend/src/test/java/com/aipal/service/WorkflowTryRunAndNodeTraceTest.java), [WorkflowCanvas.test.js](../front/src/__tests__/WorkflowCanvas.test.js)。具体执行状态以测试报告为准。

### WF-03 版本冻结与引用

**优先级 / 状态：** P1 / PARTIAL

**前置：** 使用隔离测试数据；建立租户 A/B、授权用户和无权限用户，业务资源归属于明确租户。

**步骤：** 发布 v1、创建待执行任务、编辑草稿或切换版本

**预期：** 已绑定执行定义及哈希不被后续编辑悄悄改变

**证据入口：** [WorkflowDatabaseScenariosTest.java](../backend/src/test/java/com/aipal/service/WorkflowDatabaseScenariosTest.java), [WorkflowTryRunAndNodeTraceTest.java](../backend/src/test/java/com/aipal/service/WorkflowTryRunAndNodeTraceTest.java), [WorkflowCanvas.test.js](../front/src/__tests__/WorkflowCanvas.test.js)。具体执行状态以测试报告为准。

### WF-04 试运行与 Trace

**优先级 / 状态：** P1 / PARTIAL

**前置：** 使用隔离测试数据；建立租户 A/B、授权用户和无权限用户，业务资源归属于明确租户。

**步骤：** 草稿和发布版本各试跑，查询节点记录与失败节点

**预期：** DRY 状态明确，节点耗时和错误可查，Trace 不存明文秘密

**证据入口：** [WorkflowDatabaseScenariosTest.java](../backend/src/test/java/com/aipal/service/WorkflowDatabaseScenariosTest.java), [WorkflowTryRunAndNodeTraceTest.java](../backend/src/test/java/com/aipal/service/WorkflowTryRunAndNodeTraceTest.java), [WorkflowCanvas.test.js](../front/src/__tests__/WorkflowCanvas.test.js)。具体执行状态以测试报告为准。

### WF-05 真实 SQL 终态竞争

**优先级 / 状态：** P1 / AUTOMATED

**前置：** 使用隔离测试数据；建立租户 A/B、授权用户和无权限用户，业务资源归属于明确租户。

**步骤：** 两个工作线程同时完成或失败同一执行

**预期：** 只有一个更新成功，只有一条 FINISHED 和一次清理

**证据入口：** [WorkflowDatabaseScenariosTest.java](../backend/src/test/java/com/aipal/service/WorkflowDatabaseScenariosTest.java), [WorkflowTryRunAndNodeTraceTest.java](../backend/src/test/java/com/aipal/service/WorkflowTryRunAndNodeTraceTest.java), [WorkflowCanvas.test.js](../front/src/__tests__/WorkflowCanvas.test.js)。具体执行状态以测试报告为准。

### WF-06 取消与终态幂等

**优先级 / 状态：** P1 / AUTOMATED

**前置：** 使用隔离测试数据；建立租户 A/B、授权用户和无权限用户，业务资源归属于明确租户。

**步骤：** 对运行中执行连续取消，再到达迟来的完成回调

**预期：** 不复活、不重复清理、不改已成立的终态

**证据入口：** [WorkflowDatabaseScenariosTest.java](../backend/src/test/java/com/aipal/service/WorkflowDatabaseScenariosTest.java), [WorkflowTryRunAndNodeTraceTest.java](../backend/src/test/java/com/aipal/service/WorkflowTryRunAndNodeTraceTest.java), [WorkflowCanvas.test.js](../front/src/__tests__/WorkflowCanvas.test.js)。具体执行状态以测试报告为准。

### WF-07 有效租约不能被抢占

**优先级 / 状态：** P1 / AUTOMATED

**前置：** 使用隔离测试数据；建立租户 A/B、授权用户和无权限用户，业务资源归属于明确租户。

**步骤：** worker-a 持有有效租约时 worker-b 尝试领取

**预期：** 租约仍属于 worker-a，抢占失败明确

**证据入口：** [WorkflowDatabaseScenariosTest.java](../backend/src/test/java/com/aipal/service/WorkflowDatabaseScenariosTest.java), [WorkflowTryRunAndNodeTraceTest.java](../backend/src/test/java/com/aipal/service/WorkflowTryRunAndNodeTraceTest.java), [WorkflowCanvas.test.js](../front/src/__tests__/WorkflowCanvas.test.js)。具体执行状态以测试报告为准。

### WF-08 审批期间续租

**优先级 / 状态：** P1 / AUTOMATED

**前置：** 使用隔离测试数据；建立租户 A/B、授权用户和无权限用户，业务资源归属于明确租户。

**步骤：** 进入 WAITING_APPROVAL 后心跳续租再扫描过期

**预期：** 活跃等待不被错误回收

**证据入口：** [WorkflowDatabaseScenariosTest.java](../backend/src/test/java/com/aipal/service/WorkflowDatabaseScenariosTest.java), [WorkflowTryRunAndNodeTraceTest.java](../backend/src/test/java/com/aipal/service/WorkflowTryRunAndNodeTraceTest.java), [WorkflowCanvas.test.js](../front/src/__tests__/WorkflowCanvas.test.js)。具体执行状态以测试报告为准。

### WF-09 崩溃恢复完整接线

**优先级 / 状态：** P0 / PARTIAL

**前置：** 使用隔离测试数据；建立租户 A/B、授权用户和无权限用户，业务资源归属于明确租户。

**步骤：** 从真实入口启动执行，杀 worker，重启后等待恢复扫描

**预期：** 实际入口领取和续租，恢复调度会执行，不仅存在方法

**证据入口：** [WorkflowDatabaseScenariosTest.java](../backend/src/test/java/com/aipal/service/WorkflowDatabaseScenariosTest.java), [WorkflowTryRunAndNodeTraceTest.java](../backend/src/test/java/com/aipal/service/WorkflowTryRunAndNodeTraceTest.java), [WorkflowCanvas.test.js](../front/src/__tests__/WorkflowCanvas.test.js)。具体执行状态以测试报告为准。

### WF-10 双实例启动去重

**优先级 / 状态：** P1 / DESIGNED

**前置：** 使用隔离测试数据；建立租户 A/B、授权用户和无权限用户，业务资源归属于明确租户。

**步骤：** 两个 backend 同时启动同一 PENDING 执行

**预期：** 数据库级领取唯一，不能重复调用 Agent 或工具

### WF-11 禁用节点门禁

**优先级 / 状态：** P1 / PARTIAL

**前置：** 使用隔离测试数据；建立租户 A/B、授权用户和无权限用户，业务资源归属于明确租户。

**步骤：** 读取历史 PARALLEL/JOIN 后尝试保存、发布、直接执行

**预期：** 保留历史可读，所有执行入口拒绝未开放类型

**证据入口：** [WorkflowDatabaseScenariosTest.java](../backend/src/test/java/com/aipal/service/WorkflowDatabaseScenariosTest.java), [WorkflowTryRunAndNodeTraceTest.java](../backend/src/test/java/com/aipal/service/WorkflowTryRunAndNodeTraceTest.java), [WorkflowCanvas.test.js](../front/src/__tests__/WorkflowCanvas.test.js)。具体执行状态以测试报告为准。

### WF-12 事件触发独立失败

**优先级 / 状态：** P1 / DESIGNED

**前置：** 使用隔离测试数据；建立租户 A/B、授权用户和无权限用户，业务资源归属于明确租户。

**步骤：** 同一事件匹配多个工作流，其中一个配置损坏

**预期：** 按约定隔离失败，其他合法工作流仍可触发且错误有记录

### WF-13 浏览器工作流闭环

**优先级 / 状态：** P1 / ENVIRONMENT

**前置：** 使用隔离测试数据；建立租户 A/B、授权用户和无权限用户，业务资源归属于明确租户。

**步骤：** 浏览器拖拽、缩放、变量、保存重开、发布、试跑、取消

**预期：** 布局及方向正确，未保存保护、权限和执行反馈完整

## COL 项目协作与作战室

平台入口：`ProjectCollaborationController`, `ProjectDiscussionController`, `ProjectPrivateAskController`, `ProjectTaskDraftController`, `ProjectWarRoomController`。

### COL-01 讨论加载契约

**优先级 / 状态：** P1 / AUTOMATED

**前置：** 使用隔离测试数据；建立租户 A/B、授权用户和无权限用户，业务资源归属于明确租户。

**步骤：** 打开项目讨论区并使用页面默认参数请求后端

**预期：** 请求不超过后端分页上限，消息真实显示而非空成功

**证据入口：** [ProjectDraftTransactionScenariosTest.java](../backend/src/test/java/com/aipal/service/ProjectDraftTransactionScenariosTest.java), [ProjectCollaborationScenarios.test.js](../front/src/__tests__/ProjectCollaborationScenarios.test.js)。具体执行状态以测试报告为准。

### COL-02 讨论幂等与应答丢失

**优先级 / 状态：** P1 / PARTIAL

**前置：** 使用隔离测试数据；建立租户 A/B、授权用户和无权限用户，业务资源归属于明确租户。

**步骤：** 消息已落库但响应丢失，再次点击发送

**预期：** 同一重试身份不变，消息只落一条

**证据入口：** [ProjectDraftTransactionScenariosTest.java](../backend/src/test/java/com/aipal/service/ProjectDraftTransactionScenariosTest.java), [ProjectCollaborationScenarios.test.js](../front/src/__tests__/ProjectCollaborationScenarios.test.js)。具体执行状态以测试报告为准。

### COL-03 Coordinator 只读建议

**优先级 / 状态：** P1 / PARTIAL

**前置：** 使用隔离测试数据；建立租户 A/B、授权用户和无权限用户，业务资源归属于明确租户。

**步骤：** 请求协调摘要，返回合法及非法模型 JSON

**预期：** 合法建议可见；非法结构无部分落库；建议不自动创建 Run

**证据入口：** [ProjectDraftTransactionScenariosTest.java](../backend/src/test/java/com/aipal/service/ProjectDraftTransactionScenariosTest.java), [ProjectCollaborationScenarios.test.js](../front/src/__tests__/ProjectCollaborationScenarios.test.js)。具体执行状态以测试报告为准。

### COL-04 私密问答零持久化

**优先级 / 状态：** P1 / PARTIAL

**前置：** 使用隔离测试数据；建立租户 A/B、授权用户和无权限用户，业务资源归属于明确租户。

**步骤：** 带历史提问，模型成功和失败后检查讨论、草稿、记忆、审计

**预期：** 显式转草稿前无私聊正文落库

**证据入口：** [ProjectDraftTransactionScenariosTest.java](../backend/src/test/java/com/aipal/service/ProjectDraftTransactionScenariosTest.java), [ProjectCollaborationScenarios.test.js](../front/src/__tests__/ProjectCollaborationScenarios.test.js)。具体执行状态以测试报告为准。

### COL-05 草稿确认参数完整

**优先级 / 状态：** P1 / AUTOMATED

**前置：** 使用隔离测试数据；建立租户 A/B、授权用户和无权限用户，业务资源归属于明确租户。

**步骤：** 从界面选择 Agent 和可选处理人后确认草稿

**预期：** 传入 agentId、版本和幂等身份，Run 可创建

**证据入口：** [ProjectDraftTransactionScenariosTest.java](../backend/src/test/java/com/aipal/service/ProjectDraftTransactionScenariosTest.java), [ProjectCollaborationScenarios.test.js](../front/src/__tests__/ProjectCollaborationScenarios.test.js)。具体执行状态以测试报告为准。

### COL-06 确认事务回滚

**优先级 / 状态：** P0 / AUTOMATED

**前置：** 使用隔离测试数据；建立租户 A/B、授权用户和无权限用户，业务资源归属于明确租户。

**步骤：** 分别在第二指派、事件、审计和草稿 CAS 注入失败

**预期：** Run、草稿、两条指派、事件和审计一起回滚

**证据入口：** [ProjectDraftTransactionScenariosTest.java](../backend/src/test/java/com/aipal/service/ProjectDraftTransactionScenariosTest.java), [ProjectCollaborationScenarios.test.js](../front/src/__tests__/ProjectCollaborationScenarios.test.js)。具体执行状态以测试报告为准。

### COL-07 确认重试不重复执行

**优先级 / 状态：** P0 / AUTOMATED

**前置：** 使用隔离测试数据；建立租户 A/B、授权用户和无权限用户，业务资源归属于明确租户。

**步骤：** 确认成功后丢弃响应，再次提交相同草稿

**预期：** 返回同一个 Run，指派和审计数量不增长

**证据入口：** [ProjectDraftTransactionScenariosTest.java](../backend/src/test/java/com/aipal/service/ProjectDraftTransactionScenariosTest.java), [ProjectCollaborationScenarios.test.js](../front/src/__tests__/ProjectCollaborationScenarios.test.js)。具体执行状态以测试报告为准。

### COL-08 项目切换与隐私隔离

**优先级 / 状态：** P0 / AUTOMATED

**前置：** 使用隔离测试数据；建立租户 A/B、授权用户和无权限用户，业务资源归属于明确租户。

**步骤：** 私聊、讨论或草稿加载未完成时切换 A→B→A

**预期：** 清理旧内容和未发送输入，旧响应不得更新新项目

**证据入口：** [ProjectDraftTransactionScenariosTest.java](../backend/src/test/java/com/aipal/service/ProjectDraftTransactionScenariosTest.java), [ProjectCollaborationScenarios.test.js](../front/src/__tests__/ProjectCollaborationScenarios.test.js)。具体执行状态以测试报告为准。

### COL-09 组件卸载与清理

**优先级 / 状态：** P1 / AUTOMATED

**前置：** 使用隔离测试数据；建立租户 A/B、授权用户和无权限用户，业务资源归属于明确租户。

**步骤：** 提问后离开页面，再完成模型响应

**预期：** 卸载后不写页面状态或发布私密回答

**证据入口：** [ProjectDraftTransactionScenariosTest.java](../backend/src/test/java/com/aipal/service/ProjectDraftTransactionScenariosTest.java), [ProjectCollaborationScenarios.test.js](../front/src/__tests__/ProjectCollaborationScenarios.test.js)。具体执行状态以测试报告为准。

### COL-10 成员撤权与并发改派

**优先级 / 状态：** P0 / PARTIAL

**前置：** 使用隔离测试数据；建立租户 A/B、授权用户和无权限用户，业务资源归属于明确租户。

**步骤：** 移除成员、并发改派和接受旧版本

**预期：** 撤权失败关闭；版本冲突可解释且不静默改派

**证据入口：** [ProjectDraftTransactionScenariosTest.java](../backend/src/test/java/com/aipal/service/ProjectDraftTransactionScenariosTest.java), [ProjectCollaborationScenarios.test.js](../front/src/__tests__/ProjectCollaborationScenarios.test.js)。具体执行状态以测试报告为准。

### COL-11 错误响应显示

**优先级 / 状态：** P1 / AUTOMATED

**前置：** 使用隔离测试数据；建立租户 A/B、授权用户和无权限用户，业务资源归属于明确租户。

**步骤：** 返回网络错误、403、409 和 HTTP200 业务错误信封

**预期：** 显示真实错误，不用空数组或无回答伪装成功

**证据入口：** [ProjectDraftTransactionScenariosTest.java](../backend/src/test/java/com/aipal/service/ProjectDraftTransactionScenariosTest.java), [ProjectCollaborationScenarios.test.js](../front/src/__tests__/ProjectCollaborationScenarios.test.js)。具体执行状态以测试报告为准。

### COL-12 完整用户验收链

**优先级 / 状态：** P1 / DESIGNED

**前置：** 使用隔离测试数据；建立租户 A/B、授权用户和无权限用户，业务资源归属于明确租户。

**步骤：** 项目概览→讨论→协调建议→草稿→Run→指派→个人待办

**预期：** 每一步状态一致、可回链，失败和刷新可恢复

## MEM 统一记忆、项目成员和策略

平台入口：`MemoryController`, `MemoryPolicyController`, `MemoryProjectController`, `UserMemoryController`。

### MEM-01 记忆访问隔离

**优先级 / 状态：** P0 / PARTIAL

**前置：** 使用隔离测试数据；建立租户 A/B、授权用户和无权限用户，业务资源归属于明确租户。

**步骤：** 用户、项目成员、租户管理员读取自己和其他范围记忆

**预期：** 按 USER、PROJECT、TENANT 的可信授权投影，撤权立即生效

**证据入口：** [MemoryPolicyBusinessScenariosTest.java](../backend/src/test/java/com/aipal/service/memory/MemoryPolicyBusinessScenariosTest.java), [MemoryBudgetAndTraceScenariosTest.java](../backend/src/test/java/com/aipal/service/memory/MemoryBudgetAndTraceScenariosTest.java), [MemoryWorkspaceAuthorizationDatabaseTest.java](../backend/src/test/java/com/aipal/service/MemoryWorkspaceAuthorizationDatabaseTest.java)。具体执行状态以测试报告为准。

### MEM-02 策略回退与默认

**优先级 / 状态：** P1 / AUTOMATED

**前置：** 使用隔离测试数据；建立租户 A/B、授权用户和无权限用户，业务资源归属于明确租户。

**步骤：** 项目无有效策略、租户无策略、项目策略禁用分别召回

**预期：** 正确回退到租户或保守默认，不采信请求伪造项目

**证据入口：** [MemoryPolicyBusinessScenariosTest.java](../backend/src/test/java/com/aipal/service/memory/MemoryPolicyBusinessScenariosTest.java), [MemoryBudgetAndTraceScenariosTest.java](../backend/src/test/java/com/aipal/service/memory/MemoryBudgetAndTraceScenariosTest.java), [MemoryWorkspaceAuthorizationDatabaseTest.java](../backend/src/test/java/com/aipal/service/MemoryWorkspaceAuthorizationDatabaseTest.java)。具体执行状态以测试报告为准。

### MEM-03 策略输入合法性

**优先级 / 状态：** P1 / AUTOMATED

**前置：** 使用隔离测试数据；建立租户 A/B、授权用户和无权限用户，业务资源归属于明确租户。

**步骤：** 提交未知 scopeType、recallMode 及边界预算

**预期：** 非法枚举拒绝，合法零预算保留，负数按约定处理

**证据入口：** [MemoryPolicyBusinessScenariosTest.java](../backend/src/test/java/com/aipal/service/memory/MemoryPolicyBusinessScenariosTest.java), [MemoryBudgetAndTraceScenariosTest.java](../backend/src/test/java/com/aipal/service/memory/MemoryBudgetAndTraceScenariosTest.java), [MemoryWorkspaceAuthorizationDatabaseTest.java](../backend/src/test/java/com/aipal/service/MemoryWorkspaceAuthorizationDatabaseTest.java)。具体执行状态以测试报告为准。

### MEM-04 Token 预算

**优先级 / 状态：** P1 / AUTOMATED

**前置：** 使用隔离测试数据；建立租户 A/B、授权用户和无权限用户，业务资源归属于明确租户。

**步骤：** 不同大小候选按排名分配零、正、负预算

**预期：** 不超预算、不出现负 Token 账目，拒绝原因可见

**证据入口：** [MemoryPolicyBusinessScenariosTest.java](../backend/src/test/java/com/aipal/service/memory/MemoryPolicyBusinessScenariosTest.java), [MemoryBudgetAndTraceScenariosTest.java](../backend/src/test/java/com/aipal/service/memory/MemoryBudgetAndTraceScenariosTest.java), [MemoryWorkspaceAuthorizationDatabaseTest.java](../backend/src/test/java/com/aipal/service/MemoryWorkspaceAuthorizationDatabaseTest.java)。具体执行状态以测试报告为准。

### MEM-05 Trace 隐私投影

**优先级 / 状态：** P1 / AUTOMATED

**前置：** 使用隔离测试数据；建立租户 A/B、授权用户和无权限用户，业务资源归属于明确租户。

**步骤：** 召回含私密正文的记忆并读取 Trace

**预期：** 只存引用、评分、选择原因，不复制记忆正文

**证据入口：** [MemoryPolicyBusinessScenariosTest.java](../backend/src/test/java/com/aipal/service/memory/MemoryPolicyBusinessScenariosTest.java), [MemoryBudgetAndTraceScenariosTest.java](../backend/src/test/java/com/aipal/service/memory/MemoryBudgetAndTraceScenariosTest.java), [MemoryWorkspaceAuthorizationDatabaseTest.java](../backend/src/test/java/com/aipal/service/MemoryWorkspaceAuthorizationDatabaseTest.java)。具体执行状态以测试报告为准。

### MEM-06 编辑版本冲突

**优先级 / 状态：** P1 / DESIGNED

**前置：** 使用隔离测试数据；建立租户 A/B、授权用户和无权限用户，业务资源归属于明确租户。

**步骤：** 两人同时编辑同一记忆的 expectedVersion

**预期：** 仅一个版本成功，另一个冲突且保留用户输入

### MEM-07 遗忘与向量删除

**优先级 / 状态：** P1 / DESIGNED

**前置：** 使用隔离测试数据；建立租户 A/B、授权用户和无权限用户，业务资源归属于明确租户。

**步骤：** 遗忘已投影记忆，向量服务失败后重试召回

**预期：** 事务授权库阻止已遗忘内容注入，投影最终清理

### MEM-08 短期记忆与压缩

**优先级 / 状态：** P1 / ENVIRONMENT

**前置：** 使用隔离测试数据；建立租户 A/B、授权用户和无权限用户，业务资源归属于明确租户。

**步骤：** 真实 Redis 写入、裁剪、过期，重复压缩同一事件

**预期：** 租户键隔离，抽取幂等；失败后不会永久丢失待抽取事件

### MEM-09 项目成员维护

**优先级 / 状态：** P1 / DESIGNED

**前置：** 使用隔离测试数据；建立租户 A/B、授权用户和无权限用户，业务资源归属于明确租户。

**步骤：** 邀请、接受、移除、改角色、归档项目并重复操作

**预期：** 权限、唯一性、历史引用正确，不能恢复已撤销访问

## RAG 知识库导入、Embedding 与向量检索

平台入口：`RagController`。

### RAG-01 导入参数边界

**优先级 / 状态：** P1 / AUTOMATED

**前置：** 使用隔离测试数据；建立租户 A/B、授权用户和无权限用户，业务资源归属于明确租户。

**步骤：** 测试非法集合、空正文、超长正文、切片大小和 overlap

**预期：** 写入前拒绝，不能创建成功的空导入

**证据入口：** [RagBusinessScenariosTest.java](../backend/src/test/java/com/aipal/service/RagBusinessScenariosTest.java), [RagHybridChunkerTest.java](../backend/src/test/java/com/aipal/service/RagHybridChunkerTest.java)。具体执行状态以测试报告为准。

### RAG-02 正常协议闭环

**优先级 / 状态：** P1 / AUTOMATED

**前置：** 使用隔离测试数据；建立租户 A/B、授权用户和无权限用户，业务资源归属于明确租户。

**步骤：** 本地 HTTP 替身返回 Embedding 和 Chroma v2 协议

**预期：** 向量、正文、ID、元数据数量一致，记录为 SUCCESS

**证据入口：** [RagBusinessScenariosTest.java](../backend/src/test/java/com/aipal/service/RagBusinessScenariosTest.java), [RagHybridChunkerTest.java](../backend/src/test/java/com/aipal/service/RagHybridChunkerTest.java)。具体执行状态以测试报告为准。

### RAG-03 Embedding 非法响应

**优先级 / 状态：** P1 / AUTOMATED

**前置：** 使用隔离测试数据；建立租户 A/B、授权用户和无权限用户，业务资源归属于明确租户。

**步骤：** 返回空 data、数量不匹配、空向量、非数值向量和坏 JSON

**预期：** 导入 FAILED，非法向量不能进入向量库

**证据入口：** [RagBusinessScenariosTest.java](../backend/src/test/java/com/aipal/service/RagBusinessScenariosTest.java), [RagHybridChunkerTest.java](../backend/src/test/java/com/aipal/service/RagHybridChunkerTest.java)。具体执行状态以测试报告为准。

### RAG-04 向量写入失败

**优先级 / 状态：** P1 / AUTOMATED

**前置：** 使用隔离测试数据；建立租户 A/B、授权用户和无权限用户，业务资源归属于明确租户。

**步骤：** Embedding 成功但 Chroma 写入返回503

**预期：** 导入记录 FAILED，保留可解释错误，不伪装成功

**证据入口：** [RagBusinessScenariosTest.java](../backend/src/test/java/com/aipal/service/RagBusinessScenariosTest.java), [RagHybridChunkerTest.java](../backend/src/test/java/com/aipal/service/RagHybridChunkerTest.java)。具体执行状态以测试报告为准。

### RAG-05 混合切片完整性

**优先级 / 状态：** P1 / PARTIAL

**前置：** 使用隔离测试数据；建立租户 A/B、授权用户和无权限用户，业务资源归属于明确租户。

**步骤：** 中文、表格、跨块表头、标题、代码和超长段落混合导入

**预期：** 正文不丢行，不把标题重复变成正文块

**证据入口：** [RagBusinessScenariosTest.java](../backend/src/test/java/com/aipal/service/RagBusinessScenariosTest.java), [RagHybridChunkerTest.java](../backend/src/test/java/com/aipal/service/RagHybridChunkerTest.java)。具体执行状态以测试报告为准。

### RAG-06 向量租户隔离

**优先级 / 状态：** P0 / DESIGNED

**前置：** 使用隔离测试数据；建立租户 A/B、授权用户和无权限用户，业务资源归属于明确租户。

**步骤：** A/B 使用相同集合名及伪造 collectionId 进行读写

**预期：** 集合或 metadata 作用域隔离，B 不能浏览 A 内容

### RAG-07 部分写入与重试

**优先级 / 状态：** P1 / DESIGNED

**前置：** 使用隔离测试数据；建立租户 A/B、授权用户和无权限用户，业务资源归属于明确租户。

**步骤：** 批次中途失败后重试相同文档

**预期：** 无重复块；已写向量的补偿或幂等语义可验证

### RAG-08 真实模型与 Chroma

**优先级 / 状态：** P1 / ENVIRONMENT

**前置：** 使用隔离测试数据；建立租户 A/B、授权用户和无权限用户，业务资源归属于明确租户。

**步骤：** 真实 Embedding、Chroma 启停与断连，跨租户检索

**预期：** 维度、鉴权和网络超时正确，检索只返回授权内容

## PROMPT Prompt 版本、评测、优化和发布

平台入口：`PromptEngineeringController`。

### PROMPT-01 Prompt Agent 绑定

**优先级 / 状态：** P1 / AUTOMATED

**前置：** 使用隔离测试数据；建立租户 A/B、授权用户和无权限用户，业务资源归属于明确租户。

**步骤：** 创建无 Agent、失效 Agent 及合法 Agent 的 Prompt

**预期：** 无效资源拒绝，合法 Prompt 正确关联 Agent

**证据入口：** [PromptBusinessScenariosTest.java](../backend/src/test/java/com/aipal/service/PromptBusinessScenariosTest.java)。具体执行状态以测试报告为准。

### PROMPT-02 草稿与发布生命周期

**优先级 / 状态：** P1 / AUTOMATED

**前置：** 使用隔离测试数据；建立租户 A/B、授权用户和无权限用户，业务资源归属于明确租户。

**步骤：** 创建新版本、发布并替换旧发布版本、删除启用 Prompt

**预期：** 新版本默认草稿，旧版归档，启用发布版本不可直接删除

**证据入口：** [PromptBusinessScenariosTest.java](../backend/src/test/java/com/aipal/service/PromptBusinessScenariosTest.java)。具体执行状态以测试报告为准。

### PROMPT-03 测试样例输入

**优先级 / 状态：** P1 / AUTOMATED

**前置：** 使用隔离测试数据；建立租户 A/B、授权用户和无权限用户，业务资源归属于明确租户。

**步骤：** 提交合法和非法 JSON、空名称及启停样例

**预期：** 非法内容无写入，评测只读取启用样例

**证据入口：** [PromptBusinessScenariosTest.java](../backend/src/test/java/com/aipal/service/PromptBusinessScenariosTest.java)。具体执行状态以测试报告为准。

### PROMPT-04 父子资源归属

**优先级 / 状态：** P1 / AUTOMATED

**前置：** 使用隔离测试数据；建立租户 A/B、授权用户和无权限用户，业务资源归属于明确租户。

**步骤：** 在 Prompt A 的 URL 使用 Prompt B 的 caseId 更新或删除

**预期：** 拒绝不匹配关联，B 的样例不改变

**证据入口：** [PromptBusinessScenariosTest.java](../backend/src/test/java/com/aipal/service/PromptBusinessScenariosTest.java)。具体执行状态以测试报告为准。

### PROMPT-05 空样例评测

**优先级 / 状态：** P1 / AUTOMATED

**前置：** 使用隔离测试数据；建立租户 A/B、授权用户和无权限用户，业务资源归属于明确租户。

**步骤：** 没有启用样例时发起评测

**预期：** 拒绝且不创建空的成功评测 Run

**证据入口：** [PromptBusinessScenariosTest.java](../backend/src/test/java/com/aipal/service/PromptBusinessScenariosTest.java)。具体执行状态以测试报告为准。

### PROMPT-06 模型异常与评分

**优先级 / 状态：** P1 / DESIGNED

**前置：** 使用隔离测试数据；建立租户 A/B、授权用户和无权限用户，业务资源归属于明确租户。

**步骤：** 模型超时、无模型、错误答案、部分样例失败时评测

**预期：** 状态与评分可信，不能用兜底文本伪装模型成功

### PROMPT-07 并发版本发布

**优先级 / 状态：** P1 / DESIGNED

**前置：** 使用隔离测试数据；建立租户 A/B、授权用户和无权限用户，业务资源归属于明确租户。

**步骤：** 同时创建和发布两个版本，运行中更新 Prompt

**预期：** 版本号唯一、发布指针与运行快照一致

### PROMPT-08 真实优化发布闭环

**优先级 / 状态：** P1 / ENVIRONMENT

**前置：** 使用隔离测试数据；建立租户 A/B、授权用户和无权限用户，业务资源归属于明确租户。

**步骤：** 真实模型优化→人工检查→评测→发布→Agent 调用

**预期：** 新 Prompt 实际进入运行快照，旧执行不被追溯修改

## SKILL Skill 管理与运行时注入

平台入口：`SkillController`。

### SKILL-01 Skill 创建校验

**优先级 / 状态：** P1 / PARTIAL

**前置：** 使用隔离测试数据；建立租户 A/B、授权用户和无权限用户，业务资源归属于明确租户。

**步骤：** 创建空名称、重复 code、合法函数及非法定义

**预期：** 有效定义落库，重复和非法结构拒绝

**证据入口：** [SkillServiceTest.java](../backend/src/test/java/com/aipal/service/SkillServiceTest.java)。具体执行状态以测试报告为准。

### SKILL-02 Skill 启停与查询

**优先级 / 状态：** P1 / PARTIAL

**前置：** 使用隔离测试数据；建立租户 A/B、授权用户和无权限用户，业务资源归属于明确租户。

**步骤：** 分页搜索、启用、停用、删除并重读

**预期：** 状态与筛选一致，停用能力不加入新执行

**证据入口：** [SkillServiceTest.java](../backend/src/test/java/com/aipal/service/SkillServiceTest.java)。具体执行状态以测试报告为准。

### SKILL-03 Skill 租户隔离

**优先级 / 状态：** P0 / DESIGNED

**前置：** 使用隔离测试数据；建立租户 A/B、授权用户和无权限用户，业务资源归属于明确租户。

**步骤：** B 使用 A 的 Skill ID 读取、绑定、更新、删除

**预期：** 访问拒绝且 A 数据不变化

### SKILL-04 Agent 绑定与解绑定

**优先级 / 状态：** P1 / DESIGNED

**前置：** 使用隔离测试数据；建立租户 A/B、授权用户和无权限用户，业务资源归属于明确租户。

**步骤：** 给 Agent 绑定 Skill 后创建 Run，再解绑定并创建新 Run

**预期：** 新旧快照各自一致，失效引用可解释

### SKILL-05 Prompt 注入与长度

**优先级 / 状态：** P1 / DESIGNED

**前置：** 使用隔离测试数据；建立租户 A/B、授权用户和无权限用户，业务资源归属于明确租户。

**步骤：** 注入多 Skill、超长内容和包含秘密的参数

**预期：** 预算限制有效，用户 Trace 不泄漏敏感定义

### SKILL-06 工具失败与审计

**优先级 / 状态：** P1 / DESIGNED

**前置：** 使用隔离测试数据；建立租户 A/B、授权用户和无权限用户，业务资源归属于明确租户。

**步骤：** Skill 调用超时或参数校验失败

**预期：** 任务失败原因明确，工具不重复执行且审计一致

### SKILL-07 真实 Skill 业务链

**优先级 / 状态：** P1 / ENVIRONMENT

**前置：** 使用隔离测试数据；建立租户 A/B、授权用户和无权限用户，业务资源归属于明确租户。

**步骤：** 从界面创建 Skill→绑定 Agent→发任务→检查产物

**预期：** 能力实际被使用，前后端状态和错误处理一致

## EVAL 数据集、生成、评测、Benchmark 与 Bad Case

平台入口：`EvaluationController`, `DatasetController`, `DataGeneratorController`, `BenchmarkController`, `BadCaseController`, `AgentQualityController`。

### EVAL-01 数据集导入

**优先级 / 状态：** P1 / PARTIAL

**前置：** 使用隔离测试数据；建立租户 A/B、授权用户和无权限用户，业务资源归属于明确租户。

**步骤：** 导入正确、空、坏格式、重复字段、超大文件及中文数据

**预期：** 合法数据完整，非法行可解释，无半成功误报

**证据入口：** [DatasetServiceTest.java](../backend/src/test/java/com/aipal/service/DatasetServiceTest.java), [EvaluationServiceTest.java](../backend/src/test/java/com/aipal/service/EvaluationServiceTest.java), [AgentQualityMetricCalculatorTest.java](../backend/src/test/java/com/aipal/service/AgentQualityMetricCalculatorTest.java)。具体执行状态以测试报告为准。

### EVAL-02 模拟数据生成

**优先级 / 状态：** P1 / PARTIAL

**前置：** 使用隔离测试数据；建立租户 A/B、授权用户和无权限用户，业务资源归属于明确租户。

**步骤：** 生成指定数量样本，模型返回少量、重复或非法样本

**预期：** 数量和Schema可验证，失败状态真实

**证据入口：** [DatasetServiceTest.java](../backend/src/test/java/com/aipal/service/DatasetServiceTest.java), [EvaluationServiceTest.java](../backend/src/test/java/com/aipal/service/EvaluationServiceTest.java), [AgentQualityMetricCalculatorTest.java](../backend/src/test/java/com/aipal/service/AgentQualityMetricCalculatorTest.java)。具体执行状态以测试报告为准。

### EVAL-03 评测指标计算

**优先级 / 状态：** P1 / PARTIAL

**前置：** 使用隔离测试数据；建立租户 A/B、授权用户和无权限用户，业务资源归属于明确租户。

**步骤：** 全对、全错、空集、类别缺失、零分母和不同权重

**预期：** 指标有限且口径一致，不出现NaN或除零

**证据入口：** [DatasetServiceTest.java](../backend/src/test/java/com/aipal/service/DatasetServiceTest.java), [EvaluationServiceTest.java](../backend/src/test/java/com/aipal/service/EvaluationServiceTest.java), [AgentQualityMetricCalculatorTest.java](../backend/src/test/java/com/aipal/service/AgentQualityMetricCalculatorTest.java)。具体执行状态以测试报告为准。

### EVAL-04 评测生命周期

**优先级 / 状态：** P1 / PARTIAL

**前置：** 使用隔离测试数据；建立租户 A/B、授权用户和无权限用户，业务资源归属于明确租户。

**步骤：** 开始、查询、失败、取消、重复提交同一评测

**预期：** 进度和结果一致，取消后无迟到结果覆盖

**证据入口：** [DatasetServiceTest.java](../backend/src/test/java/com/aipal/service/DatasetServiceTest.java), [EvaluationServiceTest.java](../backend/src/test/java/com/aipal/service/EvaluationServiceTest.java), [AgentQualityMetricCalculatorTest.java](../backend/src/test/java/com/aipal/service/AgentQualityMetricCalculatorTest.java)。具体执行状态以测试报告为准。

### EVAL-05 Benchmark 合同

**优先级 / 状态：** P1 / PARTIAL

**前置：** 使用隔离测试数据；建立租户 A/B、授权用户和无权限用户，业务资源归属于明确租户。

**步骤：** 合法和非法评测请求，过滤与分页查询结果

**预期：** 请求、结果、权限与前端契约匹配

**证据入口：** [DatasetServiceTest.java](../backend/src/test/java/com/aipal/service/DatasetServiceTest.java), [EvaluationServiceTest.java](../backend/src/test/java/com/aipal/service/EvaluationServiceTest.java), [AgentQualityMetricCalculatorTest.java](../backend/src/test/java/com/aipal/service/AgentQualityMetricCalculatorTest.java)。具体执行状态以测试报告为准。

### EVAL-06 评测资源隔离

**优先级 / 状态：** P0 / DESIGNED

**前置：** 使用隔离测试数据；建立租户 A/B、授权用户和无权限用户，业务资源归属于明确租户。

**步骤：** 在 B 指定 A 的数据集、模型、Agent 或 Run ID

**预期：** 拒绝组合，不生成跨租户报告

### EVAL-07 Bad Case 回流

**优先级 / 状态：** P1 / DESIGNED

**前置：** 使用隔离测试数据；建立租户 A/B、授权用户和无权限用户，业务资源归属于明确租户。

**步骤：** 从失败输出创建 Bad Case，再补充数据集并复评

**预期：** 保留来源和版本，可定位是否修复，不重复建档

### EVAL-08 真实模型效果验收

**优先级 / 状态：** P1 / ENVIRONMENT

**前置：** 使用隔离测试数据；建立租户 A/B、授权用户和无权限用户，业务资源归属于明确租户。

**步骤：** 冻结样本与模型参数，运行真实模型和回归数据集

**预期：** 结果可复现、可对比，Mock不作为效果通过证据

## REQ 需求、附件与 PRD 修订

平台入口：`RequirementController`。

### REQ-01 需求草稿合并

**优先级 / 状态：** P1 / PARTIAL

**前置：** 使用隔离测试数据；建立租户 A/B、授权用户和无权限用户，业务资源归属于明确租户。

**步骤：** 合并文本和解析附件，包含空输入、重复输入及版本变化

**预期：** 来源与版本清晰，不重复合并或丢失正文

**证据入口：** [RequirementAttachmentServiceTest.java](../backend/src/test/java/com/aipal/service/RequirementAttachmentServiceTest.java), [RequirementPrdRevisionServiceTest.java](../backend/src/test/java/com/aipal/service/RequirementPrdRevisionServiceTest.java), [RequirementDraftServiceTest.java](../backend/src/test/java/com/aipal/service/RequirementDraftServiceTest.java)。具体执行状态以测试报告为准。

### REQ-02 附件解析状态

**优先级 / 状态：** P1 / PARTIAL

**前置：** 使用隔离测试数据；建立租户 A/B、授权用户和无权限用户，业务资源归属于明确租户。

**步骤：** 上传合法、超大、错误格式附件，解析成功和失败

**预期：** 大小与类型受限，解析失败可恢复，附件权限正确

**证据入口：** [RequirementAttachmentServiceTest.java](../backend/src/test/java/com/aipal/service/RequirementAttachmentServiceTest.java), [RequirementPrdRevisionServiceTest.java](../backend/src/test/java/com/aipal/service/RequirementPrdRevisionServiceTest.java), [RequirementDraftServiceTest.java](../backend/src/test/java/com/aipal/service/RequirementDraftServiceTest.java)。具体执行状态以测试报告为准。

### REQ-03 PRD 版本确认

**优先级 / 状态：** P1 / PARTIAL

**前置：** 使用隔离测试数据；建立租户 A/B、授权用户和无权限用户，业务资源归属于明确租户。

**步骤：** 生成、编辑、确认新 PRD 后读取旧版本和当前指针

**预期：** 历史不可变，确认状态与后续流水线版本一致

**证据入口：** [RequirementAttachmentServiceTest.java](../backend/src/test/java/com/aipal/service/RequirementAttachmentServiceTest.java), [RequirementPrdRevisionServiceTest.java](../backend/src/test/java/com/aipal/service/RequirementPrdRevisionServiceTest.java), [RequirementDraftServiceTest.java](../backend/src/test/java/com/aipal/service/RequirementDraftServiceTest.java)。具体执行状态以测试报告为准。

### REQ-04 确认并发与回滚

**优先级 / 状态：** P0 / DESIGNED

**前置：** 使用隔离测试数据；建立租户 A/B、授权用户和无权限用户，业务资源归属于明确租户。

**步骤：** 两人同时确认旧版本，审计或后续创建失败

**预期：** 只有一个确认生效，失败回滚，无多条下游流水线

### REQ-05 附件与项目隔离

**优先级 / 状态：** P0 / PARTIAL

**前置：** 使用隔离测试数据；建立租户 A/B、授权用户和无权限用户，业务资源归属于明确租户。

**步骤：** B 访问 A 的附件 ID、解析结果、下载路径

**预期：** 拒绝越权及路径逃逸，不返回本机敏感路径

**证据入口：** [RequirementAttachmentServiceTest.java](../backend/src/test/java/com/aipal/service/RequirementAttachmentServiceTest.java), [RequirementPrdRevisionServiceTest.java](../backend/src/test/java/com/aipal/service/RequirementPrdRevisionServiceTest.java), [RequirementDraftServiceTest.java](../backend/src/test/java/com/aipal/service/RequirementDraftServiceTest.java)。具体执行状态以测试报告为准。

### REQ-06 生成超时与重试

**优先级 / 状态：** P1 / DESIGNED

**前置：** 使用隔离测试数据；建立租户 A/B、授权用户和无权限用户，业务资源归属于明确租户。

**步骤：** 模型生成后响应丢失、超时、返回非法结构

**预期：** 结果状态真实，重试身份保留，用户输入不丢失

### REQ-07 消费端需求闭环

**优先级 / 状态：** P1 / ENVIRONMENT

**前置：** 使用隔离测试数据；建立租户 A/B、授权用户和无权限用户，业务资源归属于明确租户。

**步骤：** 真实浏览器登录→上传→合并→生成→确认 PRD

**预期：** 页面轮询、错误和业务状态一致，能回链后续流水线

## AUTO 自动化流水线与部署

平台入口：`AutomationPipelineController`。

### AUTO-01 阶段推进与门禁

**优先级 / 状态：** P1 / PARTIAL

**前置：** 使用隔离测试数据；建立租户 A/B、授权用户和无权限用户，业务资源归属于明确租户。

**步骤：** 需求→生成→质量→构建→测试→审批→部署逐阶段运行

**预期：** 必须通过的阶段失败即阻断，状态与产物来源一致

**证据入口：** [AutomationPipelineServiceTest.java](../backend/src/test/java/com/aipal/service/AutomationPipelineServiceTest.java), [ProjectTeamRunTransactionTest.java](../backend/src/test/java/com/aipal/service/ProjectTeamRunTransactionTest.java), [DeliveryConfigurationScenariosTest.java](../backend/src/test/java/com/aipal/service/DeliveryConfigurationScenariosTest.java)。具体执行状态以测试报告为准。

### AUTO-02 人工审批与驳回

**优先级 / 状态：** P1 / PARTIAL

**前置：** 使用隔离测试数据；建立租户 A/B、授权用户和无权限用户，业务资源归属于明确租户。

**步骤：** 批准、拒绝、重复审批并触发下一阶段

**预期：** 合法审批只推进一次，拒绝不会执行部署

**证据入口：** [AutomationPipelineServiceTest.java](../backend/src/test/java/com/aipal/service/AutomationPipelineServiceTest.java), [ProjectTeamRunTransactionTest.java](../backend/src/test/java/com/aipal/service/ProjectTeamRunTransactionTest.java), [DeliveryConfigurationScenariosTest.java](../backend/src/test/java/com/aipal/service/DeliveryConfigurationScenariosTest.java)。具体执行状态以测试报告为准。

### AUTO-03 部署配置密钥

**优先级 / 状态：** P0 / AUTOMATED

**前置：** 使用隔离测试数据；建立租户 A/B、授权用户和无权限用户，业务资源归属于明确租户。

**步骤：** 新建和编辑带掩码 Jenkins 凭据的配置

**预期：** 管理响应掩码，更新保留原秘密，运行快照使用正确值

**证据入口：** [AutomationPipelineServiceTest.java](../backend/src/test/java/com/aipal/service/AutomationPipelineServiceTest.java), [ProjectTeamRunTransactionTest.java](../backend/src/test/java/com/aipal/service/ProjectTeamRunTransactionTest.java), [DeliveryConfigurationScenariosTest.java](../backend/src/test/java/com/aipal/service/DeliveryConfigurationScenariosTest.java)。具体执行状态以测试报告为准。

### AUTO-04 部署快照校验

**优先级 / 状态：** P1 / AUTOMATED

**前置：** 使用隔离测试数据；建立租户 A/B、授权用户和无权限用户，业务资源归属于明确租户。

**步骤：** 使用禁用配置、坏 JSON 和越界超时参数

**预期：** 启动前拒绝，不能静默回退到默认部署

**证据入口：** [AutomationPipelineServiceTest.java](../backend/src/test/java/com/aipal/service/AutomationPipelineServiceTest.java), [ProjectTeamRunTransactionTest.java](../backend/src/test/java/com/aipal/service/ProjectTeamRunTransactionTest.java), [DeliveryConfigurationScenariosTest.java](../backend/src/test/java/com/aipal/service/DeliveryConfigurationScenariosTest.java)。具体执行状态以测试报告为准。

### AUTO-05 构建测试失败关闭

**优先级 / 状态：** P1 / PARTIAL

**前置：** 使用隔离测试数据；建立租户 A/B、授权用户和无权限用户，业务资源归属于明确租户。

**步骤：** 命令失败、解析失败、零测试或路径越界时运行

**预期：** 测试报告不伪造通过，保留原因并阻断后续阶段

**证据入口：** [AutomationPipelineServiceTest.java](../backend/src/test/java/com/aipal/service/AutomationPipelineServiceTest.java), [ProjectTeamRunTransactionTest.java](../backend/src/test/java/com/aipal/service/ProjectTeamRunTransactionTest.java), [DeliveryConfigurationScenariosTest.java](../backend/src/test/java/com/aipal/service/DeliveryConfigurationScenariosTest.java)。具体执行状态以测试报告为准。

### AUTO-06 流水线重复与崩溃

**优先级 / 状态：** P0 / DESIGNED

**前置：** 使用隔离测试数据；建立租户 A/B、授权用户和无权限用户，业务资源归属于明确租户。

**步骤：** 阶段启动后杀进程或丢响应，再重试同一业务请求

**预期：** 不重复生成、发布或部署，状态可恢复或明确失败

### AUTO-07 质量与审批状态竞争

**优先级 / 状态：** P1 / DESIGNED

**前置：** 使用隔离测试数据；建立租户 A/B、授权用户和无权限用户，业务资源归属于明确租户。

**步骤：** 质量结果到达同时取消、驳回或重跑阶段

**预期：** 过期结果不能放行新版本，审批绑定正确产物

### AUTO-08 真实交付与回滚

**优先级 / 状态：** P0 / ENVIRONMENT

**前置：** 使用隔离测试数据；建立租户 A/B、授权用户和无权限用户，业务资源归属于明确租户。

**步骤：** 在隔离测试环境执行 Docker/Jenkins 发布、健康检查和失败回滚

**预期：** 部署结果真实、凭据最小化、失败不影响其他租户

## QUALITY 代码质量标准、扫描与门禁

平台入口：`CodeQualityController`。

### QUALITY-01 标准与门禁输入

**优先级 / 状态：** P1 / AUTOMATED

**前置：** 使用隔离测试数据；建立租户 A/B、授权用户和无权限用户，业务资源归属于明确租户。

**步骤：** 创建空名称、非法状态、坏 gateConfig 和正常标准

**预期：** 非法输入写入前拒绝，标准可查询

**证据入口：** [DeliveryConfigurationScenariosTest.java](../backend/src/test/java/com/aipal/service/DeliveryConfigurationScenariosTest.java), [AutomationPipelineServiceTest.java](../backend/src/test/java/com/aipal/service/AutomationPipelineServiceTest.java)。具体执行状态以测试报告为准。

### QUALITY-02 标准启停快照

**优先级 / 状态：** P1 / AUTOMATED

**前置：** 使用隔离测试数据；建立租户 A/B、授权用户和无权限用户，业务资源归属于明确租户。

**步骤：** 选择禁用、删除和合法启用标准执行质量评估

**预期：** 只绑定可用标准，快照与历史结果可追踪

**证据入口：** [DeliveryConfigurationScenariosTest.java](../backend/src/test/java/com/aipal/service/DeliveryConfigurationScenariosTest.java), [AutomationPipelineServiceTest.java](../backend/src/test/java/com/aipal/service/AutomationPipelineServiceTest.java)。具体执行状态以测试报告为准。

### QUALITY-03 禁用空规则

**优先级 / 状态：** P1 / AUTOMATED

**前置：** 使用隔离测试数据；建立租户 A/B、授权用户和无权限用户，业务资源归属于明确租户。

**步骤：** 新增一条无标题的禁用规则再保存标准

**预期：** 按合同接受或返回明确400，不能出现内部NPE

**证据入口：** [DeliveryConfigurationScenariosTest.java](../backend/src/test/java/com/aipal/service/DeliveryConfigurationScenariosTest.java), [AutomationPipelineServiceTest.java](../backend/src/test/java/com/aipal/service/AutomationPipelineServiceTest.java)。具体执行状态以测试报告为准。

### QUALITY-04 质量阈值边界

**优先级 / 状态：** P1 / DESIGNED

**前置：** 使用隔离测试数据；建立租户 A/B、授权用户和无权限用户，业务资源归属于明确租户。

**步骤：** 评分恰好达到阈值、低于阈值、缺维度及非法数值

**预期：** 门禁计算正确，缺失证据不能通过

### QUALITY-05 扫描证据真实性

**优先级 / 状态：** P1 / DESIGNED

**前置：** 使用隔离测试数据；建立租户 A/B、授权用户和无权限用户，业务资源归属于明确租户。

**步骤：** 测试、静态扫描、安全扫描缺失或命令失败

**预期：** 对应质量维度失败，不能用模型评分覆盖硬失败

### QUALITY-06 恶意项目与隔离

**优先级 / 状态：** P0 / DESIGNED

**前置：** 使用隔离测试数据；建立租户 A/B、授权用户和无权限用户，业务资源归属于明确租户。

**步骤：** 扫描含脚本、软链接和宿主路径探测的测试项目

**预期：** 只在受限runner执行，不执行宿主不可信代码

### QUALITY-07 真实质量闭环

**优先级 / 状态：** P1 / ENVIRONMENT

**前置：** 使用隔离测试数据；建立租户 A/B、授权用户和无权限用户，业务资源归属于明确租户。

**步骤：** 真实项目编译、测试、扫描→评分→审批→产物查看

**预期：** 证据、源码版本和门禁结果一致，失败可定位

## GOV AI 输出治理与策略

平台入口：`AiOutputGovernanceController`。

### GOV-01 生成输出待审核

**优先级 / 状态：** P1 / AUTOMATED

**前置：** 使用隔离测试数据；建立租户 A/B、授权用户和无权限用户，业务资源归属于明确租户。

**步骤：** 生成 PRD、代码及其他产物后记录治理条目

**预期：** 初始审核状态正确，不自动放行未经确认输出

**证据入口：** [GovernanceBusinessScenariosTest.java](../backend/src/test/java/com/aipal/service/GovernanceBusinessScenariosTest.java)。具体执行状态以测试报告为准。

### GOV-02 阻断策略命中

**优先级 / 状态：** P1 / AUTOMATED

**前置：** 使用隔离测试数据；建立租户 A/B、授权用户和无权限用户，业务资源归属于明确租户。

**步骤：** 关键字、正则、高风险、缺测试策略分别命中

**预期：** 记录匹配依据，阻断标志真实影响后续阶段

**证据入口：** [GovernanceBusinessScenariosTest.java](../backend/src/test/java/com/aipal/service/GovernanceBusinessScenariosTest.java)。具体执行状态以测试报告为准。

### GOV-03 质量失败不可放行

**优先级 / 状态：** P1 / AUTOMATED

**前置：** 使用隔离测试数据；建立租户 A/B、授权用户和无权限用户，业务资源归属于明确租户。

**步骤：** 质量未达标并无额外策略命中时记录结果

**预期：** 治理记录 BLOCKED，不被默认为已批准

**证据入口：** [GovernanceBusinessScenariosTest.java](../backend/src/test/java/com/aipal/service/GovernanceBusinessScenariosTest.java)。具体执行状态以测试报告为准。

### GOV-04 风险合并不降级

**优先级 / 状态：** P1 / AUTOMATED

**前置：** 使用隔离测试数据；建立租户 A/B、授权用户和无权限用户，业务资源归属于明确租户。

**步骤：** 依次命中 CRITICAL 和 MAJOR，再颠倒顺序

**预期：** 最终风险取最高等级，与规则顺序无关

**证据入口：** [GovernanceBusinessScenariosTest.java](../backend/src/test/java/com/aipal/service/GovernanceBusinessScenariosTest.java)。具体执行状态以测试报告为准。

### GOV-05 无效策略失败关闭

**优先级 / 状态：** P1 / AUTOMATED

**前置：** 使用隔离测试数据；建立租户 A/B、授权用户和无权限用户，业务资源归属于明确租户。

**步骤：** 保存错误正则、未知 detector 和坏 JSON

**预期：** 创建时拒绝，不能静默当作永不命中

**证据入口：** [GovernanceBusinessScenariosTest.java](../backend/src/test/java/com/aipal/service/GovernanceBusinessScenariosTest.java)。具体执行状态以测试报告为准。

### GOV-06 审核并发与撤权

**优先级 / 状态：** P0 / DESIGNED

**前置：** 使用隔离测试数据；建立租户 A/B、授权用户和无权限用户，业务资源归属于明确租户。

**步骤：** 并发批准和拒绝、撤权后审核、已终态再审核

**预期：** 合法状态单向迁移，权限与审计一致

### GOV-07 产物与治理隔离

**优先级 / 状态：** P0 / DESIGNED

**前置：** 使用隔离测试数据；建立租户 A/B、授权用户和无权限用户，业务资源归属于明确租户。

**步骤：** A/B 相同业务名、伪造 pipeline 和 stage ID 查询审核

**预期：** 只可读写当前授权产物，不返回宿主秘密

### GOV-08 真实文件与门禁

**优先级 / 状态：** P1 / ENVIRONMENT

**前置：** 使用隔离测试数据；建立租户 A/B、授权用户和无权限用户，业务资源归属于明确租户。

**步骤：** 扫描真实产物中的风险内容并尝试推进发布

**预期：** 风险能被检测且确实阻断发布，文件读取受控

## BILL 用量、费用、预算与账单导出

平台入口：`BillingController`。

### BILL-01 空账本与合计

**优先级 / 状态：** P1 / AUTOMATED

**前置：** 使用隔离测试数据；建立租户 A/B、授权用户和无权限用户，业务资源归属于明确租户。

**步骤：** 空账本、Agent与流水线混合账本、零Token作业

**预期：** 总量与分项一致，不重复计数，不出现负费用

**证据入口：** [BillingBusinessScenariosTest.java](../backend/src/test/java/com/aipal/service/BillingBusinessScenariosTest.java)。具体执行状态以测试报告为准。

### BILL-02 来源和资源筛选

**优先级 / 状态：** P1 / AUTOMATED

**前置：** 使用隔离测试数据；建立租户 A/B、授权用户和无权限用户，业务资源归属于明确租户。

**步骤：** 按AGENT、PIPELINE、Agent、用户及未知source筛选

**预期：** 筛选正确；未知来源不能扩大查询范围

**证据入口：** [BillingBusinessScenariosTest.java](../backend/src/test/java/com/aipal/service/BillingBusinessScenariosTest.java)。具体执行状态以测试报告为准。

### BILL-03 时间范围与趋势

**优先级 / 状态：** P1 / AUTOMATED

**前置：** 使用隔离测试数据；建立租户 A/B、授权用户和无权限用户，业务资源归属于明确租户。

**步骤：** 跨日、无调用日期、反向日期范围查询趋势

**预期：** 边界包含正确，空日补零，反向范围明确拒绝

**证据入口：** [BillingBusinessScenariosTest.java](../backend/src/test/java/com/aipal/service/BillingBusinessScenariosTest.java)。具体执行状态以测试报告为准。

### BILL-04 CSV字段完整性

**优先级 / 状态：** P1 / AUTOMATED

**前置：** 使用隔离测试数据；建立租户 A/B、授权用户和无权限用户，业务资源归属于明确租户。

**步骤：** 导出含逗号、引号和换行用户名的账单

**预期：** 符合CSV转义规则，重新导入不串列或增加伪记录

**证据入口：** [BillingBusinessScenariosTest.java](../backend/src/test/java/com/aipal/service/BillingBusinessScenariosTest.java)。具体执行状态以测试报告为准。

### BILL-05 预算默认值

**优先级 / 状态：** P1 / AUTOMATED

**前置：** 使用隔离测试数据；建立租户 A/B、授权用户和无权限用户，业务资源归属于明确租户。

**步骤：** 创建未指定状态与告警阈值的预算

**预期：** 应用约定默认值，查询展示一致

**证据入口：** [BillingBusinessScenariosTest.java](../backend/src/test/java/com/aipal/service/BillingBusinessScenariosTest.java)。具体执行状态以测试报告为准。

### BILL-06 预算输入与并发

**优先级 / 状态：** P1 / DESIGNED

**前置：** 使用隔离测试数据；建立租户 A/B、授权用户和无权限用户，业务资源归属于明确租户。

**步骤：** 负金额、非法阈值、重复预算及并发更新

**预期：** 非法值拒绝，冲突可解释，不覆盖其他租户预算

### BILL-07 账本与权限隔离

**优先级 / 状态：** P0 / DESIGNED

**前置：** 使用隔离测试数据；建立租户 A/B、授权用户和无权限用户，业务资源归属于明确租户。

**步骤：** B按A的用户、Agent或业务ID查询和导出

**预期：** 只能访问授权租户，不通过导出绕过读取权限

### BILL-08 真实成本核对

**优先级 / 状态：** P1 / ENVIRONMENT

**前置：** 使用隔离测试数据；建立租户 A/B、授权用户和无权限用户，业务资源归属于明确租户。

**步骤：** 真实模型调用、失败调用、流水线作业后核对账单

**预期：** Token来源可追踪，报表、CSV和业务记录一致

## BIZ 客户、业务模块、调用与客户授权

平台入口：`CustomerController`, `BizModuleController`, `AgentAuthController`, `InvocationController`。

### BIZ-01 客户与余额维护

**优先级 / 状态：** P1 / PARTIAL

**前置：** 使用隔离测试数据；建立租户 A/B、授权用户和无权限用户，业务资源归属于明确租户。

**步骤：** 新增、编辑、禁用客户，充值与消费后读取流水

**预期：** 余额和交易一致，金额精度正确，禁用客户不可调用

**证据入口：** [CustomerServiceTest.java](../backend/src/test/java/com/aipal/service/CustomerServiceTest.java), [CallRecordServiceTest.java](../backend/src/test/java/com/aipal/service/CallRecordServiceTest.java)。具体执行状态以测试报告为准。

### BIZ-02 余额并发与回滚

**优先级 / 状态：** P0 / DESIGNED

**前置：** 使用隔离测试数据；建立租户 A/B、授权用户和无权限用户，业务资源归属于明确租户。

**步骤：** 并发扣费、重复交易号、流水写入失败

**预期：** 不超扣或重复记账，余额和流水共同回滚

### BIZ-03 业务模块生命周期

**优先级 / 状态：** P1 / DESIGNED

**前置：** 使用隔离测试数据；建立租户 A/B、授权用户和无权限用户，业务资源归属于明确租户。

**步骤：** 创建、修改、停用、删除模块并检查Agent引用

**预期：** 失效关联拒绝，已有历史记录仍可追踪

### BIZ-04 客户Agent授权

**优先级 / 状态：** P1 / DESIGNED

**前置：** 使用隔离测试数据；建立租户 A/B、授权用户和无权限用户，业务资源归属于明确租户。

**步骤：** 授权、撤销、过期和跨客户使用相同Agent

**预期：** 只允许有效授权，撤销后新调用立即拒绝

### BIZ-05 实际调用参数

**优先级 / 状态：** P1 / DESIGNED

**前置：** 使用隔离测试数据；建立租户 A/B、授权用户和无权限用户，业务资源归属于明确租户。

**步骤：** 正常、空、超大和非法调用参数请求已授权Agent

**预期：** 输入边界明确，错误不触发副作用，不泄漏内部堆栈

### BIZ-06 调用失败与超时

**优先级 / 状态：** P1 / DESIGNED

**前置：** 使用隔离测试数据；建立租户 A/B、授权用户和无权限用户，业务资源归属于明确租户。

**步骤：** Agent离线、模型超时和响应结构错误

**预期：** 记录真实失败、耗时与成本，不能返回伪成功

### BIZ-07 客户租户隔离

**优先级 / 状态：** P0 / DESIGNED

**前置：** 使用隔离测试数据；建立租户 A/B、授权用户和无权限用户，业务资源归属于明确租户。

**步骤：** B使用A的客户、模块、授权和调用记录ID

**预期：** 读写及统计全部隔离

### BIZ-08 客户完整调用链

**优先级 / 状态：** P1 / ENVIRONMENT

**前置：** 使用隔离测试数据；建立租户 A/B、授权用户和无权限用户，业务资源归属于明确租户。

**步骤：** 真实客户授权→调用Agent→查看调用记录、费用和告警

**预期：** 授权、运行、计费、监控证据能够回链

## OBS 监控、统计、告警、审计与运营看板

平台入口：`MonitorController`, `AuditLogController`, `AlertController`, `StatisticsController`, `PlatformAnalyticsController`, `BusinessDashboardController`。

### OBS-01 监控列表和过滤

**优先级 / 状态：** P1 / PARTIAL

**前置：** 使用隔离测试数据；建立租户 A/B、授权用户和无权限用户，业务资源归属于明确租户。

**步骤：** 调用、任务、图谱按时间、Agent、状态分页查询

**预期：** 分页总数、排序、空数据和聚合正确

**证据入口：** [AlertServiceTest.java](../backend/src/test/java/com/aipal/service/AlertServiceTest.java), [BusinessDashboardServiceTest.java](../backend/src/test/java/com/aipal/service/BusinessDashboardServiceTest.java), [MonitorControllerTest.java](../backend/src/test/java/com/aipal/controller/MonitorControllerTest.java)。具体执行状态以测试报告为准。

### OBS-02 告警条件与恢复

**优先级 / 状态：** P1 / PARTIAL

**前置：** 使用隔离测试数据；建立租户 A/B、授权用户和无权限用户，业务资源归属于明确租户。

**步骤：** 阈值边界、重复触发、恢复再触发和停用规则

**预期：** 告警不风暴，状态和恢复时间正确

**证据入口：** [AlertServiceTest.java](../backend/src/test/java/com/aipal/service/AlertServiceTest.java), [BusinessDashboardServiceTest.java](../backend/src/test/java/com/aipal/service/BusinessDashboardServiceTest.java), [MonitorControllerTest.java](../backend/src/test/java/com/aipal/controller/MonitorControllerTest.java)。具体执行状态以测试报告为准。

### OBS-03 告警投递失败

**优先级 / 状态：** P1 / DESIGNED

**前置：** 使用隔离测试数据；建立租户 A/B、授权用户和无权限用户，业务资源归属于明确租户。

**步骤：** 通知通道异常、超时、重复确认告警

**预期：** 失败可追踪，重试不重复产生业务告警

### OBS-04 看板口径

**优先级 / 状态：** P1 / PARTIAL

**前置：** 使用隔离测试数据；建立租户 A/B、授权用户和无权限用户，业务资源归属于明确租户。

**步骤：** 构造成功、失败、运行中、取消和试运行样本

**预期：** 卡片、趋势和列表使用一致业务口径

**证据入口：** [AlertServiceTest.java](../backend/src/test/java/com/aipal/service/AlertServiceTest.java), [BusinessDashboardServiceTest.java](../backend/src/test/java/com/aipal/service/BusinessDashboardServiceTest.java), [MonitorControllerTest.java](../backend/src/test/java/com/aipal/controller/MonitorControllerTest.java)。具体执行状态以测试报告为准。

### OBS-05 审计敏感字段

**优先级 / 状态：** P1 / DESIGNED

**前置：** 使用隔离测试数据；建立租户 A/B、授权用户和无权限用户，业务资源归属于明确租户。

**步骤：** 登录失败、授权失败、工具和发布操作含秘密参数

**预期：** 审计保留责任信息，秘密和私聊正文被脱敏

### OBS-06 统计租户隔离

**优先级 / 状态：** P0 / DESIGNED

**前置：** 使用隔离测试数据；建立租户 A/B、授权用户和无权限用户，业务资源归属于明确租户。

**步骤：** A/B重用资源名、trace和用户名称查询报表

**预期：** 列表、总量、趋势和导出都按授权范围统计

### OBS-07 大范围查询

**优先级 / 状态：** P1 / DESIGNED

**前置：** 使用隔离测试数据；建立租户 A/B、授权用户和无权限用户，业务资源归属于明确租户。

**步骤：** 超大分页、反向时间、大数据量报表和导出

**预期：** 请求有界、错误明确，不阻塞关键执行线程

### OBS-08 真实故障观测

**优先级 / 状态：** P1 / ENVIRONMENT

**前置：** 使用隔离测试数据；建立租户 A/B、授权用户和无权限用户，业务资源归属于明确租户。

**步骤：** 停止依赖服务、制造执行失败后观察告警与看板

**预期：** 故障及时可见，恢复后状态一致，有可回链Trace

## MODEL 模型目录、能力与连接

平台入口：`ModelController`。

### MODEL-01 模型能力配置

**优先级 / 状态：** P1 / PARTIAL

**前置：** 使用隔离测试数据；建立租户 A/B、授权用户和无权限用户，业务资源归属于明确租户。

**步骤：** 维护CHAT、VISION、ASR、Embedding模型和默认能力

**预期：** 能力与默认选择正确，不把不兼容模型用于任务

**证据入口：** [ModelServiceCapabilityTest.java](../backend/src/test/java/com/aipal/service/ModelServiceCapabilityTest.java), [MultimodalModelClientTest.java](../backend/src/test/java/com/aipal/service/MultimodalModelClientTest.java)。具体执行状态以测试报告为准。

### MODEL-02 模型密钥掩码

**优先级 / 状态：** P0 / PARTIAL

**前置：** 使用隔离测试数据；建立租户 A/B、授权用户和无权限用户，业务资源归属于明确租户。

**步骤：** 创建、查询、编辑带掩码密钥的模型配置

**预期：** 返回值掩码，保留原密钥，运行使用正确秘密

**证据入口：** [ModelServiceCapabilityTest.java](../backend/src/test/java/com/aipal/service/ModelServiceCapabilityTest.java), [MultimodalModelClientTest.java](../backend/src/test/java/com/aipal/service/MultimodalModelClientTest.java)。具体执行状态以测试报告为准。

### MODEL-03 默认模型并发

**优先级 / 状态：** P1 / DESIGNED

**前置：** 使用隔离测试数据；建立租户 A/B、授权用户和无权限用户，业务资源归属于明确租户。

**步骤：** 并发设置两个默认模型，停用或删除当前默认

**预期：** 每能力选择确定，失效模型不继续被选中

### MODEL-04 模型连接异常

**优先级 / 状态：** P1 / DESIGNED

**前置：** 使用隔离测试数据；建立租户 A/B、授权用户和无权限用户，业务资源归属于明确租户。

**步骤：** 401、429、500、超时、坏JSON和空响应

**预期：** 错误分类明确，有限重试，无成功占位输出

### MODEL-05 模型租户隔离

**优先级 / 状态：** P0 / DESIGNED

**前置：** 使用隔离测试数据；建立租户 A/B、授权用户和无权限用户，业务资源归属于明确租户。

**步骤：** B用A的模型ID、code或endpoint绑定运行

**预期：** 禁止越权使用凭据和模型资源

### MODEL-06 多模态参数契约

**优先级 / 状态：** P1 / PARTIAL

**前置：** 使用隔离测试数据；建立租户 A/B、授权用户和无权限用户，业务资源归属于明确租户。

**步骤：** 图像、语音、文本请求与不支持能力组合

**预期：** 协议序列化正确，能力不匹配提前拒绝

**证据入口：** [ModelServiceCapabilityTest.java](../backend/src/test/java/com/aipal/service/ModelServiceCapabilityTest.java), [MultimodalModelClientTest.java](../backend/src/test/java/com/aipal/service/MultimodalModelClientTest.java)。具体执行状态以测试报告为准。

### MODEL-07 真实模型验收

**优先级 / 状态：** P1 / ENVIRONMENT

**前置：** 使用隔离测试数据；建立租户 A/B、授权用户和无权限用户，业务资源归属于明确租户。

**步骤：** 用测试凭据分别调用真实CHAT、VISION、ASR和Embedding

**预期：** 成功和失败状态真实，响应、Token与Trace一致

## TRAIN 模型训练与产物

平台入口：`ModelTrainingController`。

### TRAIN-01 训练配置与数据

**优先级 / 状态：** P1 / PARTIAL

**前置：** 使用隔离测试数据；建立租户 A/B、授权用户和无权限用户，业务资源归属于明确租户。

**步骤：** 创建训练任务，测试缺数据、坏参数、非法路径和正常输入

**预期：** 无效任务不能启动，数据和模型快照可查

**证据入口：** [ModelTrainingServiceTest.java](../backend/src/test/java/com/aipal/service/ModelTrainingServiceTest.java)。具体执行状态以测试报告为准。

### TRAIN-02 训练状态与日志

**优先级 / 状态：** P1 / PARTIAL

**前置：** 使用隔离测试数据；建立租户 A/B、授权用户和无权限用户，业务资源归属于明确租户。

**步骤：** 启动、查询日志、失败、取消、完成

**预期：** 状态与进程一致，日志截断和脱敏正确

**证据入口：** [ModelTrainingServiceTest.java](../backend/src/test/java/com/aipal/service/ModelTrainingServiceTest.java)。具体执行状态以测试报告为准。

### TRAIN-03 并发训练限额

**优先级 / 状态：** P1 / DESIGNED

**前置：** 使用隔离测试数据；建立租户 A/B、授权用户和无权限用户，业务资源归属于明确租户。

**步骤：** 同时启动超过资源额度的训练

**预期：** 超额拒绝，GPU、内存和磁盘使用有界

### TRAIN-04 取消与进程树回收

**优先级 / 状态：** P1 / DESIGNED

**前置：** 使用隔离测试数据；建立租户 A/B、授权用户和无权限用户，业务资源归属于明确租户。

**步骤：** 训练创建子进程后取消或超时

**预期：** 整个进程树停止，资源释放，无迟到成功覆盖

### TRAIN-05 训练路径与隔离

**优先级 / 状态：** P0 / DESIGNED

**前置：** 使用隔离测试数据；建立租户 A/B、授权用户和无权限用户，业务资源归属于明确租户。

**步骤：** 训练参数包含越界路径、软链接或其他租户输出目录

**预期：** 拒绝越界，不在宿主执行不可信脚本

### TRAIN-06 产物完整性

**优先级 / 状态：** P1 / DESIGNED

**前置：** 使用隔离测试数据；建立租户 A/B、授权用户和无权限用户，业务资源归属于明确租户。

**步骤：** 训练中断留下部分模型后尝试发布或加载

**预期：** 只有校验完整的产物可用，失败产物不可误发布

### TRAIN-07 真实训练闭环

**优先级 / 状态：** P1 / ENVIRONMENT

**前置：** 使用隔离测试数据；建立租户 A/B、授权用户和无权限用户，业务资源归属于明确租户。

**步骤：** 隔离环境训练小样本→验证产物→载入Embedding服务

**预期：** 训练结果真实可用，失败和取消证据完整

## VOICE 实时语音、TTS与配置

平台入口：`RealtimeAsrController`, `TtsController`, `TtsConfigController`。

### VOICE-01 ASR票据身份

**优先级 / 状态：** P1 / AUTOMATED

**前置：** 使用隔离测试数据；建立租户 A/B、授权用户和无权限用户，业务资源归属于明确租户。

**步骤：** 认证用户创建票据并检查绑定租户、用户及音频参数

**预期：** 凭据随机且独立，参数与服务能力一致

**证据入口：** [RealtimeAsrBusinessScenariosTest.java](../backend/src/test/java/com/aipal/service/RealtimeAsrBusinessScenariosTest.java), [TtsAgentTest.java](../backend/src/test/java/com/aipal/agent/TtsAgentTest.java)。具体执行状态以测试报告为准。

### VOICE-02 ASR失效票据

**优先级 / 状态：** P1 / AUTOMATED

**前置：** 使用隔离测试数据；建立租户 A/B、授权用户和无权限用户，业务资源归属于明确租户。

**步骤：** 使用空ID、错误Token、过期票据、删除后票据

**预期：** 全部受控拒绝，非法输入不产生内部异常

**证据入口：** [RealtimeAsrBusinessScenariosTest.java](../backend/src/test/java/com/aipal/service/RealtimeAsrBusinessScenariosTest.java), [TtsAgentTest.java](../backend/src/test/java/com/aipal/agent/TtsAgentTest.java)。具体执行状态以测试报告为准。

### VOICE-03 ASR连接与重复使用

**优先级 / 状态：** P1 / DESIGNED

**前置：** 使用隔离测试数据；建立租户 A/B、授权用户和无权限用户，业务资源归属于明确租户。

**步骤：** 两个WebSocket重用同一票据并断线重连

**预期：** 票据复用策略明确，不出现不同连接混用音频

### VOICE-04 音频帧与背压

**优先级 / 状态：** P1 / DESIGNED

**前置：** 使用隔离测试数据；建立租户 A/B、授权用户和无权限用户，业务资源归属于明确租户。

**步骤：** 错误格式、超大帧、过快帧、长时间静音

**预期：** 协议错误可解释，缓冲有界，连接与资源及时回收

### VOICE-05 TTS输入和音色

**优先级 / 状态：** P1 / PARTIAL

**前置：** 使用隔离测试数据；建立租户 A/B、授权用户和无权限用户，业务资源归属于明确租户。

**步骤：** 合法文本、空文本、超长文本、失效音色和模型

**预期：** 校验正确，产物状态与可播放音频一致

**证据入口：** [RealtimeAsrBusinessScenariosTest.java](../backend/src/test/java/com/aipal/service/RealtimeAsrBusinessScenariosTest.java), [TtsAgentTest.java](../backend/src/test/java/com/aipal/agent/TtsAgentTest.java)。具体执行状态以测试报告为准。

### VOICE-06 语音跨租户隔离

**优先级 / 状态：** P0 / DESIGNED

**前置：** 使用隔离测试数据；建立租户 A/B、授权用户和无权限用户，业务资源归属于明确租户。

**步骤：** B重放A的会话ID、任务ID和音频下载地址

**预期：** 没有凭据不能访问A的语音与文本

### VOICE-07 语音配置密钥

**优先级 / 状态：** P0 / DESIGNED

**前置：** 使用隔离测试数据；建立租户 A/B、授权用户和无权限用户，业务资源归属于明确租户。

**步骤：** 创建、查询、编辑和停用语音服务配置

**预期：** 秘密掩码、默认选择正确，停用后新请求拒绝

### VOICE-08 真实语音端到端

**优先级 / 状态：** P1 / ENVIRONMENT

**前置：** 使用隔离测试数据；建立租户 A/B、授权用户和无权限用户，业务资源归属于明确租户。

**步骤：** 浏览器录音→实时转写→TTS播放，期间断网重连

**预期：** 文本、音频和状态一致，不泄漏Token到日志或其他用户
