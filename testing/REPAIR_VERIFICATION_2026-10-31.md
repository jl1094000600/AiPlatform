# 缺陷修复复验与真实使用验收

日期：2026-10-31；代码：`00978f0`加当前本地未提交修复。复验开始后产品源码哈希未变。范围为平台功能，包括平台内Agent管理、Runtime、工具审批和工作流；独立Agent业务效果暂缓。

## 结论与执行结果

**原有失败断言全部转绿，但不能判定缺陷全部关闭或系统可以放行。** 原19项中16项在现有自动化范围内验证通过；DEF-007、DEF-012、DEF-013部分修复。补充验收和真实浏览器操作确认7类待修复问题，对应后端6条、前端2条失败断言。

| 检查 | 结果 | 证据边界 |
|---|---|---|
| 原有后端完整回归 | 1425/1425通过 | 原20条失败转绿；当时verify与打包成功 |
| 加入补充验收后的最终后端 | 1431项：1425通过、6失败、0错误、0跳过 | 最终verify失败，不能用较早打包成功代替当前通过 |
| 原新增平台页面测试 | 25/25通过 | 原13条失败转绿 |
| 加入使用过程测试后的管理端 | 31项：29通过、2失败、0跳过 | 新6条中4通过、2失败；另原指派18检查、画板29检查通过 |
| 消费端契约 | 5/5通过 | 不代表真实消费端浏览器流程通过 |
| 管理端、消费端生产构建 | 均通过 | 管理端分包体积提示不计功能失败 |
| 接口与业务登记 | 通过 | 52个Controller、356路由、21域、173主场景；不是全业务通过率 |
| 真实浏览器+后端+MySQL | 部分通过，关键链路失败 | 拖拽/保存可用，触发失败、跨编排发布错误 |

首次沙箱内后端运行被Mockito初始化与本机依赖权限阻断，随后用正常本机权限重跑。最终结果没有初始化错误或跳过，沙箱错误未计为产品缺陷。

## 当前需要修复的问题

### RV-001 / P1：没有取得执行权仍启动工作流

关联DEF-013。数据库领取已能拒绝竞争者，但调用方仅记录警告，仍提交异步任务。数据库中worker-a持有有效租约，另一服务调用startExecution，acquireLease=false后入口没有拒绝。

定位：`backend/src/main/java/com/aipal/service/WorkflowExecutionServiceImpl.java:1032`、`:136`。失败用例：`WorkflowRepairVerificationTest.aWorkerWithoutTheLeaseMustNotStartExecution`。

验收：未取得租约不得安排任务、节点、心跳或超时；失去所有权后停止旧worker写入和副作用。本次证明服务级重入/竞争边界，不宣称公开HTTP已复现重复工具执行；双实例真实验收仍需完成。

### RV-002 / P1：恢复扫描可能误杀刚续租的活跃任务

关联DEF-012。扫描先读到过期记录，随后合法worker续租，扫描仍按旧快照调用finishCas。实际任务变成FAILED，恢复数为1；正确应保持RUNNING、恢复数0。

定位：`backend/src/main/java/com/aipal/service/WorkflowReliabilityService.java:241`。失败用例：`WorkflowRepairVerificationTest.aLeaseRenewedAfterTheRecoveryReadMustNotBeFailed`，使用真实租户插件和H2 SQL，以确定的交错顺序模拟并发，不依赖随机睡眠。

验收：状态、过期时间和owner/版本条件在同一原子更新中校验；竞争失败不得清理活跃任务或产生RECOVERED事件。

### RV-003 / P2：历史短区间被误认为超长查询

关联DEF-007，修复引入的限制问题。查询两年前连续两天的用量，被“查询范围不能超过366天”拒绝，虽然区间只有两天。

定位：`backend/src/main/java/com/aipal/service/BillingService.java:152`。失败用例：`BillingRepairVerificationTest.aShortHistoricalRangeMustNotBeRejectedAsAnOversizedQuery`。

验收：区间长度与数据年龄分开。如果产品确有保留期，应明确合同和界面反馈，不能用区间长度错误代替保留期规则。

### RV-004 / P2：单边日期可以绕过校验

关联DEF-007。只给endDate=今天+400天，默认start=今天-6天，最终超过366天却成功；只给endDate=今天-30天，默认start晚于end，返回空成功而非日期错误。

定位：`backend/src/main/java/com/aipal/service/BillingService.java:66`、`:144`。失败用例：`BillingRepairVerificationTest.aDefaultedStartMustNotBypassTheTrendRangeLimit`、`aDefaultedStartAfterTheSuppliedEndMustBeRejected`。

验收：先补默认值，再对实际查询与趋势生成的区间统一校验。

### RV-005 / P1：新数据库缺少租约列，画板触发失败

关联DEF-012的迁移前置条件。真实本地环境中，同一MySQL已有原平台库，用独立新库初始化并启动，保存、发布并触发START→END。页面“触发失败”，真实SQL报`Unknown column 'owner' in 'field list'`，查询执行历史也受影响。

根因：初始化列检查调用`getColumns(null, null, table, column)`，没有限定当前catalog，可把其他数据库的同名列误认为当前库已有。定位：`backend/src/main/java/com/aipal/config/WorkflowReliabilitySchemaInitializer.java:61`。

失败用例：`WorkflowSchemaRepairVerificationTest.anotherSchemasLeaseColumnsCannotSuppressMigrationOfTheCurrentDatabase`；元数据替身模拟“当前库没有、其他库已有”，验收当前库仍要迁移。真实浏览器错误和日志是另一份独立证据。

同一初始化器的`CREATE INDEX IF NOT EXISTS`也被本机MySQL实测拒绝，异常只记警告。它不单独计一条失败断言；H2支持该语法不能证明MySQL兼容。

验收：限定当前catalog、使用MySQL支持的索引检查/DDL；关键迁移失败不能静默吞掉；真实验证全新库和已有库升级。

### RV-006 / P1：查看A历史后，把B的图发布成A的新版本

**真实浏览器、真实发布、真实版本详情已确认。** 新建保存A“UAT-基础闭环”；新建B“UAT-B-上下文隔离”，节点改名“B专属开始”，连线并保存；打开A的“历史”。页面名称与当前ID切到A，画板和属性仍来自B。点击“发布版本”成功；从A版本菜单打开#3，Definition明确包含`label: B专属开始`，版本ID=3。

定位：`front/src/views/WorkflowEditor.vue:670`未加载/清空完整上下文；`:1011`使用当前ID和残留图发布。失败用例：`WorkflowUsageScenarios.test.js / WF-U01`。

验收：历史用独立只读视图，或先完整加载对应编排；节点、版本、执行历史绑定同一编排ID，发布前检查编辑上下文。按上述连续操作，A绝不能生成B内容的新版本。

### RV-007 / P1：迟到响应覆盖最后选择的编排

证据为实际页面处理函数的组件测试与受控网络时序；没有冒充浏览器延迟注入复现。加载A后立即打开B，B先完成，A旧响应最后返回，currentWorkflow和画板变回A，后续操作可能作用于错误编排。

定位：`front/src/views/WorkflowEditor.vue:607`之后没有请求代次/资源检查。失败用例：`WorkflowUsageScenarios.test.js / WF-U03`。

验收：最后一次导航有效；详情、版本、执行历史所有回写都验证同一请求代次与编排ID，关闭和切换使旧请求失效。

## 原19项处置

“自动化验证通过”只覆盖已执行断言和相应代码检查，不代表真实环境/UAT所有组合完成。原始复现保留以便追溯。

| 原编号 | 本次结论 | 依据/剩余事项 |
|---|---|---|
| DEF-001 | 自动化验证通过 | COL-F01 |
| DEF-002 | 自动化验证通过 | COL-F02，已带所选agentId；真实草稿仍需UAT |
| DEF-003 | 自动化验证通过 | COL-F03/04/05/06/18；仅项目协作，工作流问题另列 |
| DEF-004 | 自动化验证通过 | COL-F08/09/10/11，业务错误注入 |
| DEF-005 | 自动化验证通过 | COL-F14，重试复用发送身份 |
| DEF-006 | 自动化验证通过 | COL-F15；后端权限不放宽 |
| DEF-007 | 部分修复 | 原测试绿，RV-003/004仍失败 |
| DEF-008 | 自动化验证通过 | CSV转义；公式前缀产品策略另验 |
| DEF-009 | 自动化验证通过 | 更新/删除样例的Prompt归属检查 |
| DEF-010 | 自动化验证通过 | 空ASR会话受控拒绝 |
| DEF-011 | 自动化验证通过 | 非法枚举拒绝；旧数据迁移另验 |
| DEF-012 | 部分修复 | 已接调用、心跳、恢复；RV-002/005阻断关闭 |
| DEF-013 | 部分修复 | 数据库不抢活跃owner，调用方仍忽略失败；RV-001 |
| DEF-014 | 自动化验证通过 | 等待审批可续租、非owner拒绝 |
| DEF-015 | 自动化验证通过 | 非数值向量拒绝；真实向量服务另验 |
| DEF-016 | 自动化验证通过 | 风险不被后续MAJOR降级 |
| DEF-017 | 自动化验证通过 | 无效正则/检测器保存拒绝；检查了运行侧失败关闭代码 |
| DEF-018 | 自动化验证通过 | 禁用空标题规则不再NPE |
| DEF-019 | 自动化验证通过 | 负预算不产生负Token账目 |

## 实际画板步骤和截图

本轮使用真实管理端、Spring Boot和本机MySQL。专用随机库`ai_platform_uat_d505278664`与原业务库分开；通过真实登录页面使用临时测试账号，没有伪造JWT或改前端权限。基础执行链无模型/外部工具副作用。

| 步骤 | 操作 | 结果 | 截图 |
|---|---|---|---|
| 1 | 启动隔离环境、登录 | 通过；早期登录阻断已解决 | 01仅为早期阻断记录 |
| 2 | 新建空编排 | 通过 | 02 |
| 3 | 拖入START、END | 通过；初次自动放大后重叠，需手动移开 | 03 |
| 4 | 移动START并拖出连线 | 通过，方向手柄正确 | 04 |
| 5 | 保存并重新打开 | 通过，节点/连线恢复 | 05 |
| 6 | 发布正常版本 | 通过 | 发布反馈与版本菜单 |
| 7 | 触发并查执行 | 失败，RV-005 | 真实错误日志；10为瞬时提示，仅诊断，不纳入稳定视觉截图 |
| 8 | 创建B，改名、连线、保存 | 通过 | 后续B专属标签与真实保存反馈 |
| 9 | 查看A历史 | 失败，显示B图 | 06 |
| 10 | 从该视图发布，再查版本 | 失败，错误发布未被阻止，A的#3保存B定义 | 07、08 |
| 11 | 关闭后新建 | 通过，空画板和属性清空 | 09 |
| 12 | 试运行、Trace、审批、取消完整页面链 | 本轮未完成；当前画板未见对应入口，其他页面路径待验证 | 不计通过 |

步骤2，空画板：

![02 新建](evidence/repair-2026-10-31/02-empty-editor.png)

步骤3，真实拖入后发生重叠：

![03 拖入节点](evidence/repair-2026-10-31/03-dragged-nodes.png)

步骤4，移动并连线成功：

![04 连线](evidence/repair-2026-10-31/04-connected.png)

步骤5，保存后重开：

![05 重开](evidence/repair-2026-10-31/05-reopened.png)

步骤9，A名称+B图：

![06 查看A历史串入B图](evidence/repair-2026-10-31/06-history-cross-workflow.png)

步骤10，错误发布成功及真实版本详情：

![07 错误发布](evidence/repair-2026-10-31/07-cross-workflow-published.png)

![08 后端返回的版本详情](evidence/repair-2026-10-31/08-wrong-version-detail.png)

步骤11，新建实际已清空：

![09 新建为空](evidence/repair-2026-10-31/09-new-editor.png)

这些是本轮原始浏览器截图，保存后已逐一检查，未使用生成图片替代。

## 证据纠偏、环境问题与未完成项

- 最初单函数夹具把“新建仍保留选择”判失败。浏览器显示Vue Flow清空模型后回传父组件，属性区实际清空。已补夹具缺失的模型回传，WF-U02通过，不计产品缺陷。
- 截图可见初始自动放大、节点重叠和较小手柄，建议补缩放/适应画布及键盘替代操作。没有测量对比度、屏幕阅读器、多尺寸或完整键盘流程，不宣称无障碍合规。
- README仅导入init.sql的快速启动缺少工作流/流水线基础表，后端启动失败；正式部署另有完整bootstrap，应统一入口与说明。
- 完整bootstrap追加脚本时出现code_quality相关列和layout_json重复添加。隔离库跳过并记录已存在列以继续验收，未改产品脚本；全新安装可重复性仍待收口。
- 没有手工补齐租约列来伪造触发通过。RV-005的初始化问题保持原样，当前触发仍失败。
- 真实双实例崩溃恢复、完整复杂画板、工具审批/取消、多租户浏览器、Redis/Chroma/模型故障与其他业务域UAT未完成。[使用过程用例](USER_JOURNEY_ACCEPTANCE.md)细化36条画板场景及其他业务域流程；不与173个主场景重复计算覆盖率。

## 复验与变更范围

后端执行`mvn -o -B verify`；管理端`npm run test:business`；消费端`npm test`；仓库根目录`node scripts/check-business-scenarios.mjs`。

新增后端3个验收类共6项、前端使用过程6项并接入现有入口；保留正确行为断言作为修复门禁。更新台账与截图，没有修改产品业务源码，没有Git提交。飞书/钉钉设计仍在忽略目录。

验收结束后已停止本轮启动的前后端服务，专用UAT库保留复现数据；原有业务库未用于画板操作。
