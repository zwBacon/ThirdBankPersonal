# 云盾银行统一产品平台 · 端到端集成测试报告（模板）

> 使用方式：复制本文件为 `docs/e2e/reports/YYYYMMDD-<版本号>-e2e-report.md` 后填写。
> 执行入口：`mvn -pl e2e-tests test -De2e.gatewayUrl=http://<网关> -De2e.mode=gateway`
> 断言失败信息格式：`【验收失败】<规则编号> | 步骤：<步骤> | 断言：<期望> | 实际：<请求/HTTP/code/msg/traceId/响应体>`，
> 可直接据此定位违反的说明书条款。

## 1. 基本信息

| 项目 | 内容 |
| --- | --- |
| 报告编号 | E2E-YYYYMMDD-XXX |
| 被测版本 | 后端 `<git commit>` / 前端 `<git commit>` |
| 执行环境 | 开发 / 测试 / 预发（集群：<地址>） |
| 执行人 | |
| 执行时间 | YYYY-MM-DD HH:mm ~ HH:mm |
| 执行命令 | |
| 构建号 / 流水线 | |
| 报告状态 | 通过 / 不通过 / 阻塞 |

## 2. 环境与前置条件

| 组件 | 地址 | 状态 | 备注 |
| --- | --- | --- | --- |
| 网关 gateway-service | :4080 | | |
| 统一认证 iam-service | :4081 | | |
| 配置中心 config-service | :4082 | | |
| 产品中心 product-service | :4083 | | |
| PostgreSQL | :5432 | | 各服务独立库 |
| Redis | :6379 | | 验证码、权限快照、令牌黑名单 |
| Nacos | :8848 | | 注册与配置中心 |
| MinIO | :9000 | | 审批单与附件生成必需 |
| 批量调度平台 | | | 超时扫描触发入口（可选） |

测试参数（系统属性 / 环境变量）：

| 参数 | 取值 | 说明 |
| --- | --- | --- |
| `e2e.gatewayUrl` / `E2E_GATEWAY_URL` | | 网关地址 |
| `e2e.mode` / `E2E_MODE` | gateway / direct | direct 直连服务端口（仅业务链路，网关断言仍走网关） |
| `e2e.admin.username` / `_password` | | 内置超级管理员当前口令 |
| `e2e.initial.password` | `Ydbank@123456` | 附录 D 初始口令 |
| `e2e.changed.password` | | 首登改密后的测试口令 |
| `E2E_REDIS_HOST` / `_PORT` | | 读取图形验证码原文（R-006） |
| `E2E_IAM_JDBC_URL` / `E2E_CONFIG_JDBC_URL` / `E2E_PRODUCT_JDBC_URL` / `E2E_GATEWAY_JDBC_URL` | | 跨库与审计校验；未配置时对应断言跳过 |
| `E2E_JDBC_USERNAME` / `_PASSWORD` | | 只读账号建议 |
| `E2E_TIMEOUT_TRIGGER_URL` | | 触发 `ApprovalTimeoutJob` 的运维入口 |
| `E2E_BATCH_TIMEOUT_MS` | 60000 | 附件生成批次轮询超时 |

## 3. 结果汇总

| # | 验收链路 | 用例类 | 结果 | 耗时 | 失败规则 |
| --- | --- | --- | --- | --- | --- |
| 1 | admin 登录并建立机构、部门、岗位、角色、用户 | `A01OrgBootstrapE2eTest` | | | |
| 2 | 新用户首次登录 → 强制改密 → 重新登录 | `A02FirstLoginPasswordE2eTest` | | | |
| 3 | 按角色授权 → 菜单/按钮显隐 → 越权拦截提示 | `A03RbacVisibilityE2eTest` | | | |
| 4 | 配置产品申报审批流与发行审批流 | `A04ApprovalFlowConfigE2eTest` | | | |
| 5 | 新建产品 → 草稿 → 续写 → 提交申报 → 审批单文件 | `A05ProductDeclareE2eTest` | | | |
| 6 | 三级审批流转 → 拒绝与退回 → 超时扫描 → 重新提交 | `A06ApprovalFlowE2eTest`、`A06TimeoutScanE2eTest` | | | |
| 7 | 申报通过 → 发行补充 → 完整性 → 异步附件 → 发行通过 | `A07IssueAttachmentE2eTest` | | | |
| 8 | 上架 → 可售视图可见 → 只读契约返回要素 | `A08ShelfAndSaleViewE2eTest` | | | |
| 9 | 产品变更 → 审批 → 生效 → 版本与前后值追溯 | `A09ProductChangeE2eTest` | | | |
| 10 | 模块隔离：产品管理员仅可见 PRODUCT 数据 | `A10ModuleIsolationE2eTest` | | | |
| 11 | 全链路审计完整、权限变更即时生效 | `A11AuditAndPermissionEffectE2eTest` | | | |
| — | 跨库隔离（静态 + 运行态） | `CrossDatabaseIsolationE2eTest` | | | |

统计：用例总数 ___，通过 ___，失败 ___，跳过 ___，阻塞 ___。

## 4. 链路明细

> 每条链路记录：断言点 → 规则编号 → 证据（traceId / 关键响应字段）。

### 链路 1 · 组织初始化
- [ ] 角色创建并授权成功（《组织结构》8.4）
- [ ] 机构/部门/岗位/用户创建成功（R-001、R-002、R-003、R-005）
- [ ] 机构代码重复返回 30007；同部门岗位重名返回 30016
- 证据 traceId：
- 备注：

### 链路 2 · 首登强制改密
- [ ] 首登返回 `firstLogin=true`、`restricted=true`，未签发 refreshToken（R-006）
- [ ] 弱口令返回 20008、两次输入不一致返回 20009（《安全与认证》7.2）
- [ ] 改密后重新登录 `firstLogin=false`；旧口令登录返回 20004（R-007）
- 证据：
- 备注：

### 链路 3 · 授权可见性与越权拦截
- [ ] 授权页面出现在登录菜单树，未授权页面不下发（R-010）
- [ ] 权限码集合仅包含已授权按钮权限（R-010）
- [ ] 无权限访问返回 HTTP 403 + 21001 + "配置中心角色管理"（7.5）
- [ ] 不存在接口返回 HTTP 404 + 21002 + "接口不存在"（7.5）
- 证据：
- 备注：

### 链路 4 · 审批流配置
- [ ] 申报流、发行流创建并启用（10.1）
- [ ] 固定三节点「初审/复审/终审」顺序号 1/2/3（R-014）
- [ ] 模板 `moduleCode=PRODUCT`（R-021）
- [ ] 同模块同业务类型第二条启用模板返回 31021（R-015）
- 证据：
- 备注：

### 链路 5 · 申报草稿与提交
- [ ] 草稿创建、`fieldVersion` 快照（R-024）
- [ ] 续写成功（11.4）
- [ ] 提交后 `approvalFileId`、`instanceId` 均生成，状态 `DECLARE_PENDING`（R-017）
- [ ] 文件管理可查到 `PRODUCT_DECLARE_APPROVAL_<productId>`（11.7）
- [ ] 提交后再次保存草稿返回 40014（R-023）
- 证据：
- 备注：

### 链路 6 · 三级审批、拒绝、退回、超时、重新提交
- [ ] 初审通过后当前节点为「复审」（R-016）
- [ ] 复审拒绝 → 实例 `REJECTED`，产品回 `DRAFT`（附录 B.1）
- [ ] 退回后回到「初审」且实例仍 `APPROVING`；历史含 `RETURN`（10.2/10.3）
- [ ] 三级通过后实例 `APPROVED`、产品 `DECLARE_APPROVED`
- [ ] 超时扫描：任务进入超时退回终态，实例不再停留审批中（R-018 / 10.2）
- 证据：
- 备注（是否跳过超时断言及原因）：

### 链路 7 · 发行补充与附件
- [ ] 发行信息保存回显（11.5）
- [ ] 完整性校验 `complete=true`，`totalCount>0`（R-025）
- [ ] 一键生成返回批次并进入终态，非 `FAILED`（R-028）
- [ ] 产品文件出现 `ATTACHMENT` 记录（11.7）
- [ ] 提交发行 → `ISSUE_PENDING` → 三级通过 → `ISSUE_APPROVED`
- 证据：
- 备注：

### 链路 8 · 上架与可售视图
- [ ] 渠道发布、可售机构配置成功（11.8）
- [ ] 上架后 `shelfStatus=ON_SHELF`、`prodStatus=ON_SHELF`（R-033）
- [ ] 可售产品视图按渠道+机构可查到该产品（11.9）
- [ ] 内部只读契约返回 prodCode/prodName/prodTypeCode/currency/execRate（R-036）
- 证据：
- 备注：

### 链路 9 · 产品变更与版本追溯
- [ ] 变更版本创建成功（11.10）
- [ ] 比较视图返回变更前后值（R-030）
- [ ] 提交需确认关键字段影响（R-029）
- [ ] 审批通过后 `changeStatus=EFFECTIVE`、`versionNo>=1`、明细含前后值（R-030/R-031）
- [ ] 产品执行利率已切换到新版本值（11.9）
- 证据：
- 备注：

### 链路 10 · 模块隔离
- [ ] 超管按 `moduleCode=PRODUCT` 查询仅返回 PRODUCT 数据（R-021）
- [ ] 产品管理员访问 PRODUCT 数据：允许时全部为 PRODUCT，否则返回 31001
- [ ] 产品管理员默认查询不出现 PRODUCT 数据（R-021）
- 证据：
- 备注：

### 链路 11 · 审计与权限即时生效
- [ ] 授权后同一令牌 10 秒内生效（R-039）
- [ ] 回收权限后同一令牌 10 秒内失效（R-039）
- [ ] `iam_login_log` 记录每次登录；`iam_audit_log` 记录改密（R-040）
- [ ] `sys_audit_log` 记录角色授权；`gw_access_log` 记录被拦截访问（R-040）
- 证据（SQL 结果条数）：
- 备注：

## 5. 跨库隔离验证

### 5.1 静态校验
- [ ] 各服务 `application.yml` 数据源均为 `${DB_URL}` 外部注入
- [ ] Flyway 目录各自独立：iam / config / product / gateway
- [ ] 迁移 SQL 仅操作本模块表前缀（iam_ / sys_·plt_ / prd_ / gw_）

### 5.2 运行态校验

| 服务 | 连接库 | 本模块表（示例） | 其他模块表检测 | 结论 |
| --- | --- | --- | --- | --- |
| iam-service | | `iam_audit_log` | 未出现 `sys_user`/`prd_product`/`gw_access_log` | |
| config-service | | `sys_user` | 未出现 `iam_audit_log`/`prd_product` | |
| product-service | | `prd_product` | 未出现 `sys_user`/`iam_audit_log` | |
| gateway-service | | `gw_access_log` | 未出现 `prd_product`/`sys_user` | |

结论：各服务仅访问自身数据库（R-036）□ 是 □ 否，说明：

## 6. 缺陷与已知缺口登记

| 编号 | 现象 | 关联规则/条款 | 影响链路 | 严重级别 | 状态 |
| --- | --- | --- | --- | --- | --- |
| D-01 | 审批流模板经 `/config/**` 创建时按服务前缀写入 `X-Module-Code=CONFIG`，产品申报/发行/变更流无法归属 PRODUCT | R-021、10.1 | 4、5、6、7、9 | 高 | 待确认 |
| D-02 | 产品中心接口的权限资源依赖配置中心启动扫描，跨服务注册链路未闭环时非超管访问返回 404 | 9.2、7.5 | 3、8、10 | 高 | 待确认 |
| D-03 | 超时扫描仅由 `@Scheduled` 触发，无对外/运维触发契约 | R-018、10.2 | 6（超时） | 中 | 待确认 |
| D-04 | 首登受限令牌在网关侧未拦截非改密接口 | R-006 | 2 | 中 | 待确认 |
| | | | | | |

## 7. 测试数据与清理

- 命名规则：`E2E<时间戳><序号>…`，机构/部门/岗位/角色/用户/产品编码均带该前缀，按运行号全局唯一，不修改初始化数据。
- 审批流模板：每个业务类型仅一条启用模板（R-015），用例以"新建并启用"方式覆盖同类型旧模板状态。
- 审计数据：`iam_login_log`、`iam_audit_log`、`sys_audit_log`、`prd_audit_log`、`gw_access_log` 按只增不改不删保留（R-040），**不清理**。
- 业务数据清理（可选，需 DBA 审批）：
  - 产品库：按 `prod_code like 'E2E%'` 定位产品及其版本/文件/批次后按外键顺序删除；
  - 配置库：按 `role_code`/`dept_code`/`position_code`/`org_code`/`username like '%e2e%'` 清理；
  - 认证库：`iam_session`、`iam_login_log` 按用户名清理（审计日志保留）。
- 本次是否执行清理：□ 是（SQL 清单见附录）□ 否（保留现场）

## 8. 结论

- 总体结论：□ 通过 □ 有条件通过 □ 不通过
- 阻断项：
- 建议与后续动作：
- 签署：测试 ______ 开发 ______ 产品 ______ 日期 ______
