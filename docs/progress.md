# 开发进度

## 已完成

- 后端工程骨架（2026-12-28）
  - 父工程 `ydbank-parent`：统一 JDK 21 / Spring Boot 3.2.5 / Spring Cloud 2023.0.1 / Spring Cloud Alibaba 2023.0.1.0 / MyBatis-Plus 3.5.9 / PostgreSQL 42.7.3 / Lettuce 6.3.2 / MinIO 8.5.10 / Flyway 10.17.3 / XXL-Job 2.4.1 / jjwt 0.12.6 / Lombok 1.18.32 / MapStruct 1.5.5.Final。
  - 八个服务空壳：gateway(4080)、iam(4081)、config(4082)、product(4083)、deposit(4084)、marketing(4085)、report(4086)、batch(4087)，各含启动类、application.yml（独立库 + Flyway 目录）、bootstrap.yml（Nacos 注册与配置）。
  - `iam-core` 公共模块：Result、ErrorCode、BizException、BaseEntity、ModuleContext、SnowflakeIdGenerator、GlobalExceptionHandler、@AuditLog、TraceIdUtil、DataScopeInterceptor、IdempotentUtil。
  - 全量 `mvn clean compile`（JDK 21）通过。

- 数据库迁移脚本（2026-12-28）
  - config-service `db/migration/config`：V1 组织权限 12 表、V2 平台能力 15 表（全部含 module_code）、V3 审计日志、V4 初始化数据（模块注册、组织、角色岗位、admin/system 首登账号、菜单树、全局字典、各模块参数与 2026 工作日历）。
  - iam-service `db/migration/iam`：V1 登录日志、密码重置记录、会话记录；V2 认证审计日志。
  - gateway-service `db/migration/gateway`：V1 访问日志。
  - product-service `db/migration/product`：V1 产品域 13 表、V2 产品审计日志、V3 初始化数据（两个产品类型、52 项字段定义、4 类附件类型）。
  - 四个服务 `application.yml` 的 Flyway `locations` 同步改为 `db/migration/{config|iam|gateway|product}`，旧 `*-service` 迁移目录已清理。
  - 内置账号初始口令 `Ydbank@123456`，以 BCrypt 存储，均置首登标志。

- gateway-service 实现（2026-12-28）
  - 路由：`application.yml` 显式声明 7 条路由（/iam、/config、/product、/deposit、/marketing、/report、/batch → `lb://` 对应服务），关闭 discovery locator，路径前缀不裁剪，路由元数据携带 `moduleCode`；补充 `spring-cloud-starter-loadbalancer` 依赖。
  - 过滤器链（order 从外到内）：AccessLogFilter(-1000) → TraceIdFilter(-900) → WhiteListFilter(-800) → AuthFilter(-700) → PermissionFilter(-600) → ContextFilter(-500)。
  - 认证：`Authorization: Bearer` 与 `accessToken` 头均支持；JWT 签名/有效期校验 + Redis 黑名单（`ydbank:auth:token:blacklist:{jti}`）。
  - 权限：本地快照装载 Redis 权限资源与角色授权，区分 404（接口不存在）/ 423（接口停用）/ 403（无权限）；超级管理员免校验。
  - 上下文：先移除客户端传入的上下文头，再以 HMAC-SHA256 签发 `X-User-Id`、`X-Role-Code`、`X-Super-Admin`、`X-Module-Scopes`、`X-Module-Code`、`X-Context-Timestamp`、`X-Context-Signature`。
  - 访问日志：`AccessLogFilter` 缓存请求体（4KB 限长）并脱敏后异步写入 `ydbank_gateway.gw_access_log`。
  - 全局异常：`GatewayErrorWebExceptionHandler`（@Order(-2)）统一输出 `Result`，401/403/404/423/429/503 按《全局规约》6.2 语义返回。

- iam-service 登录与令牌管理（2026-12-28）
  - 图形验证码：4 位字母数字（剔除 0/O/1/I 易混淆字符），Redis 键 `ydbank:iam:captcha:{captchaKey}` 5 分钟过期，校验时 `getAndDelete` 比对后立即删除；`GET /iam/captcha` 返回验证码标识与 base64 PNG（data URI）。
  - 登录 `POST /iam/login`：锁定检查 → Feign 取用户 → 验证码校验 → BCrypt 比对 → 首登签发受限令牌 / 非首登签发 accessToken(30min) + refreshToken(7d，Redis 存不透明随机串)；返回用户信息、角色、菜单树、权限码集合、可管理模块范围。超级管理员按 `superAdmin` 属性免验证码，仍走同一接口并完整写日志。
  - 登录失败：Redis 计数 `ydbank:iam:login:fail:{username}`，连续 5 次写 `ydbank:iam:login:lock:{username}` 锁定 15 分钟；成功登录清零。
  - 令牌刷新 `POST /iam/refresh`：`getAndDelete` 一次性消费旧 refreshToken，按配置中心最新授权重签 accessToken 与 refreshToken，并顺延会话过期时间。
  - 登出 `POST /iam/logout`：删除 refreshToken、会话置 LOGOUT，accessToken 写 `ydbank:auth:token:blacklist:{jti}`，TTL 等于剩余有效期（与网关共用键）。
  - 首登改密 `POST /iam/change-password`：原密码 + 新密码 + 确认密码；策略 8-20 位、含大写/小写/数字/符号、不得与用户名相同；以 BCrypt 哈希写回配置中心并清除首登标志，写 `iam_password_reset_log`（FIRST_LOGIN / SELF_CHANGE），当前令牌加入黑名单。
  - 管理员重置 `POST /iam/password/reset`：限超级管理员与系统管理员；只能重置为初始口令并置首登标志；目标为超级管理员时拒绝，须走应急通道。
  - 应急通道 `POST /iam/password/emergency-reset`：仅系统管理员角色调用，目标必须是 `superAdmin` 用户；`log.error` 告警 + `iam_audit_log`（EMERGENCY_RESET）+ `iam_password_reset_log`（EMERGENCY，记录原因）。
  - 日志：每次登录成功/失败写 `ydbank_iam.iam_login_log`（IP、UA、结果、失败原因、traceId）；登录、登出、改密、重置、应急通道写 `iam_audit_log`。
  - JWT：载荷 `userId`、`username`、`roleCode`（主角色）、`superAdmin`、`moduleScopes`、`restricted`、`jti`、`exp`；签名密钥与网关共用 `ydbank.security.jwt.secret`，启动校验不少于 32 字节。
  - 配置新增：`ydbank.security.jwt.*`（secret/三种 TTL）、`ydbank.iam.captcha.*`、`ydbank.iam.login-lock.*`、`ydbank.iam.initial-password`；依赖新增 openfeign、loadbalancer、spring-security-crypto。
  - `ErrorCode` 新增认证段：CAPTCHA_INVALID(20007)、PASSWORD_POLICY_VIOLATION(20008)、PASSWORD_CONFIRM_MISMATCH(20009)、FIRST_LOGIN_REQUIRED(20010)、REFRESH_TOKEN_INVALID(20011)。

- iam ↔ config Feign 契约（2026-12-28）
  - iam-core `com.target.ydbank.iam.core.contract.dto`：`ConfigUserDTO`（含 BCrypt 密码哈希、首登标志、角色、模块范围，禁止对外返回）、`ConfigMenuNodeDTO`、`PasswordResetCommand`、`PasswordUpdateCommand`。
  - config-service `com.target.ydbank.config.feign.ConfigUserFeignApi`：只定义接口、不实现，路径前缀 `/config/internal/user`。
  - iam-service `com.target.ydbank.iam.feign.ConfigUserFeignClient`：`@FeignClient(name = "config-service")`，调用失败统一按系统内部错误处理。

- config-service 机构管理（2026-12-28）
  - 包路径按《服务架构》4.3 分层：`com.target.ydbank.config.org.{controller,service,convert,mapper,entity,dto,enums}`，接口前缀 `/config/org`。
  - 实体 `SysOrg`（sys_org，继承 `BaseEntity` 审计字段）；枚举 `OrgType`（INTERNAL/EXTERNAL）、`OrgStatus`（ENABLED/DISABLED）。
  - `SysOrgMapper`：基础 CRUD（MyBatis-Plus）+ 机构代码计数（不区分状态，实现「停用后不可复用」）+ 下级机构计数 + `WITH RECURSIVE` 子树查询 + 状态条件更新 `casUpdateStatus` + 下级层级路径批量刷新 `updateDescendantPath` + 逻辑删除并留存审计 `logicDeleteById`。
  - `OrgReferenceMapper`：只读统计与列表查询 `sys_dept`、`sys_position`、`sys_user` 对机构的引用。
  - `SysOrgServiceImpl`：新增（代码唯一 + 层级/路径自动计算 + 唯一索引兜底）、修改（`orgCode` 忽略更新，上级调整同步刷新下级层级与层级路径）、停用（其下部门与岗位须先停用）、启用、删除（被部门/用户/产品引用或存在下级机构即拒绝，逻辑删除）、内部树形查询（可按 `rootId` 递归）、外部列表分页、引用关系查询；写操作均经 `IdempotentUtil` 校验幂等键，业务失败释放键位。
  - `SysOrgController`：`POST /config/org`、`PUT /config/org/{orgId}`、`DELETE /config/org/{orgId}`、`POST /config/org/{orgId}/enable`、`POST /config/org/{orgId}/disable`、`GET /config/org/{orgId}`、`GET /config/org/tree`、`GET /config/org/external`、`GET /config/org/{orgId}/references`，全部标注 `@Permission`（权限码 `CONFIG_ORG_*`，所属页面 `CONFIG_ORG_ORG`）。
  - config-service 新增 `MybatisPlusConfig`（Mapper 扫描、乐观锁、分页、审计字段填充）、`RequestContextFilter` + `UserContextHolder`（透传 traceId 并绑定网关 `X-User-Id` 供审计填充）。
  - iam-core 新增通用注解 `@Permission` 与 `PermissionType`，`ErrorCode` 新增 30007~30010（机构代码重复、被引用、下级未停用、上级不合法）；`GlobalExceptionHandler` 改用 `BindException` 覆盖请求体与查询参数校验，并由 `IdempotentUtil` 承担幂等键缺失提示。
  - 单元测试 `SysOrgServiceImplTest`（15 例，Mockito）：覆盖 R-001 代码重复、停用后不可复用、外部机构平铺、层级路径计算、修改忽略机构代码；R-004 部门/用户/下级机构引用拒绝删除、无引用逻辑删除、部门或岗位未停用拒绝停用、CAS 条件更新与并发冲突。

- config-service 部门与岗位管理（2026-12-28）
  - 部门：`SysDept`（sys_dept）、`SysDeptMapper`（编码唯一、机构+名称联合唯一 R-002、岗位/用户引用计数、CAS 状态更新、逻辑删除留存审计）、`SysDeptConvert`、`SysDeptService(Impl)`、`SysDeptController`。
  - 部门接口（`/config/org/dept`）：新增、修改、删除、启用、停用、详情、按机构筛选分页；权限码 `CONFIG_ORG_DEPT_*`，所属页面 `CONFIG_ORG_DEPT`。
  - 部门约束：仅内部机构可建部门；同机构下部门名称唯一（R-002）；被岗位或用户引用拒绝删除（R-004）；删除为逻辑删除；部门调整所属机构时同步刷新其下岗位的 `org_id`。
  - 岗位：`SysPosition`（sys_position）、`SysPositionMapper`（编码唯一、部门+名称联合唯一 R-003、用户引用计数、角色存在校验与名称批量回显、CAS 状态更新、逻辑删除留存审计）、`SysPositionConvert`、`SysPositionService(Impl)`、`SysPositionController`。
  - 岗位接口（`/config/org/position`）：新增、修改、删除、启用、停用、详情、按机构与部门组合筛选分页；权限码 `CONFIG_ORG_POSITION_*`，所属页面 `CONFIG_ORG_POSITION`。
  - 岗位约束：必须绑定已存在的岗位角色；同部门下岗位名称唯一（R-003）；被用户引用拒绝删除（R-004）；所属机构由所属部门带出，忽略请求传入值。
  - 列表回显：部门列表批量回填机构名称；岗位列表批量回填机构、部门与角色名称（`SysRoleOptionVO`），避免逐行查询。
  - iam-core `ErrorCode` 新增 30011~30017：部门编码重复、部门名称重复、非内部机构建部门、部门被引用、岗位编码重复、岗位名称重复、岗位被引用。
  - 单元测试：`SysDeptServiceImplTest`（11 例，覆盖 R-002 跨机构同名允许/同机构同名拒绝/改名撞名、仅内部机构建部门、编码唯一、机构变更级联岗位、R-004 岗位与用户引用拒绝删除/无引用逻辑删除/CAS 停用与冲突）；`SysPositionServiceImplTest`（10 例，覆盖 R-003 跨部门同名允许/同部门同名拒绝、编码唯一、角色校验、机构由部门带出、R-004 用户引用拒绝删除/逻辑删除/CAS 停用与冲突）。

- config-service 角色管理（2026-12-28）
  - 实体：`SysRole`（sys_role）、`SysRoleMenu`（sys_role_menu）、`SysRolePermission`（sys_role_permission）、`SysRoleModule`（sys_role_module）。
  - Mapper：`SysRoleMapper`（编码唯一、岗位/用户/附加角色引用计数、菜单与权限码与模块存在性校验、角色下拉、用户角色与权限码并集查询、CAS 状态更新、逻辑删除）、`SysRoleMenuMapper`/`SysRolePermissionMapper`/`SysRoleModuleMapper`（授权查询与整体替换）、`SysPermissionMapper`（权限资源只读，按页面分组）。
  - 接口（`/config/org/role`）：新增、修改、删除、启用、停用、授权（`PUT /{roleId}/grant`）、详情（含三部分授权）、分页列表、权限码分组清单（`GET /permission-options`）；权限码 `CONFIG_ORG_ROLE_*`，所属页面 `CONFIG_ORG_ROLE`。
  - 约束：超级管理员角色按 `super_admin_flag` 判定，不可编辑、不可停用、不可删除、不可授权；角色编码创建后不可修改（请求值忽略）；角色被岗位/用户/附加角色引用时拒绝删除（R-004 外推）；授权以权限码为原子单位并去重（R-010），页面可见按菜单 ID、模块范围按 module_code 整体替换。
  - 授权变更（授权、启停、删除）统一经 `PermissionCachePublisher`：写入/删除 `ydbank:auth:permission:role` Hash（field=roleCode，value=权限码 JSON 数组），`INCR` 递增 `ydbank:auth:permission:version`，并向 `ydbank:auth:permission:channel` 发布新版本号（R-039，与 gateway `GatewayCacheKeys` 对齐）；角色停用即移除缓存字段，关联用户立即失去该角色权限。
  - `SysUserPermissionService`：岗位角色 ∪ 附加角色，仅启用中的角色参与并集，跨角色权限码去重（R-009、R-010）。
  - 收尾上一轮遗留：岗位对 `sys_role` 的校验与角色名回显从 `SysPositionMapper` 迁至角色域 `SysRoleMapper`（`countById`、`selectRoleOptions`），岗位服务与测试同步调整。
  - iam-core `ErrorCode` 新增 30018~30022：角色编码重复、超级管理员角色受保护、角色被引用、权限资源不存在、模块不存在。
  - 单元测试：`SysRoleServiceImplTest`（10 例，覆盖 R-010 权限码去重、R-039 授权/启停/删除的缓存刷新与版本递增、超级管理员保护、角色编码不可改、被引用拒绝删除、详情返回三部分授权）；`SysUserPermissionServiceImplTest`（4 例，覆盖 R-009 并集、停用角色失效、无角色空集、用户不存在）；`PermissionCachePublisherTest`（2 例，覆盖 R-039 版本号递增与频道发布、角色缓存字段写入与移除）。config-service 测试合计 52 例。

- config-service 用户管理（2026-12-28）
  - 实体：`SysUser`（sys_user，含四要素、首登标志、审批资格开关、超级管理员标志）、`SysUserRole`（sys_user_role）。
  - Mapper：`SysUserMapper`（用户名唯一、密码与首登标志更新、仅更新哈希、清除首登标志、CAS 状态更新、在途审批任务统计）、`SysUserRoleMapper`（附加角色查询与整体替换）、`SysMenuMapper`（按角色查询启用可见菜单，供登录菜单树）。
  - 接口（`/config/org/user`）：新增、修改、启用、停用、重置密码、详情、分页列表、离岗交接检查（`GET /{userId}/pending-approvals`）；权限码 `CONFIG_ORG_USER_*`，所属页面 `CONFIG_ORG_USER`。
  - R-005：超级管理员按 `super_admin_flag` 可跨机构新增；非超管须具备系统管理员角色，服务端将机构与部门强制锁定为操作人所属，岗位须与锁定部门一致，否则返回四要素不匹配。
  - R-007：初始口令由 `ydbank.config.initial-password` 下发，BCrypt 加密存储并置首登标志；用户视图不含密码字段；`updatePassword` 仅写哈希不动首登标志。
  - R-008：停用前统计 `plt_approval_task` 中该审批人在途（PENDING）任务，大于 0 即拒绝停用，并返回 30023。
  - 四要素：机构存在、部门属于机构、岗位属于部门，岗位角色由岗位自动带出；附加角色整体替换并要求角色存在。
  - Feign 契约实现：`ConfigUserInternalController` 实现 `ConfigUserFeignApi`（`/config/internal/user`），覆盖按用户名查询、清除首登、重置密码、更新密码哈希、菜单树、权限码、模块范围；菜单树按「模块 → 菜单 → 页面」组装，角色编码岗位角色在前，权限码走 R-009 并集。
  - `SysUserPermissionService` 新增 `resolveActiveRoleIds`，权限并集、角色编码、菜单树与模块范围共用同一套「岗位角色 ∪ 附加角色，仅启用角色生效」逻辑。
  - 依赖与配置：config-service 增加 `spring-security-crypto`（BCrypt）与 `ydbank.config.initial-password` 配置项。
  - iam-core `ErrorCode` 新增 30023~30025：在途审批未交接、用户名重复、机构部门岗位不匹配。
  - 单元测试：`SysUserServiceImplTest`（14 例，覆盖 R-005 超管跨机构/非超管机构部门锁定/非系统管理员拒绝/缺少操作人拒绝、R-007 初始口令 BCrypt 与首登标志、R-008 在途审批拒绝停用与 CAS 停用、用户名重复、附加角色校验与写入）；`SysUserContractServiceImplTest`（9 例，覆盖登录要素组装、角色编码顺序、密码哈希更新与重置、菜单树、权限并集、模块范围）。config-service 测试合计 75 例。

- config-service 菜单管理（2026-12-28）
  - 实体：`SysMenu`（sys_menu，含 module_code / parent_id / menu_code / menu_type / visible / build_status / sort_no / status）；枚举 `MenuType`、`MenuBuildStatus`。
  - 接口（`/config/menu`）：新增、修改、批量排序、显示隐藏、删除、按模块查看菜单树；权限码 `CONFIG_MENU_*`，所属页面 `CONFIG_PERM_MENU`（与 V4 菜单编码一致）。
  - R-011：新增子菜单归属模块继承上级菜单，请求模块不一致即拒绝；修改时模块不可改；上级菜单须同模块且不可为自身或下级（逐级回溯校验）。
  - 删除校验：存在下级菜单返回 30030；被 `sys_role_menu` 或 `sys_permission.menu_id` 引用返回 30027（须先解除引用）；删除为逻辑删除。
  - 建设状态：未启用功能的菜单可保留注册并标记 `BUILDING`，菜单树查询不过滤建设中菜单。
  - 单元测试：`SysMenuServiceImplTest`（15 例，覆盖 R-011 模块继承/跨模块拒绝/自我上级、编码重复、删除引用校验、显示隐藏、排序、菜单树组装与过滤）。
- config-service 权限管理（2026-12-28）
  - 实体：`SysPermission`（sys_permission，含 module_code / menu_id / perm_code / perm_name / perm_type / group_name / status）；`@Permission` 注解与 `PermissionType` 位于 iam-core。
  - `PermissionScanner`：服务启动（`ApplicationRunner`）扫描 `RequestMappingHandlerMapping` 中标注 `@Permission` 的 Controller 方法，未登记的权限码写入 sys_permission；模块取所属页面编码首段，所属页面按 page 解析菜单 ID，解析不到则保持未归类（menu_id 空、group_name 空），符合「新增接口注册为未分组待归类」。
  - R-012：权限码与权限类型由代码定义，编辑接口只接受名称、分组与备注；扫描不覆盖已登记记录（避免覆盖管理员维护的名称与分组）；重复权限码只注册一次并按唯一索引兜底。
  - R-013：停用/启用走条件更新，成功后调用 `PermissionCachePublisher.bumpVersion()` 递增 `ydbank:auth:permission:version` 并向 `ydbank:auth:permission:channel` 发布新版本号；网关按版本号重载快照后对该权限码返回 423。
  - 接口（`/config/permission`）：分页查询、编辑名称与分组、启用、停用、查看引用角色；权限码 `CONFIG_PERM_*`，所属页面 `CONFIG_PERM_PERMISSION`；不提供手工新增接口。
  - 配置：`ydbank.permission.scan-enabled`（默认 true）可关闭扫描；扫描异常只记录日志，不阻断服务启动。
  - 单元测试：`SysPermissionServiceImplTest`（7 例，覆盖 R-012 只改名称分组、R-013 停用/启用条件更新与版本号递增发布、幂等、冲突、引用角色）、`PermissionScannerTest`（4 例，覆盖新权限注册、已登记不覆盖、重复定义只注册一次、开关关闭）。
  - 测试合计：config-service 101 例。
- [待确认] 菜单编码允许修改（说明书仅规定权限码不可改），修改时校验全局唯一；模块编码按 R-011 一律不可改。
- [待确认] 权限的所属页面通过注解 `page` 与 `sys_menu.menu_code` 对齐，页面未建时权限保持未归类，待菜单建立后可人工在权限管理中归类。

- config-service 字典/参数/工作日（2026-12-28）
  - 实体：`PltDictType`、`PltDictItem`、`PltParam`、`PltCalendar`（均为 plt_ 前缀，含 module_code）。
  - 模块隔离：`MybatisPlusConfig` 注册 iam-core 的 `DataScopeInterceptor`，对 plt_ 表自动追加 module_code 条件；`RequestContextFilter` 从网关头 `X-Module-Code`、`X-Super-Admin` 写入 `ModuleContext` 与 `UserContextHolder`。
  - 显式旁路：`DataScopeInterceptor` 新增 `setBypass/isBypassed/clearBypass/callBypassed`，旁路只在业务层显式开启并自动恢复；模块上下文缺失仍抛 31000，不以缺失 module_code 放行。
  - `ModuleScope`：统一模块入口，普通用户只能操作当前模块，超管可指定其他模块（`inModule` 切换上下文并恢复）或跨模块查询（`acrossModules` 显式旁路），非超管返回 31001。
  - 字典（`/config/platform/dict`，页面 `CONFIG_PLATFORM_DICT`）：类型查询（本模块 + 全局字典，全局标记 readonly）、类型新增、类型名称与描述修改、字典项查询、字典项新增、字典项名称/排序/备注修改、字典项启停；无删除接口，R-020 字典值不可改、字典项只可停用；全局字典跨模块写入返回 31010，模块字典跨模块写入返回 31001（R-021）。
  - 参数（`/config/platform/param`，页面 `CONFIG_PLATFORM_PARAM`）：清单查询、按参数键读取、参数值修改（`updateValue` 仅写 param_value，带 version 条件与操作人审计，参数键不参与更新）；只读参数返回 31011，布尔/数值/日期类型值非法返回 31012。
  - 工作日（`/config/platform/calendar`，页面 `CONFIG_PLATFORM_CALENDAR`）：年度查询、按年生成（周一至周五工作日、跳过已配置）、批量设置周末、节假调休调整、复制上年配置、工作日判定；`isWorkday` 只读日历表，未配置日期返回 31007，不做星期推导（R-022）。
  - iam-core `ErrorCode` 新增 31008~31013：字典类型/字典项重复、全局字典只读、参数只读、参数值非法、日期重复。
  - 单元测试：`PlatformDictServiceImplTest`（10 例）、`PlatformParamServiceImplTest`（8 例）、`PlatformCalendarServiceImplTest`（8 例）、`DataScopeBypassTest`（5 例，验证旁路显式性与上下文恢复）。config-service 测试合计 132 例。
- [待确认] 平台能力接口依赖网关下发 `X-Module-Code`；本机直连服务调试时需自行带上该请求头，缺失即返回 31000。
- [待确认] 全局字典约定维护在 CONFIG 模块（V4 种子数据一致），业务模块读取走显式旁路并标记只读。

- config-service 文件管理（2026-12-28）
  - MinIO：`MinioConfig` 提供 `MinioClient` 与 `ydbank.minio.*` 连接参数（endpoint/accessKey/secretKey/publicEndpoint/presignedExpirySeconds）；存储桶不写死在配置，按模块参数 `file.storage.bucket` 读取，上传前 `bucketExists/makeBucket` 自动建桶。
  - 实体：`PltFile`（plt_file）、`PltFileVersion`（plt_file_version）、`PltFileBiz`（plt_file_biz），均含 module_code。
  - 接口（`/config/platform/file`，页面 `CONFIG_PLATFORM_FILE`）：上传（multipart）、下载（`StreamingResponseBody` 流式回传，可指定 versionNo）、预览（受 `file.preview.enabled` 控制，返回预签名地址）、删除（逻辑删除、被业务引用拒绝）、归类分档、业务绑定、版本查看、详情、分页、预签名上传、元信息登记、预签名下载。
  - R-031：上传以 `MultipartFile#getInputStream` 流式写入 MinIO，服务不落本地磁盘；单文件大小上限取 plt_param 的 `file.max.size.mb`（按模块），超过返回 31014；对象路径为 `前缀/模块/业务类型/业务ID/文件ID/v版本_文件名`，前缀取 `file.path.prefix`。
  - R-032：相同 fileCode 上传生成新版本，版本号经 `casUpdateVersion`（按 current_version 条件更新）递增，每版独立对象路径且写入 `plt_file_version`，历史版本对象与记录均保留；删除为逻辑删除，版本记录不物理清理。
  - 服务间契约 `ConfigFileFeignApi`（`/config/internal/file`）：元信息查询、预签名上传、元信息登记、预签名下载——服务间不传文件内容，大文件由调用方直传/直取对象存储，避免整包读入内存。
  - 依赖：config-service 引入 `io.minio:minio`（版本由父 POM 管理）。
  - 单元测试：`PlatformFileServiceImplTest`（9 例，覆盖 R-031 桶与路径取参数、超限拒绝、引用不可删、逻辑删除；R-032 版本递增不覆盖、并发版本冲突、直传只登记元信息、预签名地址、预览开关）。config-service 测试合计 141 例。
- [待确认] 文件上传的 multipart 上限（Spring 默认 1MB/10MB）需按部署调整，业务上限仍以 plt_param 为准；未在代码中固化。
- [待确认] 文件分类/分档为自由文本字段 `category`，说明书中未给出固定字典，必要时可接入 `file.category` 字典。

- config-service 审批引擎（2026-12-28）
  - 实体与 Mapper：`PltApprovalFlow`、`PltApprovalNode`、`PltApprovalInstance`、`PltApprovalTask`、`PltApprovalHistory`、`PltApprovalDelegate`（均 plt_ 前缀含 module_code）；状态流转一律 `@Update ... WHERE id = ? AND status = 旧值`（R-034），写操作统一 `IdempotentUtil.check/release` + `Idempotent-Key` 请求头（R-035），模块隔离由 `DataScopeInterceptor` 自动追加条件。
  - 流程模板（`/config/platform/approval/flow`，页面 `CONFIG_PLATFORM_APPROVAL`）：列表、详情与流程预览、新增（后端生成 flow_code 并自动创建固定三节点「初审→复审→终审」）、基础信息修改、节点整体编排、启用、停用、复制、删除。R-014：固定节点名称与相对顺序不可改、可删除、至少保留一个节点，自定义节点编号须 `CUSTOM_` 前缀且只能排在终审之后；R-015：启用前校验同模块同业务类型无其他启用模板，违反返回 31021；启用中的模板不可删除。
  - 审批引擎（`/config/platform/approval/task`，页面 `CONFIG_PLATFORM_APPROVAL_TASK`）：提交、台账手动提交、待我审批分页、我提交分页、抄送我的清单、菜单角标、实例详情、审批历史、通过、拒绝、退回、转办、提醒、终止、超时统计。R-016：提交时把启用节点配置序列化为 JSON 写入 `node_snapshot`，后续流转只读快照；R-017：无启用模板时实例置 `PENDING_SUBMIT`、不生成任务，业务数据照常保存；R-019：同一业务最近实例 `timeout_count >= 2` 时重提自动置 `URGENT`；标题由 `title_prefix` 替换 `${bizTitle}` 后拼接 `title_suffix`，创建即固化。
  - 时限：NORMAL 7/2、IMPORTANT 5/1、URGENT 3/1（前者流程总时限、后者单节点时限），逐日经 `PlatformCalendarService.isWorkday` 推进（R-018）；日历缺失（31007）退化为自然日。
  - 审批人解析：POSITION 通过 `SysUserMapper.selectApproverByPosition`（机构 + 部门 + 岗位，启用且具备审批资格）取在岗人员；SPECIFIED 取指定人；解析为空返回 31024。处理权校验 = 审批人本人 ∪ 有效期内被委托人（`countEffective`）∪ 节点指定代理人，否则 31025。
  - 超时：`ApprovalTimeoutJob` 每日 08:00（`@Scheduled("0 0 8 * * ?")`，`ConfigApplication` 增 `@EnableScheduling`，同时暴露 `scan()` 供调度平台调用）跨模块旁路扫描到期任务，按节点策略执行：REMIND/REMIND_BACK 仅写提醒留痕、ESCALATE 提醒并转办上一节点已通过审批人、BACK_SUBMITTER 任务与实例置超时退回、TERMINATE 实例终止；每次命中递增 `timeout_count`，超时/退回/终止/转办一律写审批历史。
  - 委托（`/config/platform/approval/delegate`）：新增（期限、委托人/被委托人存在性与委托链防环，成环返回 31023）、修改期限与业务类型、撤销（条件更新为 `REVOKED`）、查询（含双方姓名）。
  - 服务间契约 `ConfigApprovalFeignApi`（`/config/internal/approval`）：提交、按业务对象查最近实例、按用户统计在途任务数；契约对象位于 iam-core `contract.dto`（`ApprovalSubmitCommand`、`ApprovalInstanceDTO`），提交人身份由契约入参临时写入用户上下文并在 finally 还原。
  - iam-core `ErrorCode` 新增 31018~31027：模板/节点/任务/委托不存在、启用冲突、节点顺序非法、委托成环、审批人无法解析、无权处理、意见必填。
  - 单元测试：`ApprovalFlowServiceImplTest`（7 例，R-014/R-015）、`ApprovalEngineServiceImplTest`（11 例，R-016~R-019、R-034、R-035、委托代审）、`ApprovalTimeoutServiceImplTest`（5 例，四种超时策略与统计）、`ApprovalDelegateServiceImplTest`（5 例，防环与撤销条件更新）；config-service 测试合计 169 例。
- [待确认] 固定三节点名称以说明书与 DDL 注释为准取「初审/复审/终审」（节点编号 INIT_APPROVE_1 / INIT_APPROVE_2 / INIT_FINAL）。
- [待确认] 紧急程度表中「流程总时限」「单节点时限」两列的阈值含义说明书未明确，当前按「流程总时限 = 实例 deadline、单节点时限 = 任务 deadline」执行，未定义提醒阈值。
- [待确认] 节点超时策略默认值 `REMIND_BACK` 不在 DDL 注释所列策略（REMIND / ESCALATE / BACK_SUBMITTER / TERMINATE）内，当前按「提醒并保持任务待审批」执行。
- [待确认] 退回策略以 V7 的 `back_target_node_code` 承接 `SPECIFIED_NODE`（2026-12-31 起），首节点无上一节点只能为终止流程，不再「首节点退回回提交人」。
- [待确认] 终止流程时任务表无「已终止」状态，在途任务统一置 `RETURNED` 关闭；如需独立状态须新增字典值。

## 文档模板管理按真实业务流重做（2026-12-31）

- 业务流口径：上传文档模板 → 系统自动识别正文占位符 → 配置取数逻辑与必需入参 → 系统解析取数逻辑结果字段 → 建立「结果字段 → 占位符」映射 → 启用。三条规则落地：①取数逻辑入参为生成时必需参数，缺参生成失败并告知入参编码；②占位符未全部覆盖的模板不可启用，生成同样失败；③页面配置的取数逻辑只是默认取值逻辑，开发人员可用代码覆盖，覆盖后以代码逻辑为准。
- 数据库（product-service，`V8__redesign_doc_template_logic.sql`，未改动已执行脚本）
  - 删除 `prd_doc_template.script_params`（自由输入的参数 JSON 属不合理字段）、`prd_doc_placeholder.source_type` 与 `default_value`（占位符只需「结果字段 → 占位符」）。
  - 新增 `prd_doc_template_param`：`param_code` / `value_source`(PRODUCT_FIELD|CONSTANT) / `field_code` / `const_value` / `sort_no`，唯一索引 (template_id, param_code) WHERE del_flag = 0。
- 后端（product-service）
  - 实体/Mapper：新增 `PrdDocTemplateParam`、`PrdDocTemplateParamMapper`（清单查询 + 整体替换失效）；`PrdDocPlaceholderMapper` 新增 `countByTemplate`、`resetMappingByTemplate`；删除 `PlaceholderSourceType`，新增枚举 `DocParamSource`。
  - 契约：`PUT /product/doc-template/{templateId}/logic`（`DocTemplateLogicDTO`：脚本编码 + 必需入参绑定）配置取数逻辑；`PUT /{templateId}/placeholders` 只接收 `placeholderCode` 与 `fieldCode`；`GET /scripts?prodTypeId=` 返回按产品类型解析的结果字段；上传契约去掉取数脚本与脚本参数（先上传、再配置逻辑）；修改契约支持替换模板文件并重新识别占位符。VO 返回 `requiredParams`、`resultFields`、`logicOverridden`、`placeholderCount`、`unmappedCount`，预览/下载返回 `unresolvedPlaceholders`。
  - 取数逻辑解析：`DocTemplateLogic`（脚本 + 入参绑定 + 是否覆盖）、`DocTemplateLogicResolver`。覆盖扩展点为 `DocTemplateLogicOverride`：实现该接口的 Spring Bean 按模板编码注册，启动即校验脚本已注册与入参覆盖齐全，解析时优先于页面配置并记日志；覆盖后的执行仍走 `DocScriptExecutor`（R-029、R-030 不变）。
  - 结果字段解析：`DocDataScript#resolveOutputFields(prodTypeId)`，`ProductIssueElementScript` 按产品类型最新版本字段定义动态解析；`ProductBaseInfoScript` 输出字段与 `ProductFieldSupport.collectBaseValues` 键对齐（原 `prodStatus`/`valueDate`/`maturityDate` 实际不返回，属映射后必然取不到值的缺陷，一并修正）。
  - 生成期校验：`DocTemplateRenderer` 先按绑定取必需入参，缺参抛 40055 并列出入参编码；取数后校验正文占位符全部映射且脚本返回对应字段，否则抛 40056 并列出占位符；替换改为单次扫描填充，避免取值中的 `${}` 被二次替换。`ProductAttachmentGenerateWorker` 无需改动，失败原因原样写入生成明细 `fail_reason`。
  - 启用校验：脚本已注册 → 必需入参已配置完整 → 正文占位符全部映射且结果字段属于当前取数逻辑，任一不满足即拒绝启用（40032 / 40055 / 40031）。脚本或产品类型变更导致结果字段变化时，脚本变更自动重置映射。
  - iam-core `ErrorCode` 新增 40055~40057：缺少必需入参、占位符未覆盖/脚本未返回对应字段、结果字段不属于取数逻辑输出。
- 前端（ydbank-web）
  - `productservice/views/config/doc-template.vue` 重做：列表列为模板/类型/产品类型/取数逻辑（含「代码覆盖」标记）/占位符映射进度/状态/更新时间，操作列全部改为纯图标按钮 + `YdTooltip` 文字提示（配置取数逻辑、占位符映射、修改、启停、预览、下载、删除）。
  - 上传/修改弹窗：去掉手工填写「模板正文」与自由输入「脚本参数」；可生成模板选择 `.txt/.md` 文件后由页面解析正文并即时展示识别到的占位符，固定文件模板只登记文件；修改时可替换模板文件并重新识别占位符。
  - 「取数逻辑配置」弹窗：只能选已注册脚本（下拉未选中显示灰色提示文案），自动带出该逻辑的必需入参并逐项配置取值方式（产品字段 / 固定值），右侧展示系统解析出的结果字段；「结果字段与占位符映射」弹窗：每个占位符从结果字段下拉中选择，未映射项实时提示，全部覆盖后方可启用。
  - 预览改为从产品台账选择真实产品（原来手填产品 ID），未选择产品时返回原始正文并列出占位符。
  - `api/doctemplate.ts` 契约同步；`constant/product.ts` 用 `DOC_PARAM_SOURCE_OPTIONS` 取代 `PLACEHOLDER_SOURCE_OPTIONS`。
- 验证
  - `mvn -o -pl product-service -am test`：129 例通过，其中 `DocTemplateServiceImplTest`（15 例：占位符识别、入参校验、脚本变更重置映射、结果字段校验、启用三条约束、引用保护、替换模板重扫、详情与预览）与新增 `DocTemplateRendererTest`（5 例：缺参、取值为空、占位符未覆盖、正常渲染、代码覆盖生效）。
  - `mvn -o -q -DskipTests compile` 全工程通过；`ydbank-web` `npm run type-check` 通过。
- [待确认] 说明书未定义取数逻辑入参的取值方式，当前按「产品字段（含 `productId` 生成上下文）/ 固定值」实现；若需支持「生成时由调用方直接传入任意参数」需补充契约。
- [待确认] 模板正文解析方式：可生成模板当前要求文本文件（`.txt/.md`）并由前台读取正文随上传提交，后端未引入 doc/docx/pdf 解析；如需支持二进制模板需在后端补充解析组件。
- [待确认] 存量模板数据未做回填：V8 删除 `script_params` 后，历史模板需在页面重新配置取数逻辑与必需入参（当前初始化数据中没有文档模板种子数据）。
- [待确认] 代码覆盖的扩展点取模板编码为键，覆盖逻辑的脚本仍须为已注册脚本（R-029、R-030 治理不变）；若需允许完全自定义取数实现需另行确认治理边界。

- [待确认] 无可用模板时「通知系统管理员」缺少通知渠道（站内信/邮件未定义），当前写审批历史由台账手动提交承接。
- [待确认] 按岗位解析命中多名在岗人员时当前只取首个用户建单，说明书未定义会签/或签规则。
- [待确认] 超时统计「扣除请假日与非工作日」中请假日无数据来源，当前口径为审批超时退回任务数，未扣请假。
- [待确认] 审批历史导出（10.3）未实现，说明书未给出导出格式。

- product-service 产品类型与字段定义管理（2026-12-28）
  - 包路径按《服务架构》4.3 分层：`com.target.ydbank.product.{controller,service,mapper,entity,dto,convert,enums,config,support}`；新增 `MybatisPlusConfig`（Mapper 扫描、乐观锁、分页、审计字段填充）与 `RequestContextFilter` + `UserContextHolder`（透传 traceId 并绑定网关 `X-User-Id`）。
  - 实体：`PrdType`（prd_type，`fieldVersion` 为当前字段定义版本游标）、`PrdFieldDef`（prd_field_def，带 `defVersion`）、`PrdAttachType`（prd_attach_type）；均继承 `BaseEntity`，数据写入 `ydbank_product`。
  - Mapper：`PrdTypeMapper`（编码计数、`casUpdateStatus` 状态条件更新、`casUpdateFieldVersion` 版本游标条件递增）、`PrdFieldDefMapper`（同版本字段编码计数、按版本取字段、版本清单统计）、`PrdAttachTypeMapper`（同类型附件编码计数、`casUpdateStatus`）。
  - 产品类型（`/product/type`）：新增、修改、启用、停用、详情、分页；权限码 `PRODUCT_TYPE_*`。编码全局唯一（含停用类型不可复用）；编码与产品大类创建后不可修改；`FIELD_VERSION` 初始化 1；存款类默认启用，理财类创建即停用且启用接口返回 40005（《产品中心》11.2 第一阶段不启用理财类）。
  - 字段定义（`/product/field-def`）：新增、修改、启用、停用、清单、版本清单、版本快照；权限码 `PRODUCT_FIELD_*`。字段属性含编码、名称、数据类型、阶段（DECLARE/ISSUE）、分组、必填、校验规则、字典来源、联动规则、排序；`dataType=DICT` 必须指定字典来源。
  - 版本模型（R-024）：每次字段变更（新增、修改、启停）以「复制当前版本全部字段 + 应用变更」发布新版本 `defVersion = current + 1`，历史版本整体留存且无 `update` 操作；仅当前版本可改，历史版本修改返回 40008；版本游标 `prd_type.field_version` 以条件更新推进（R-034），未命中即 409 冲突并回滚本次新版本；写操作统一 `IdempotentUtil` + `Idempotent-Key`（R-035）。
  - 字段定义快照契约 `GET /product/field-def/snapshot?prodTypeId=`：返回 `prodTypeCode`、`fieldVersion` 与字段清单，产品创建时固化版本号，此后字段定义变更生成新版本，不影响已创建产品（R-024）。
  - 附件类型（`/product/attach-type`）：新增、修改、启用、停用、清单、详情；权限码 `PRODUCT_ATTACH_TYPE_*`。附件编码同产品类型内唯一，编码与所属产品类型创建后不可修改；`requiredFlag`、`generableFlag` 缺省 0。
  - iam-core `ErrorCode` 新增 40003~40010：产品类型不存在/编码重复/理财类暂不启用、字段定义不存在/编码重复/历史版本只读、附件类型不存在/附件编码重复。
  - 单元测试 24 例：`FieldDefServiceImplTest`（10 例，R-024 新增与修改均生成新版本、旧版本记录不被更新、快照内容与版本号在后续变更后保持稳定、历史版本只读、版本游标并发冲突、编码重复、DICT 缺字典来源、停用生成新版本、版本清单标记当前版本）；`ProdTypeServiceImplTest`（8 例，编码唯一、存款类默认启用、理财类创建即停用与禁止启用、状态条件更新与幂等、编码与大类不可改、乐观锁冲突）；`AttachTypeServiceImplTest`（6 例，类型存在性、同类型编码唯一、默认标志、编码不可改、启停条件更新）。
- [待确认] 说明书菜单树（V4）未定义「产品类型管理 / 字段定义管理 / 附件类型管理」页面，相关接口权限资源以未归类方式注册，待菜单建立后在权限管理中归类。
- [待确认] 产品类型编码与产品大类、字段编码、附件编码均按「创建后不可修改」处理（产品与生成明细分别快照 `prod_type_code`、`field_code`、`attach_code`），说明书未明确规定。
- [待确认] 字段定义版本采用「每版整份留存」模型，版本数随变更增长；如需按行版本 + 变更历史表存储，须新增 Flyway 脚本调整结构。
- [待确认] 权限资源启动扫描器当前仅存在于 config-service，product-service 的 `@Permission` 注解不会被自动登记到 `sys_permission`，需跨服务扫描或由各服务自行上报。

- product-service 产品目录、产品台账与新建产品申报（2026-12-29）
  - 实体与 Mapper：`PrdCatalog`、`PrdProduct`、`PrdProductExt`、`PrdProductChannel`（对应 `prd_product`、`prd_product_ext`、`prd_product_channel`、`prd_catalog`）；`PrdProductMapper` 提供产品代码唯一统计（**不追加 `del_flag`，实现删除不释放 R-023**）、草稿改码排除自身统计、`casUpdateStatus`（申报提交同时落 `declare_submit_time`）；`PrdProductExtMapper` 按产品读要素、按字段更新、产品删除级联逻辑删除；`PrdCatalogMapper` 编码唯一、下级计数与状态条件更新；`PrdProductChannelMapper` 按产品回显渠道。
  - 产品目录（`/product/catalog`，页面 `PRODUCT_CREATE_CATALOG`）：新增、修改、启用、停用、详情、目录树；权限码 `PRODUCT_CATALOG_CREATE/UPDATE/STATUS/QUERY`。目录编码全局唯一且创建后不可修改，上级目录创建后不可调整；层级与层级路径（`/1/2`）按上级目录推导。
  - 产品台账（`/product/ledger`，页面 `PRODUCT_LEDGER`）：分页查询（产品名称、代码、类型、状态、目录、创建人、创建日期区间）、详情、导出 CSV（UTF-8 BOM）；权限码 `PRODUCT_LEDGER_LIST/DETAIL/EXPORT/SUBMIT`。数据范围：非超级管理员仅可见本人归属产品（`owner_user_id`），超级管理员可查看全部；可执行动作 `EDIT/ISSUE_FILL/FILE_MANAGE/SUBMIT_APPROVAL/SHELF/UNSHELF/CHANGE` 随状态计算，**「提交审批」仅 `PENDING_APPROVAL` 且存在启用模板时出现**（11.3）。
  - 新建产品申报（`/product/ledger/draft`、`/{productId}/draft`、`/{productId}/submit`、`/{productId}/manual-submit`，页面 `PRODUCT_CREATE_NEW`）：草稿新增/保存/删除、提交申报审批、台账手动提交；权限码 `PRODUCT_DECLARE_CREATE/UPDATE/DELETE/SUBMIT`。
  - R-023：草稿态可改产品代码（唯一性排除自身），提交后 `updateDraft` 返回 40014，删除为逻辑删除且代码仍占用（唯一统计含已删除记录）；R-024：创建时取 `prd_type.field_version` 固化到产品与扩展要素行（含分组与排序快照），后续字段定义升版不影响已建产品；R-035：新增/保存/删除/提交/手动提交均经 `IdempotentUtil` + `Idempotent-Key`，失败释放键位。
  - 必填与类型校验：仅提交时按快照字段定义（`required_flag=1` 且启用）汇总缺失字段返回 40012；金额利率按 `BigDecimal`、日期按 `LocalDate` 解析，非法值返回 40020；字段编码不在快照范围返回 40013。
  - 审批集成：`ProductApprovalGateway` / `ProductFileGateway` 屏蔽契约细节，Feign 客户端（`ConfigApprovalFeignClient`、`ConfigFileFeignClient`）经 `FeignContextConfig` 透传 `X-User-Id`、`X-Super-Admin`、`X-Module-Code=PRODUCT`（R-037、R-021）。提交时先生成审批单文件（预签名 PUT 直传对象存储后登记元信息，R-031/R-032），再条件更新状态并调用审批提交；审批实例 `PENDING_SUBMIT` 时产品落 `PENDING_APPROVAL`（R-017）。
  - 状态机：`ProductStateMachine` 按附录 B.1 定义合法流转（含申报拒绝→草稿、发行拒绝→发行补充中、无模板→待审批、已上架→变更审批中→已上架），非法流转返回 40001。审批结果回写采用「详情查询自愈」：审批 `REJECTED`→草稿、`APPROVED`→申报通过、`PENDING_SUBMIT`→待审批、`APPROVING`→申报待审，均以 `casUpdateStatus` 推进（R-034）。
  - config-service 契约扩展：`ConfigApprovalFeignApi` 新增 `GET /config/internal/approval/flows/enabled`（按模块与业务类型判断是否存在启用模板）与 `POST /config/internal/approval/instances/{instanceId}/manual-submit`（台账手动提交）；`ApprovalEngineService.hasEnabledFlow` 按 `ModuleScope.inModule` 判定。
  - iam-core `ErrorCode` 新增 40011~40020：产品类型停用、必填字段缺失、字段不在快照、产品不可修改、目录不存在/编码重复、无可用审批模板、审批实例不存在、审批单文件生成失败、字段值非法。
  - 依赖与配置：product-service 新增 `spring-cloud-starter-openfeign`，`ProductApplication` 开启 `@EnableFeignClients`；`RequestContextFilter` 增加 `X-Super-Admin` 解析，`UserContextHolder` 提供 `isSuperAdmin()`。
  - 单元测试 17 例：`ProductServiceImplTest`（12 例，R-024 版本快照与扩展要素快照、R-023 代码占用与提交锁、R-035 幂等、必填校验、有模板进申报待审、无模板落待审批、手动提交模板校验与恢复、审批拒绝回草稿、台账动作计算）；`CatalogServiceImplTest`（5 例，编码唯一、根/子目录层级路径、编码与上级不可改、CAS 停用冲突）。product-service 测试合计 41 例，config-service 169 例通过。
- [待确认] 配置中心审批引擎未定义审批结果回调契约，产品状态回写当前在「产品详情查询」时按最近审批实例自愈同步；如需台账列表实时准确，应由审批中心通过回调或批量同步契约推送（或新增定时任务）。
- [待确认] 审批单文件格式说明书未定义，当前按纯文本生成（产品基础信息 + 申报要素清单），文件类型 `GENERATED`、编码 `PRODUCT_DECLARE_APPROVAL_{productId}`（重提生成新版本）；接入文档模板后应改为模板渲染。
- [待确认] 产品台账数据范围按「非超级管理员仅本人归属产品」实现；说明书仅规定「按角色数据范围过滤」，未定义角色与机构/目录范围规则，需在《菜单权限》落定后调整。
- [待确认] 草稿保存要求产品代码与产品名称非空（主表 `NOT NULL`），其余申报字段允许为空；说明书仅规定「必填校验仅在提交时执行」。
- [待确认] 产品目录为《产品中心》11.12 第二阶段功能，本次仅实现目录维护与选择所需的最小接口（无删除接口，避免已归类产品失去目录）。
- [待确认] 渠道表 `prd_product_channel` 本次仅提供详情回显，渠道发布与上下架动作（11.8）在上下架管理任务中实现，台账动作 `SHELF/UNSHELF/CHANGE` 目前仅作按钮显隐提示。
- [待确认] 字段定义 `validate_rule` 未定义表达式语法：申报提交校验当前仍仅按数据类型与必填清单执行；发行信息完整性已按约定语法解析（见下）。

- product-service 产品发行信息补充（2026-12-29）
  - 实体与 Mapper：`PrdGenBatch`、`PrdGenDetail`（`prd_gen_batch`、`prd_gen_detail`），支持批次进度与逐项生成状态；`PrdProductMapper.casMarkIssueComplete` 条件置位 `issue_complete_flag`（不可逆，R-027）；`PrdGenDetailMapper` 提供批次明细、产品成功附件（按附件编码取最新）与失败明细续生成复位。
  - 校验规则解析：`ValidateRuleParser` 约定 `validate_rule` 为分号分隔键值对，支持 `min`、`max`、`minLength`、`maxLength`、`length`、`regex`、`enum`；语法错误或非法规则值被忽略，不阻断业务填写。
  - 完整性引擎：`IssueCompletenessEngine` 依据启用字段定义的必填标志、数据类型与校验规则判定，返回 `complete`、总数、已满足数与未完成项（`REQUIRED`/`INVALID`/`RULE`），供页面可视化展示（R-025）。
  - 发行信息接口（`/product/issue`，页面 `PRODUCT_CONFIG_ISSUE_INFO`）：`GET /{productId}` 页面数据（分组字段、完整性、附件）、`PUT /{productId}` 分组保存、`GET /{productId}/completeness`、`POST /{productId}/attachments/generate` 单附件生成、`POST /{productId}/attachments/generate-all` 一键生成、`POST /{productId}/attachments/upload` 上传登记、`GET /{productId}/batches/{batchId}` 批次轮询、`POST /{productId}/batches/{batchId}/retry` 续生成、`POST /{productId}/submit` 提交发行审批；权限码 `PRODUCT_ISSUE_DETAIL/SAVE/QUERY/ATTACHMENT_GENERATE/ATTACHMENT_GENERATE_ALL/ATTACHMENT_UPLOAD/BATCH_QUERY/SUBMIT`。
  - 状态与锁定：首次进入或保存发行信息时 `DECLARE_APPROVED → ISSUE_FILLING`（附录 B.1）；保存后即时判定完整性，完整即置位 `issue_complete_flag`，此后申报保存返回 40028（R-027）；提交发行审批要求 `ISSUE_FILLING` 且信息完整、必需附件齐备，通过后 `ISSUE_FILLING → ISSUE_PENDING`，无可用模板时落 `PENDING_APPROVAL`。
  - 附件门禁：仅完整性通过后允许单个生成、一键生成与上传（R-026）；一键生成与续生成提交线程池异步执行并立即返回批次号，页面按批次轮询（R-028）；批次状态按全部成功/部分成功/全部失败收尾，失败明细可复位重跑。
  - 审批集成：`ProductApprovalGateway.getInstance(productId, bizType)` 扩展，发行审批业务类型 `PRODUCT_ISSUE`、审批单文件 `PRODUCT_ISSUE_APPROVAL`；`ProductApprovalSynchronizer` 抽取为独立组件，按申报/发行流程分别自愈状态（发行通过→`ISSUE_APPROVED`、发行拒绝→`ISSUE_FILLING`）；台账手动提交按实例所属流程回到 `DECLARE_PENDING` 或 `ISSUE_PENDING`。
  - 文件网关：`ProductFileGateway` 新增发行审批单生成、附件生成（文件编码 `PRODUCT_ATTACHMENT_{productId}_{attachCode}`，重生成走新版本，R-032）与上传登记（`UPLOADED`）。
  - 单元测试 13 例：`IssueCompletenessEngineTest` 5 例（必填、min/max、regex/enum、类型非法、完整判定）；`IssueInfoServiceImplTest` 8 例（保存置位完整标志、R-026 生成/上传门禁、单附件同步生成、R-028 异步批次与续生成及成功批次拒绝、提交完整性/必需附件校验、提交进入发行待审）；`ProductServiceImplTest` 增补 R-027 锁定用例。product-service 测试合计 57 例通过。
- [待确认] `validate_rule` 语法（分号键值对）为本次约定，说明书未定义；若后续改为 JSON 表达式需同步调整 `ValidateRuleParser` 并迁移已有字段定义。
- [待确认] 附件记录复用 `prd_gen_detail`（上传登记批次类型 `UPLOAD`，成功明细即当前可用附件）；产品文件视图改由 `prd_product_file` 登记簿承载（见下）。

- product-service 文档模板管理与产品文件管理（2026-12-29）
  - 数据库：新增 Flyway `V4__create_doc_template_file_tables.sql`——`prd_doc_template` 增加 `content`（模板正文），新增 `prd_product_file`（产品文件登记簿：产品、文件编码、文件类型、附件编码、来源、文件 ID、版本号、引用标记、版本状态）。
  - 实体与 Mapper：`PrdDocTemplate`、`PrdDocPlaceholder`、`PrdProductFile`；`PrdDocTemplateMapper`（编码唯一、状态条件更新）、`PrdDocPlaceholderMapper`（清单、未映射计数、整体失效）、`PrdProductFileMapper`（最大版本号、归档当前版本、审批引用标记、逻辑删除）；`PrdGenDetailMapper` 增加按文件 ID 逻辑删除。
  - 文档模板接口（`/product/doc-template`，页面 `PRODUCT_CONFIG_DOC_TEMPLATE`）：上传（登记模板文件 + 扫描 `${}` 占位符，初始停用）、修改（编码与类型不可改，传正文即重新扫描并重置映射）、占位符映射（`PUT /{templateId}/placeholders`）、启用、停用、删除（被附件类型引用拒绝）、分页、详情、取数脚本清单（`GET /scripts`）、预览（`GET /{templateId}/preview?productId=`）、下载（返回模板原始正文）；权限码 `PRODUCT_DOC_TEMPLATE_*`。
  - 取数脚本治理（R-029、R-030）：`DocDataScript` 内置脚本接口 + `DocScriptRegistry` 注册表，模板配置只能选择已注册脚本、未注册脚本一律拒绝；`DocScriptExecutor` 统一施加「白名单表（`prd_*` 7 表）+ 仅参数绑定 + 声明参数白名单 + 参数取值禁含 SQL 片段/注释 + 3000ms 超时 + 200 字段行数上限」；每次调用写 `DOC_SCRIPT_AUDIT` 审计日志。内置脚本：产品基础信息、产品发行要素、产品附件清单。
  - 占位符渲染：`DocPlaceholderScanner` 扫描 `${编码}`，`DocTemplateRenderer` 按占位符映射（SCRIPT/FIELD/CONSTANT）替换正文；附件生成执行器在附件类型绑定模板时按模板渲染，未绑定模板退化为发行要素纯文本；占位符未全部映射的模板不可启用，可生成模板须绑定已注册脚本。
  - 产品文件管理接口（`/product/file`，页面 `PRODUCT_CONFIG_FILE`）：分页查询（按文件类型/编码/版本状态，按文件编码可查历史版本）、单附件生成、一键生成全部附件、上传登记、批次查询、批次续生成、删除、重新生成、预览、下载（返回预签名地址）；生成、上传与批次复用发行信息补充的异步批次机制（R-028）；权限码 `PRODUCT_FILE_*`。
  - 版本与引用（R-032）：`ProductFileRegistry` 在申报审批单、发行审批单、附件生成与上传成功时统一登记，同名文件编码将当前版本归档 `HISTORY` 并递增 `version_no`；提交审批时把产品当前文件置 `ref_flag=1`，已引用文件删除返回 40039；重新生成仅支持附件，走单附件生成并返回新版本文件 ID。
  - iam-core `ErrorCode` 新增 40029~40040：文档模板不存在/编码重复/占位符未映射/未绑定脚本、取数脚本未注册/参数非法/超时/禁止自由 SQL、固定文件模板不可生成、产品文件不存在/被审批引用不可删除/不支持重新生成。
  - 单元测试 23 例：`DocTemplateServiceImplTest` 10 例（扫描占位符与初始停用、编码重复、未映射不可启用、未绑定脚本不可启用、启用条件更新、映射标记与缺字段拒绝、被引用不可删除、正文变更重新扫描、常量预览）、`DocScriptExecutorTest` 6 例（R-029 白名单表/超时/参数绑定、R-030 未注册脚本/未声明参数/SQL 片段拒绝）、`ProductFileServiceImplTest` 7 例（R-032 引用不可删、逻辑删除同步明细、审批单不可重生成、附件重生成新版本、数据范围、一键生成委派、预签名预览）。product-service 测试合计 80 例通过。
- [待确认] 模板正文在 `prd_doc_template.content` 冗余一份纯文本用于扫描与渲染，文件本体仍存对象存储；说明书未规定模板正文存储方式，如需统一由文件柜取回正文须扩展文件柜下载契约。
- [待确认] 模板下载与产品文件预览/下载均返回预签名地址或正文文本，未提供服务端流式下载；说明书未规定下载响应形态。
- [待确认] 审批单文件（申报/发行）暂不支持重新生成（重新生成仅开放附件），如审批单需作废重出须补充版本与引用解绑规则。
- [待确认] 产品文件「被审批引用」口径为「提交审批时已存在的全部文件」，未按具体审批实例文件清单精确标记；如需精确到实例，须在审批提交契约中回传文件清单。
- [待确认] 附件类型绑定文档模板后生成失败（模板停用/占位符取数失败）按明细失败记录，批次可续生成；模板停用与附件生成门禁的关系说明书未规定。
- [待确认] 产品附件的纯文本格式仍保留为「未绑定模板」的兜底；如要求全部附件必须绑定模板，应在保存附件类型时强制校验。

- product-service 上下架管理、可售产品视图、产品变更与产品看板（2026-12-29）
  - 数据库：新增 Flyway `V5__create_shelf_sale_change_tables.sql`——`prd_product_sale_org`（可售机构）、`prd_product_shelf_log`（上下架操作记录）、`prd_product_shelf_plan`（定时上下架计划）；`prd_product_version`、`prd_audit_log` 沿用 V1/V2 既有结构，本阶段补齐实体与 Mapper。
  - 实体与 Mapper：`PrdProductVersion`、`PrdAuditLog`、`PrdProductSaleOrg`、`PrdProductShelfLog`、`PrdProductShelfPlan`；`PrdProductMapper` 增 `casUpdateShelf`（产品状态 + 上下架状态双条件，兼容空值）与看板分组统计；`PrdProductChannelMapper` 增已发布渠道计数、渠道发布/下线条件更新、批量渠道查询与渠道反查产品；`PrdProductVersionMapper`（最大版本号、审批中版本、变更状态条件更新）；`PrdProductSaleOrgMapper`（机构清单、上架门禁计数、按机构反查产品）；`PrdAuditLogMapper`（最近操作动态）。
  - 上下架（R-033/R-034/R-035）：`ShelfService` 仅 `ISSUE_APPROVED`/`OFF_SHELF` 可上架，上架前校验「至少一条已发布渠道 + 可售机构非空 + 当日落在发行起止日期内」，分别返回 40041~40044；上架/下架使用 `casUpdateShelf` 双条件更新，冲突返回 40001（409）；下架同时把已发布渠道置 `OFFLINE`，仅改状态不影响存量持有；每次操作写 `prd_product_shelf_log` 与 `prd_audit_log`；写操作统一经 `Idempotent-Key` 幂等。
  - 渠道与机构：`PUT /product/shelf/{productId}/channels` 配置渠道（新增或改名称，不动发布状态）、`POST .../channels/publish|offline` 发布与下线；`GET/PUT /product/shelf/{productId}/sale-orgs` 维护可售机构（整体替换，编码去重）。
  - 定时上下架：`POST /product/shelf/{productId}/plans` 创建计划（动作 SHELF/UNSHELF，计划时间须晚于当前）、`POST /product/shelf/plans/{planId}/cancel` 取消（仅 PENDING）、`POST /product/shelf/plans/execute` 供调度平台触发；到期计划逐条执行并 CAS 回写 EXECUTED/FAILED 与失败原因，单条失败不阻断其余计划。
  - 可售产品视图：`/product/sale` 只读分页与详情，仅返回 `prod_status='ON_SHELF' AND shelf_status='ON_SHELF'`，支持按渠道（已发布）与机构范围过滤，未上架详情返回 40053；对外只读契约 `SaleProductFeignApi`（`/product/internal/sale`，返回 iam-core `SaleProductDTO`）供其他服务消费产品要素（R-036）。
  - 产品变更（11.10）：`/product/change` 发起（仅 ON_SHELF/OFF_SHELF，版本号取最大值加一，`before_value` 快照当前要素）、填写变更项（仅 DRAFT，字段须在快照范围，产品代码/类型编码不可改）、前后值比对、存量影响评估、提交审批与历史查询；关键要素（execRate/termValue/termUnit/minAmount）变更未确认影响返回 40051；提交时须存在启用中的 `PRODUCT_CHANGE` 模板，已上架产品 CAS 流转 `ON_SHELF → CHANGING`，版本 `DRAFT → APPROVING` 并回写审批实例；审批通过后应用 `after_value` 到主表与扩展要素、版本 `EFFECTIVE`、产品回到 `ON_SHELF`，拒绝则版本 `REJECTED` 并回退；已生效版本禁止再次写入（40049）。
  - 强制变更通道：超级管理员发起 `change_type=FORCE`，提交时跳过审批直接应用新值并置 `EFFECTIVE`，写审计并以 error 级日志告警；非超管发起或提交强制变更返回 40052。
  - 产品看板：`GET /product/dashboard/board` 返回产品总数、状态分布、类型分布（编码映射为类型名称）、本期新增（本自然月）、待审批数量（申报待审/发行待审/待审批/变更审批中）、即将到期数量（30 天内到期且未到期）与最近操作动态（`prd_audit_log` 倒序）；非超级管理员仅统计本人产品与本人操作。
  - iam-core `ErrorCode` 新增 40041~40054：上架门禁（非发行通过/无渠道/无机构/发行日期不符）、定时计划不存在/状态冲突、变更不可发起/版本不存在/状态冲突/变更项为空/存量影响未确认/强制变更越权、产品不可售、渠道不存在。
  - 单元测试 36 例：`ShelfServiceImplTest` 12 例（R-033、渠道/机构/日期门禁、R-034 冲突、R-035 幂等、下架渠道下线、定时执行成功/失败、取消冲突、计划时间校验）、`ProductChangeServiceImplTest` 11 例（版本递增、仅发行后可变更、强制通道越权、已生效不可覆盖、快照字段校验、空变更、存量影响确认、提交审批、强制生效、审批通过/拒绝应用）、`SaleProductServiceImplTest` 5 例（渠道为空短路、要素与渠道回显、未上架不可售、内部契约）、`DashboardServiceImplTest` 3 例（本人/超管口径、未认证）、`ProductStateMachineTest` 5 例（上下架与变更流转）。product-service 测试合计 116 例通过。
- [待确认] 说明书未定义可售机构的维护入口与数据来源，当前在上下架管理页提供 `PUT /product/shelf/{productId}/sale-orgs` 整体替换，机构主数据仍由配置中心维护，产品侧只存编码与名称快照。
- [待确认] 说明书未定义定时上下架的执行主体，当前提供 `POST /product/shelf/plans/execute` 由批量调度平台触发，未在服务内启用 `@Scheduled` 轮询。
- [待确认] 强制变更与审批流程的关系：当前按「超管发起即跳过审批、立即生效」处理，`instance_id` 留空；如要求强制变更仍留审批留痕需确认。
- [待确认] 变更生效时点：填了 `effective_date` 时仅把该日期写入版本，新值立即应用；说明书未要求按生效日期延迟应用，如需延迟生效须增加定时生效任务与版本生效状态。
- [待确认] 变更应用字段范围：当前仅应用 `before/after` 差异字段到 `prd_product` 冗余列与 `prd_product_ext`，不联动渠道、机构、附件与审批单文件；如要素变更需联动须补充规则。
- [待确认] 产品变更审批结果仍由查询时自愈同步（`ProductApprovalSynchronizer` → `ProductChangeService.syncApproval`），配置中心未定义审批回调契约。

- 前端工程骨架与基础控件库（2026-12-29）
  - 工程 `ydbank-web`：Vue 3.4 + TypeScript 5.6 + Vite 5 + Pinia 2 + vue-router 4，`@` 别名指向 `src`；`npm run type-check`（vue-tsc）与 `npm run build` 均通过。
  - 目录按《前端架构》5.2：`src/common/{components,api,assets,styles,utils,templates,stores,router,layouts,directives,views}`，以及 `src/{iamservice,configservice,productservice,depositservice,marketingservice,reportservice,batchservice}` 各含 `views/components/api/assets/constant/router/styles/utils`。
  - 基础控件 30 个（下拉框、日期、文本域、多选框、Radio、Checkbox、时间、日期范围、时间范围、文件上传、新增/删除/修改按钮、金额输入框、数字输入框、树形选择器、日历、分页选择器、提示框、确认弹窗、进度条、倒计时、标签、对话框、加载状态、步骤条、Timeline、空状态、滑块、InputTag），统一 `Yd*` 前缀；props/emits 类型集中在 `src/common/components/types.ts` 并经 `@/common/components` 导出，全部使用 `defineProps<T>() + withDefaults`。
  - 金额输入框以字符串承载金额，限幅比较用 BigInt 换算最小单位，不使用 number/float（《技术选型》3.3）。
  - 页面模板：`common/templates/StandardListPage.vue`（查询区 + 操作区 + 表格 + 分页）、`StandardFormPage.vue`（分组表单 + 规则校验 + 暂存 + 提交，暴露 `validate(values)`）。
  - 请求封装 `common/api/http.ts`：code=200 解包 `Result.data`，非 200 抛 `AppError` 并提示；错误码映射 `error-code.ts` 覆盖 1xxxx/2xxxx/3xxxx/4xxxx 常见码与区段兜底；HTTP 401/403/404/423/409/429 按《全局规约》6.2 语义处理，401 清理令牌并跳登录；traceId 取响应体/响应头 `X-Trace-Id` 并附加在错误提示；写操作（post/put/patch/delete）自动注入 `Idempotent-Key`。
  - 服务基础路径 `common/api/service.ts`：`/iam`、`/config`、`/product`、`/deposit`、`/marketing`、`/report`、`/batch` 经网关 4080；Vite 代理把上述前缀转发到 `http://localhost:4080`（`/iam → http://localhost:4080/iam`、`/config → .../config`、`/product → .../product`）。
  - 路由与鉴权：静态路由含登录、首登改密（`iamservice/views/ChangePasswordView.vue`）、403/404/423 提示页、工作台；登录响应 `LoginVO.menus` 经 `common/router/dynamic.ts` 生成动态路由并挂在布局路由 `root` 下；未登录跳登录页，未授权路径由 catch-all 统一跳 `/403` 提示页；`v-permission` 指令按权限码控制按钮显隐，另提供 `hasPermission()`。
  - 状态：`user`（令牌、用户、角色、权限码、模块范围、菜单树，持久化到 localStorage）、`permission`（菜单、路由路径、注册状态）。
  - 登录首登（`firstLogin/restricted`）强制跳转改密页，改密成功后清理会话回登录页。

- 配置中心业务页面（2026-12-29）
  - 菜单视图解析 `common/router/views.ts`：优先按菜单 `component`（相对 `src` 的组件路径）解析，其次按 `routePath` 去掉网关前缀后的相对路径匹配 `src/{module}/views/**`，仍未命中展示「建设中」页。
  - 接口模块 `src/configservice/api/`：`org`、`dept`、`position`、`role`、`user`、`menu`、`permission`、`dict`、`param`、`calendar`，统一经 `configApi`（`/config` 前缀），类型与后端 Controller/DTO 一一对应；`index.ts` 统一出口。模块下拉常量按《附录 D-1》放在 `src/configservice/constant/modules.ts`。
  - 机构管理 `views/org/org.vue`：内部机构树形展示 + 外部机构平铺分页切换，新增（上级机构树选择）、修改（代码/类型不可改）、启停、删除、引用关系查看（部门/用户/产品）。
  - 部门管理 `views/org/dept.vue`：按内部机构筛选、分页列表、增改、启停、删除。
  - 岗位管理 `views/org/position.vue`：机构 + 部门联动筛选，表单内机构/部门级联与岗位角色下拉，增改、启停、删除。
  - 角色管理 `views/org/role.vue` + `components/RoleGrantPanel.vue`：列表与增改删启停；授权面板分「页面可见（模块 → 菜单 → 页面多级树勾选，自动补齐上级菜单）」「接口权限（按页面分组勾选权限码）」「模块范围（勾选模块）」三部分整体提交；超级管理员角色禁止编辑/授权/停用/删除。
  - 用户管理 `views/org/user.vue`：机构/部门联动筛选，表单含岗位联动、附加角色多选、审批资格开关；停用前调用离岗交接检查并提示在途审批任务数；重置密码入口。
  - 菜单管理 `views/perm/menu.vue`：按模块查看菜单树（含路由路径与组件路径），新增顶级/下级、修改、显示隐藏、同级上移下移（批量写入 `sortNo`）、删除。
  - 权限管理 `views/perm/permission.vue`：分页列表、编辑名称/分组、启停（停用后网关返回 423）、引用角色查看；不提供手工新增（R-012）。
  - 字典管理 `views/platform/dict.vue`：字典类型列表与增改，字典项弹窗内增改与启停；只读全局字典禁用编辑入口。
  - 参数管理 `views/platform/param.vue`：按模块查询参数清单，仅可修改参数值，只读参数禁用编辑。
  - 工作日管理 `views/platform/calendar.vue`：年度 + 模块切换，日历视图标注非工作日，日期详情面板与手动调整，工具栏提供按年生成、周末批量设置、复制上一年度。
  - `npm run type-check` 与 `npm run build-only` 均通过。

- 产品中心业务页面（2026-12-29）
  - 接口层 `src/productservice/api/`：`client.ts`（`productApi`，前缀 `/product`）与 `ledger`、`type`、`fielddef`、`attachtype`、`catalog`、`doctemplate`、`productfile`、`issue`、`shelf`、`sale`、`change`、`dashboard` 十二个领域模块，类型与 product-service Controller/DTO 一一对应，`index.ts` 统一出口；平台能力接口另置于 `src/common/api/approval.ts`（审批流/任务/委托）与 `src/common/api/file.ts`（文件柜/预签名/版本），产品页面按 `moduleCode='PRODUCT'` 复用。
  - 常量与展示转换 `src/productservice/constant/product.ts`：产品状态、动作、字段数据类型与阶段、模板类型、占位符来源、批次/变更/发布/上下架状态文案，统一 `productStatusText/productStatusType/labelOf`。
  - 导出与下载 `src/common/utils/download.ts`：统一请求封装只解包 JSON，CSV 导出与文件流下载改用带 Bearer 的 fetch 并触发浏览器保存；预签名地址统一 `openPresigned` 打开。
  - 产品台账 `views/ledger.vue`：名称/代码/类型/状态/目录/创建人/创建日期区间查询与分页；行内按钮按后端返回的 `actions` 动态渲染（续写草稿、发行补充、文件管理、提交审批、上下架、产品变更），每个动作挂对应权限码；台账手动提交、上下架二次确认、详情弹窗（基本信息 + 申报分组字段 + 可售渠道）、CSV 导出。
  - 新建产品 `views/create/new.vue`：选择产品类型后调用字段定义快照接口按 `DECLARE` 阶段字段生成分组表单，步骤条按分组展示填写进度并可跳转；草稿可反复保存（首次创建后转为更新）、提交前执行基础信息与必填字段校验，提交后展示审批实例编号与审批单文件；非草稿状态锁定表单并提示走产品变更。
  - 发行信息补充 `views/config/issue-info.vue`：产品选择（兼容台账跳转 `productId`）、发行分组子表单分次保存、完整性可视化（进度条 + 未完成项清单与重新校验）、附件清单（单个生成/一键生成/续生成）、生成批次轮询进度与明细、可上传类附件预签名直传后登记、提交发行审批。
  - 文档模板管理 `views/config/doc-template.vue`：分页查询、上传（模板编码/名称/类型/产品类型/取数脚本/脚本参数/正文，预签名直传后登记）、修改、占位符扫描与逐项映射（SCRIPT/FIELD/CONSTANT）、启用（未映射禁用）、停用、删除、预览与下载正文。
  - 产品文件管理 `views/config/file.vue`：按产品查询审批单与附件，文件类型/版本状态筛选、单附件与一键生成、批次进度轮询与续生成、上传登记、预览、下载、重新生成、删除（被审批引用禁用）。
  - 上下架管理 `views/shelf/manage.vue`：产品状态与上下架状态概览、上架/下架、定时上下架计划创建与取消、操作记录分页；渠道发布 `views/shelf/channel.vue`：渠道清单、渠道配置整体保存、渠道发布/下线、可售机构整体替换。
  - 可售产品视图 `views/dashboard/sale-view.vue`：只读查询（名称/代码/类型/渠道/机构）与详情；产品看板 `views/dashboard/board.vue`：总数、本期新增、待审批、即将到期指标，状态与类型分布（进度条呈现）与最近操作动态。
  - 审批中心 `views/approval/{flow,task,history,delegate}.vue`：审批流模板列表/详情/增改/启停/复制/删除与节点编排；待审批任务列表（含待审角标、通过/拒绝/退回/转办、实例详情与审批轨迹、终止流程）；我提交的实例列表与审批轨迹、超时统计；审批委托新增/修改/撤销。
  - 公共底座 `views/base/{param,dict,calendar}.vue` 复用配置中心参数、字典、工作日页面并传入 `moduleCode='PRODUCT'`（配置中心页面新增 `moduleCode`/`showModuleSelect` 属性以支持复用）；`views/base/file.vue` 为文件柜页面（查询、上传、下载、预览、版本、归类、删除）。
  - 菜单路由沿用 `common/router/views.ts` 的 `routePath` 去模块段匹配：`/product/ledger` → `productservice/views/ledger.vue`、`/product/create/new` → `views/create/new.vue`、`/product/config/issue-info` → `views/config/issue-info.vue` 等，未建页面（产品模板、产品目录、发行准入、额度、到期、报表、操作审计）继续展示建设中页。
  - `npm run type-check` 与 `npm run build-only` 均通过。

## 当前任务

（无）

## 已冻结契约

- 网关权限缓存 Redis 键（`GatewayCacheKeys`）：`ydbank:auth:permission:version`（版本号）、`ydbank:auth:permission:channel`（发布订阅频道）、`ydbank:auth:permission:api`（Hash：`METHOD 路径模式` → `{permCode,apiName,status,moduleCode}`）、`ydbank:auth:permission:role`（Hash：`roleCode` → 权限码 JSON 数组）、`ydbank:auth:token:blacklist:{jti}`；config-service 须按此结构写入。
- 网关用户上下文签名串：`userId|roleCode|superAdmin|moduleScopes|moduleCode|timestamp`，HMAC-SHA256 小写十六进制，下游用同一密钥重算并校验时间戳有效期（默认 300 秒）。
- 令牌载荷：`userId`、`username`、`roleCode`、`superAdmin`、`moduleScopes`、`jti`、`exp`。
- iam 认证接口（网关 `/iam/**` 路由，不裁剪前缀）：`GET /iam/captcha`、`POST /iam/login`、`POST /iam/refresh`、`POST /iam/logout`、`POST /iam/change-password`、`POST /iam/password/reset`、`POST /iam/password/emergency-reset`。
- iam-service 使用的 Redis 键（`IamCacheKeys`）：`ydbank:iam:captcha:{captchaKey}`、`ydbank:iam:login:fail:{username}`、`ydbank:iam:login:lock:{username}`、`ydbank:iam:refresh:{refreshToken}`、`ydbank:auth:token:blacklist:{jti}`（与网关共用）。
- config-service 用户契约（`ConfigUserFeignApi`，路径前缀 `/config/internal/user`）：`GET /by-username`、`POST /{userId}/clear-first-login`、`POST /{userId}/reset-password`、`PUT /{userId}/password`、`GET /{userId}/menu-tree`、`GET /{userId}/permissions`、`GET /{userId}/module-scopes`；契约对象位于 iam-core `com.target.ydbank.iam.core.contract.dto`。
- product-service 产品配置接口（网关 `/product/**` 路由，不裁剪前缀）：`/product/type`（`POST`、`PUT /{prodTypeId}`、`POST /{prodTypeId}/enable|disable`、`GET /{prodTypeId}`、`GET`）、`/product/field-def`（`POST`、`PUT /{fieldId}`、`POST /{fieldId}/enable|disable`、`GET /list`、`GET /versions`、`GET /snapshot`）、`/product/attach-type`（`POST`、`PUT /{attachTypeId}`、`POST /{attachTypeId}/enable|disable`、`GET /list`、`GET /{attachTypeId}`）；写操作统一经请求头 `Idempotent-Key` 携带幂等键。字段定义快照返回 `prodTypeId`、`prodTypeCode`、`fieldVersion`、`fields`，产品创建须原样固化版本号（R-024）。
- product-service 目录与台账接口：`/product/catalog`（`POST`、`PUT /{catalogId}`、`POST /{catalogId}/enable|disable`、`GET /{catalogId}`、`GET /tree`）、`/product/ledger`（`POST /draft`、`PUT /{productId}/draft`、`DELETE /{productId}`、`POST /{productId}/submit`、`POST /{productId}/manual-submit`、`GET /{productId}`、`GET`、`GET /export`）；写操作统一经 `Idempotent-Key`。台账返回 `actions` 动作清单（`EDIT/ISSUE_FILL/FILE_MANAGE/SUBMIT_APPROVAL/SHELF/UNSHELF/CHANGE`）与最近审批实例信息。
- product-service 发行信息接口：`/product/issue`（`GET /{productId}`、`PUT /{productId}`、`GET /{productId}/completeness`、`POST /{productId}/attachments/generate`、`POST /{productId}/attachments/generate-all`、`POST /{productId}/attachments/upload`、`GET /{productId}/batches/{batchId}`、`POST /{productId}/batches/{batchId}/retry`、`POST /{productId}/submit`）；写操作统一经 `Idempotent-Key`；一键生成与续生成返回批次对象（`id`、`batchNo`、`status`、计数），页面按批次轮询。
- product-service 文档模板与产品文件接口：`/product/doc-template`（`POST`、`PUT /{templateId}`、`PUT /{templateId}/placeholders`、`POST /{templateId}/enable|disable`、`DELETE /{templateId}`、`GET`、`GET /scripts`、`GET /{templateId}`、`GET /{templateId}/preview`、`GET /{templateId}/download`）、`/product/file`（`GET`、`GET /{productId}/catalog`、`POST /{productId}/attachments/generate`、`POST /{productId}/attachments/generate-all`、`POST /{productId}/upload`、`GET /{productId}/batches/{batchId}`、`POST /{productId}/batches/{batchId}/retry`、`DELETE /{productId}/{fileRecordId}`、`POST /{productId}/{fileRecordId}/regenerate`、`GET /{productId}/{fileRecordId}/preview|download`）；写操作统一经 `Idempotent-Key`。
- 配置中心文件契约（`/config/internal/file`）产品侧新增使用 `GET /{fileId}/presign-download`：产品文件预览与下载返回预签名地址，服务间不传输文件内容（R-031）。
- 配置中心审批契约（`/config/internal/approval`）扩展：`GET /flows/enabled?moduleCode&bizType` 返回是否存在启用模板；`POST /instances/{instanceId}/manual-submit` 执行台账手动提交；原有 `POST /submit`、`GET /instances/by-biz`、`GET /tasks/pending-count` 不变。产品申报业务类型固定 `bizType=PRODUCT_DECLARE`、`bizId=产品 ID`；发行审批业务类型固定 `bizType=PRODUCT_ISSUE`；产品变更业务类型固定 `bizType=PRODUCT_CHANGE`、`bizId=变更版本 ID`。
- product-service 上下架、可售视图、变更与看板接口：`/product/shelf`（`POST /{productId}/shelf|unshelf`、`GET /{productId}/status|records|plans|channels|sale-orgs`、`POST /{productId}/plans`、`POST /plans/{planId}/cancel`、`POST /plans/execute`、`PUT /{productId}/channels`、`POST /{productId}/channels/publish|offline`、`PUT /{productId}/sale-orgs`）、`/product/sale`（`GET`、`GET /{productId}`）、`/product/change`（`POST /{productId}`、`PUT /{versionId}/items`、`GET /{versionId}/compare|impact`、`POST /{versionId}/submit`、`GET`、`GET /{versionId}`）、`/product/dashboard`（`GET /board`）；写操作统一经 `Idempotent-Key`。
- 产品可售只读契约（`/product/internal/sale`）：`GET ?channelCode=&orgCode=` 返回 `List<SaleProductDTO>`、`GET /{productId}` 返回 `SaleProductDTO`（iam-core `contract.dto`），仅供服务间消费，禁止经网关对外开放。

- 产品中心字典全局化与申报字段补齐（2026-12-31）
  - config-service `db/migration/config/V5__init_product_global_dict.sql`：在 CONFIG 模块补齐 39 类产品中心全局字典（币种、期限单位/规则、利率方案/类型/调整周期、计息方式/规则/基准、结息方式/周期/入账、提前支取规则、支取方式与手续费规则、自动转存、募集属性、产品性质、风险等级、客户类型、产品标签、销售对象/区域/渠道、募集方式、浮动方式、费用收取方式、到账时间、开放日规则、信息披露等）及 130 余项字典项，`global_flag=1`，业务模块只读引用。
  - product-service `db/migration/product/V6__declare_field_dict_and_complete.sql`：发布字段定义版本 2（`prd_type.field_version` 条件推进至 2，版本 1 原样保留供已创建产品快照）：申报阶段 54 项（≥50）、发行阶段 24 项；币种、期限单位、计息方式、风险等级、募集属性等可枚举要素改为 `DICT` 并绑定全局字典编码；产品名称、产品代码、产品类型、所属目录不再作为步骤条字段，由页面顶部固定输入区承载。
  - 前端新建产品页 `views/create/new.vue`：顶部固定区仅保留产品类型、产品代码、产品名称、所属目录，移除重复的币种与备注；新增 `FIXED_FIELD_CODES` 统一过滤步骤条字段，兼容版本 1 旧草稿快照，保证同一字段在页面中仅出现一次。
  - 前端发行信息补充页 `views/config/issue-info.vue`：`DICT` 字段渲染下拉并按字典类型加载选项，仅展示启用字典项（R-020）。
  - config-service 字典单测补充「业务模块读取全局字典：显式旁路查询并恢复模块上下文」，`PlatformDictServiceImplTest` 11 项全部通过。

- [待确认] 产品中心字典下拉复用 CONFIG 字典查询接口（`/config/platform/dict/items`），后端跨模块读取走 `DataScopeInterceptor.callBypassed` 并标记只读（R-021）；产品角色须被授予 `CONFIG_PLATFORM_DICT_ITEM_QUERY` 方能取得选项，若后续要求产品侧独立只读契约，需补充 Feign 内部接口。
- [待确认] 字段定义版本 2 以「显式发布整版新增」方式落地，未回改版本 1；历史草稿仍按版本 1 快照渲染，页面通过固定字段过滤消除重复录入。

- 审批流配置样例组织与人员补齐（2026-12-31）
  - config-service `db/migration/config/V6__init_approval_org_staff.sql`：在 CONFIG 模块「云盾银行总行（2001）」下新增产品管理部、风险管理部、运营管理部（部门 ID 2102~2104）。
  - 岗位必须绑定岗位角色（8.3），故同步新增 5 个业务角色（2203~2207：产品经理、部门经理、风控审查、风控经理、运营经理）、5 个岗位（2303~2307：产品经理岗、部门经理岗、风控审查岗、风控经理岗、运营经理岗）与 5 个业务用户（2403~2407：张伟、李娜、王强、赵敏、陈晨），用户四要素齐全。
  - 样例用户口令沿用内置初始口令 `Ydbank@123456`（BCrypt），`first_login_flag = 0`（非首登）、`status = 'ENABLED'`、`approval_enabled = 1`，保证审批节点「按岗位解析」经 `SysUserMapper.selectApproverByPosition` 可命中审批人。
  - 沿用 V4 固定小整数 ID 段（部门 21xx、角色 22xx、岗位 23xx、用户 24xx），未改动既有角色与权限分配逻辑。
  - 验证：以 psql 在事务内执行脚本后 ROLLBACK，校验写入 3 部门 / 5 角色 / 5 岗位 / 5 用户，SQL 无错、唯一索引与列类型无冲突。
- [待确认] 新增 5 个样例业务角色未授予任何菜单、权限码与模块范围，样例用户可作为审批人被取数，但登录后无可访问页面；如需其实际登录处理审批任务，须在角色管理页面授予 PRODUCT 审批中心菜单与 `CONFIG_PLATFORM_APPROVAL_*` 权限码（权限资源由启动扫描注册，初始化脚本无法预置关联）。
- [已解决] 审批节点编排页四级联动选项接口已补齐：`GET /config/org/option/orgs|depts|positions|users`（只读、仅启用数据），权限复用 `CONFIG_PLATFORM_APPROVAL_FLOW_QUERY`。

- 审批流模板页面重构与模块归属修复（2026-12-31）
  - 模块归属：`FlowAddDTO`、`FlowUpdateDTO`、`FlowNodeSaveDTO` 新增 `moduleCode`，详情/启停/复制/删除接口新增 `moduleCode` 查询参数；产品中心前端固定携带 `moduleCode=PRODUCT`，后端优先采用显式值并在目标模块上下文中执行读写。
  - 安全约束：`ModuleScope.resolve` 仅当用户 `moduleScopes` 覆盖目标模块（或超级管理员）时采纳显式值；否则回退到网关签发的 `X-Module-Code` 并以 WARN 级结构化日志记录审计（userId、requestedModuleCode、gatewayModuleCode、traceId）。`RequestContextFilter` 新增解析网关签发的 `X-Module-Scopes`。
  - 仅保留指定人模式：`NodeResolverType` 删除 `POSITION`，节点请求 `resolverType` 只接受 `SPECIFIED`，引擎审批人解析仅按指定用户执行；审批人与代理人均通过四级联动选择。
  - 退回指定节点与代理人层级：`plt_approval_node` 新增 `back_target_node_code` 及 `delegate_org_id/delegate_dept_id/delegate_position_id`（Flyway `V7__add_approval_node_back_target.sql`），节点实体/DTO/VO/快照同步补齐；`ApprovalEngineServiceImpl.returnBack` 按目标节点编号跳转并校验目标必须是当前节点之前的节点；代理人四级联动层级随节点持久化，保证编辑回显完整路径。
  - 只读选项接口：新增 `OrgOptionController`（`/config/org/option/**`），按层级返回启用的机构、部门、岗位、用户选项及完整路径，供四级联动与抄送人下拉取数。
  - 前端：`configservice/api/org.ts` 新增 `orgOptionApi`；新增 `UserCascadeSelect` 四级联动组件（实时回显完整路径、代理人下拉排除审批人）；审批流模板页按 UI/UX 重构为「基本信息 + 流程节点卡片」结构，固定三节点可删、至少保留一个，自定义节点仅追加在终审后，保存前全局校验审批人/代理人/退回目标节点，保存后默认启用。
  - 验证：`mvn -pl config-service -am test` 通过，`ydbank-web` `vue-tsc --noEmit` 与 `vite build` 通过。
- [待确认] `OrgOptionController` 复用 `CONFIG_PLATFORM_APPROVAL_FLOW_QUERY` 权限码以减少新增授权；如后续需区分「选项只读」与「模板查询」权限，应拆分为独立权限码并在角色管理重新授权。

- 文档模板管理增删改入口打通（2026-12-31）
  - 定位：菜单 `PRODUCT_CONFIG_DOC_TEMPLATE`（`sys_menu` 3110，ENABLED）、前端页面 `productservice/views/config/doc-template.vue`（上传/修改/删除/映射/启停/预览/下载均已实现）与后端 `DocTemplateController`（含引用保护删除）均已存在；缺的一环是**权限资源**——`sys_permission` 只由 config-service 启动扫描自身 `@Permission` 登记，product-service 的权限码（含 `PRODUCT_DOC_TEMPLATE_*`）从未入库，导致前端 `v-permission` 隐藏上传/修改/删除入口、角色授权界面也无法勾选这些权限码。
  - iam-core 新增权限定义契约对象 `PermissionDefinitionDTO`（权限码、名称、类型、所属页面编码）。
  - config-service 新增内部契约 `ConfigPermissionFeignApi`（`POST /config/internal/permission/register`）与实现 `ConfigPermissionInternalController`；`PermissionScanner` 抽出 `registerDefinitions` 复用登记逻辑，只补缺失权限码，不覆盖已登记名称与分组（R-012）。
  - product-service 新增 `PermissionScanRunner`（`ApplicationRunner` 扫描本服务 `@Permission` 并提交配置中心登记）与 `ConfigPermissionFeignClient`；配置中心暂不可用时只记录错误、不阻断启动，重启服务可补齐。
  - 验证：`PermissionScannerTest` 6 项全部通过（新增 2 项：外部注册只补缺失且重复权限码只登记一次、空清单不写库）；iam-core / config-service / product-service `compile` 通过。
- [待确认] 权限资源注册依赖 product-service 启动时配置中心已可用，说明书未规定服务启动顺序，当前按「注册失败仅告警、重启补齐」处理；如需强一致应由部署编排保证配置中心先启动。

- 产品代码系统生成与产品文件管理页重做（2026-12-31）
  - 需求A（产品代码系统生成）：product-service 新增 Flyway `V7__create_product_code_seq.sql`（`prd_code_seq` 取号表，取号键 = 产品类型缩写 + yyyyMMdd，唯一索引 `uk_prd_code_seq_key`，审计字段与逻辑删除齐全）；新增 `PrdCodeSeqMapper`（`INSERT ... ON CONFLICT ... RETURNING seq_no` 原子取号）与 `ProductCodeGenerator`（独立事务提交取号，规则 `PD + 类型缩写 + yyyyMMdd + 4 位流水`，如 `PDCD202612310001`，类型缩写取类型编码各段首字母）。
  - 创建草稿改由系统取号：`ProductSaveDTO` 移除 `prodCode`（前端不再提交），`ProductFieldSupport.applyBaseValues` 不再以字段值回写 `prod_code`，`ProductServiceImpl#doCreateDraft` 取号并在历史手工编码占用同号时重取（最多 5 次）；草稿删除仍不释放已取流水（R-023）。
  - `PrdProductMapper` 移除仅供草稿改码的 `countByProdCodeExcluding`，保留含逻辑删除记录的 `countByProdCode` 供取号查重。
  - 前端新建产品页 `views/create/new.vue`：产品代码改为只读展示（未保存时提示「保存草稿后由系统生成」），保存草稿后回显服务端生成的代码；`ProductSave` 契约同步移除 `prodCode`。
  - 需求B（产品文件管理重做）：新增 `GET /product/file/{productId}/catalog`（权限复用 `PRODUCT_FILE_LIST`），返回 `ProductFileCatalogVO`：产品信息 + `items`（申报审批单、发行审批单两行 + 产品类型附件清单逐行），每行含 `status`（`NOT_GENERATED`/`GENERATED`/`UPLOADED`）、`versionNo`/`versionCount`、`refFlag`、当前版本 `fileRecordId`/`fileId`/`updateTime`，以及服务端判定的 `canGenerate`/`canUpload`/`canPreview`/`canDownload`/`canRegenerate`/`canDelete` 与 `blockedReason`。
  - 约束保持：附件生成/上传/重新生成仍受 R-026 门禁（`blockedReason` 给出原因），同名文件仍按 R-032 递增版本（`ProductFileRegistry` 未改），被审批引用（`refFlag=1`）不可删除；清单只读取当前版本登记记录，历史版本经既有分页接口按 `fileCode` 查询。
  - 前端 `views/config/file.vue` 重做：页面主体为文件清单（审批单与各类附件一行一个文件，未生成行同样展示），操作列全部改为纯图标按钮并配 `YdTooltip` 文字提示（生成、上传、预览、下载、重新生成、版本记录、删除），上传弹窗按行预置附件编码；一键生成全部附件、批次查询、刷新收敛到工具栏图标；批次明细弹窗与 2 秒轮询、续生成沿用原实现；新增「版本记录」弹窗复用既有文件分页接口。
  - 端到端链路 8 的「只读契约产品代码」断言改为与产品详情比对（产品代码不再由测例指定），其余链路的 `prodCode` 请求字段被服务端忽略。
  - 验证：`mvn -pl product-service -am test` 通过（119 项，含新增 `ProductServiceImplTest#createDraftShouldAllocateUnusedProdCode` 与 `ProductFileServiceImplTest#catalogShould*` 3 项）；`ydbank-web` `vue-tsc --noEmit` 与 `vite build` 通过。
- [待确认] R-023 原文为「产品代码草稿态可改」，本次按需求 A 改为「系统生成、用户只读」：代码自草稿创建即确定且不再允许修改，唯一性、提交后锁定、删除不释放三条约束保持不变；若仍需草稿期换号，应由系统提供「重新取号」动作并明确其对已生成审批单文件的影响。
- [待确认] 文件清单中的「发行审批单」行在产品未进入发行阶段时同样展示为未生成；说明书 11.7 未明确审批单行的展示口径，如需仅在对应阶段出现，可在 `ProductFileServiceImpl#catalog` 按产品状态过滤。

## 待解决问题

- Nacos 配置项（DB_URL / DB_USERNAME / DB_PASSWORD 等）尚未创建。
- Nacos 需下发 `ydbank.gateway.white-list`、`ydbank.security.jwt.secret`（JWT_SECRET，gateway-service 与 iam-service 共用）、`ydbank.security.context.secret`（CONTEXT_SECRET），密钥不足 32 字节时网关与 iam-service 启动即失败。
- 各服务尚未注册 `DataScopeInterceptor`、`SnowflakeIdGenerator`、`IdempotentUtil` 的 Spring Bean。
- [待确认] 权限缓存为空（配置中心尚未发布权限资源）时网关降级放行并告警，说明书未定义该异常态处理方式。
- [待确认] 下游服务校验网关上下文签名的工具尚未提供，建议后续在 `iam-core` 增加对应校验器供各服务复用。
- [待确认] 说明书未规定网关单请求日志的记录体上限与脱敏字段清单，当前按 4KB 截断并脱敏 password/pwd/token/secret 类字段。
- [待确认] 配置中心「操作审计」菜单（CONFIG_AUDIT）说明书未定义，暂按全局审计需要注册。
- [待确认] DEPOSIT / MARKETING / REPORT / BATCH 二级菜单说明书未展开，当前仅注册模块根菜单并标记建设中。
- 工作日历仅按自然周末生成基础数据，法定节假日与调休待工作日管理页面维护。
- [待确认] 首登改密需把新密码哈希写回 `sys_user`，任务清单的 Feign 契约未列出改密方法，已在契约补充 `PUT /{userId}/password`（只传 BCrypt 哈希），待确认。
- [待确认] 首登受限令牌只携带 `restricted=true` 声明；网关当前未校验该声明，也未将 `/iam/change-password` 从权限校验中放行，受限用户在改密前可能访问其他接口，需网关补充拦截。
- [待确认] `/config/internal/**` 内部契约路径当前会命中网关 `/config/**` 路由，外部可直接访问，需网关增加内部路径拦截。
- [待确认] 管理员重置与应急通道未携带幂等键（《全局规约》6.5 要求写操作携带幂等键），前端契约未定义 `idempotentKey`。
- [待确认] 登录失败计数口径：仅「用户不存在、密码错误」计入连续失败，验证码错误只记日志不计数，避免被用于恶意锁定他人账号；说明书未明确该口径。
- [待确认] 登录成功后 `sys_user.last_login_time` 未更新，契约未提供对应方法。
- [待确认] 密码重置后目标用户既有 refreshToken 与会话未强制失效，说明书只规定停用时令牌进黑名单。
- [待确认] 机构「被产品引用」无法在配置中心本地判定：产品库独立且《服务架构》4.4 禁止跨服务直连数据库，需 product-service 提供 Feign 引用查询契约；当前引用关系查询与删除校验对产品引用返回空集合，接入契约后需补齐。
- [待确认] 说明书只规定机构代码创建后不可修改，未规定机构类型可否修改；当前按「类型创建后不可修改」处理（避免树形与部门归属被破坏），如允许变更需补充层级与部门迁移规则。
- [待确认] 写操作幂等键经请求头 `Idempotent-Key` 传递，说明书与前端契约未定义传递方式。
- [待确认] `@Permission` 权限注解已提供，权限资源启动扫描注册器（写入 `sys_permission` 并发布网关缓存）尚未实现。
- [待确认] 说明书仅对机构规定「停用须先停用下级」，部门与岗位停用未规定下级校验；当前部门/岗位停用只做 CAS 状态流转，未校验其下岗位/用户是否停用，如需收紧需确认。
- [待确认] 部门编码与岗位编码说明书未规定创建后不可修改，当前允许修改并在修改时校验全局唯一；如需与机构代码保持一致（不可修改）需确认。
- [待确认] 角色编码说明书未规定创建后不可修改，当前按不可修改处理（网关授权缓存以 roleCode 为 Hash field，改名须迁移缓存），如需允许修改需确认。
- [待确认] 角色被岗位/用户引用时说明书未明确禁止删除，当前按 R-004「被引用组织实体不可删除，仅可停用」处理，返回角色被引用错误码。
- [待确认] 角色授权界面的权限码分组清单由角色域提供（`GET /config/org/role/permission-options`），《菜单权限》9.2 权限管理页面仍未实现，权限资源启动扫描注册器亦未实现，当前 `sys_permission` 无数据。
- [待确认] `SysUserPermissionService`（R-009）已接入 `GET /config/internal/user/{userId}/permissions`；用户管理（8.5）之外的调用方（如网关）仍按快照校验。
- [待确认] 用户停用后「已签发令牌进黑名单」由 iam-service / 网关落地，配置中心只置用户状态，登录链路按状态拒绝签发。
- [待确认] 说明书未规定用户名创建后不可修改，当前允许修改并在修改时校验全局唯一。
- [待确认] 「系统管理岗」判定按角色编码 `SYSTEM_ADMIN`（岗位角色 ∪ 附加角色，仅启用角色生效），说明书未给出判定字段。
- [待确认] 在途审批任务统计 `plt_approval_task` 中 `status='PENDING'` 的记录，跨模块统计；审批域（10）尚未实现，交接动作本身未提供接口。
- [待确认] 说明书未定义前端工程目录名与仓库位置，当前按 monorepo 平级目录 `ydbank-web` 创建。
- [待确认] 菜单表 `component` 字段：实体 `SysMenu`、`SysMenuVO` 与新增/修改 DTO 已含该字段，但 V4 初始化数据未写入；前端已按「`component` 优先、`routePath` 去模块段兜底」解析，需补充初始化数据或约定取值（建议相对 `src` 的组件路径，如 `configservice/views/org/org.vue`）。
- [待确认] 机构、部门、岗位、角色、用户、菜单、权限资源、字典类型、字典项的 VO 均未返回 `version`，而其修改接口以 `@NotNull` 要求乐观锁版本号；前端已在类型中保留可选 `version` 并按返回值原样提交，需后端在 VO 增补 `version` 字段，否则编辑提交将因版本号为空被拒。
- [待确认] 说明书未定义模块清单查询接口（`sys_module`），前端模块下拉与角色授权的「模块范围」选项按《附录 D-1》常量渲染，需后端补充模块查询接口后改为动态加载。
- [待确认] 岗位绑定角色、用户附加角色需要角色下拉数据，说明书未定义角色选项接口，前端复用 `GET /config/org/role`（`status=ENABLED`、`pageSize=200`）获取；角色数量超过 200 时需改为分页搜索或补充选项接口。
- [待确认] 角色授权面板需按模块加载菜单树，`GET /config/menu/tree` 要求 `moduleCode` 必填，前端并行请求全部 7 个模块（共 7 次请求）；如需优化需后端提供全模块菜单树查询。
- [待确认] 生产环境前端静态资源与网关的部署方式（Nginx 反代前缀）未定义，`VITE_GATEWAY_BASE_URL` 暂留空，需随部署方案补充。
- [待确认] 页面级权限码未在菜单数据中体现，动态路由 `meta.permission` 暂无来源，当前仅按菜单树控制页面可见、按权限码控制按钮显隐。
- [待确认] 首登受限令牌在网关侧尚未拦截非改密接口（见既有待确认项），前端已按 `restricted/firstLogin` 强制跳转改密页，但仍可能被绕过。
- [待确认] 产品中心各 VO（`ProductVO`、`FieldDefVO`、`AttachTypeVO`、`ProdTypeVO`、`CatalogVO`、`DocTemplateVO`、`ChangeVersionVO` 等）均未返回 `version`，而 `FieldDefUpdateDTO`、`AttachTypeUpdateDTO`、`ProdTypeUpdateDTO` 以 `@NotNull` 要求乐观锁版本号；前端类型保留可选 `version` 并原样回传，需后端在 VO 增补 `version`。
- [待确认] 说明书菜单树未定义「产品类型」「字段定义」「附件类型」页面，三者接口已具备但前端未建独立页面，仅被新建产品与发行信息补充页消费；如需维护入口须补菜单与权限归类。
- [待确认] 平台文件预签名上传的业务类型取值（产品附件用 `PRODUCT_ATTACHMENT`、文档模板用 `PRODUCT_DOC_TEMPLATE`）说明书未定义，前端按约定字符串传递，需后端确认或提供常量接口。
- [待确认] `ProductFileVO` 未返回批次号与文件大小，产品文件页的批次查询需手工输入批次 ID，列表无法展示文件大小；`DocTemplateVO` 未返回产品类型名称，页面用已加载产品类型清单反查。
- [待确认] 菜单角标接口 `GET /config/platform/approval/task/pending-count` 未声明 `moduleCode` 入参，产品中心待审批角标为当前用户全部模块待审任务数，如需按模块统计须后端补参数。
- [待确认] 产品台账仅返回 `createBy`（userId）而无创建人姓名，查询条件只能按 userId 精确输入，导出亦无姓名；需后端补姓名或提供用户选项接口。
- [待确认] 审批节点编排的审批人只有 ID 字段（机构/部门/岗位/用户），说明书与契约均未提供选择器所需的选项接口，前端暂以手填 ID 方式编排。
- [待确认] 审批中心页面在 `/config/**` 前缀下携带 `moduleCode=PRODUCT`，网关按服务前缀下发 `X-Module-Code=CONFIG`，非超级管理员可能触发模块越权校验，需确认由网关按来源菜单下发模块或该能力仅超管可用。

## 已完成：端到端集成测试（2026-12-29）

- 新增 Maven 模块 `e2e-tests`（父工程已注册），黑盒 HTTP 方式按《附录 E》逐条验证第一阶段链路；依赖仅测试作用域：`spring-boot-starter-test`、`jackson-databind`、`lettuce-core`（读取图形验证码原文）、`postgresql`（跨库与审计只读校验）。
- 测试支撑（`com.target.ydbank.e2e.support`）
  - `E2eConfig`：全部环境参数支持 `-D` 或 `E2E_*` 覆盖；`E2E_MODE=direct` 可直连服务端口（网关断言仍强制走网关）。
  - `E2eApi` / `ApiResponse`：JDK HttpClient 统一调用，自动携带 `Authorization` 与 `Idempotent-Key`（R-035），保留 HTTP 状态、code、msg、traceId 与原始报文。
  - `E2eAssertions`：失败信息统一格式「【验收失败】规则编号 | 步骤 | 预期 | 实际响应」，直接对应说明书条款。
  - `RedisCaptcha`：按 `ydbank:iam:captcha:{captchaKey}` 读取验证码，解决非超管登录 R-006 校验。
  - `SqlProbe`：只读跨库探针（提供 `to_regclass` 表存在性判断与审计计数），仅用于验收与超时夹具。
- 用例（每条验收链路一个独立测试方法）
  - `A01OrgBootstrapE2eTest`：机构/部门/岗位/角色/用户创建 + R-001/R-003 反向断言。
  - `A02FirstLoginPasswordE2eTest`：首登受限令牌 → 弱口令 20008 / 不一致 20009 → 改密 → 旧口令 20004。
  - `A03RbacVisibilityE2eTest`：菜单与按钮按权限码显隐；越权 403+21001、不存在接口 404+21002。
  - `A04ApprovalFlowConfigE2eTest`：申报/发行流固定三节点、启用唯一性（31021）、模板归属 PRODUCT。
  - `A05ProductDeclareE2eTest`：草稿 → 续写 → 提交（审批单文件 + 实例）→ 提交后锁定（40014）。
  - `A06ApprovalFlowE2eTest`：初审通过 → 复审拒绝回草稿 → 重提 → 退回初审 → 三级通过；`A06TimeoutScanE2eTest` 为超时扫描补充用例（需 `E2E_TIMEOUT_TRIGGER_URL`）。
  - `A07IssueAttachmentE2eTest`：发行补充 → 完整性 → 异步批次 → 文件回写 → 发行审批通过。
  - `A08ShelfAndSaleViewE2eTest`：渠道发布/可售机构/上架 → 可售视图 → 内部只读契约要素。
  - `A09ProductChangeE2eTest`：变更 → 比较视图 → 审批 → 生效 → 版本号与前后值追溯。
  - `A10ModuleIsolationE2eTest`：PRODUCT 模块管理员与平台参数的模块隔离。
  - `A11AuditAndPermissionEffectE2eTest`：授权/回收 10 秒内即时生效（R-039）+ 认证/配置/网关审计留痕（R-040）。
  - `CrossDatabaseIsolationE2eTest`：静态校验（Flyway 目录独立、SQL 表前缀不越界、数据源外部注入）+ 运行态校验（各库仅含本模块表、连接库互不相同）。
- 数据隔离：业务编码统一 `E2E<时间戳>…` 前缀，按运行号唯一；审计数据按 R-040 只增不删；审批流同类型以"新建并启用"覆盖，保证 R-015 唯一。
- 报告模板：`docs/e2e/test-report-template.md`（汇总表、逐链路断言清单、跨库验证、缺陷登记、数据清理）。
- 验证：`mvn -o -pl e2e-tests test` 编译通过；当前机器未启动四个服务与 Nacos，12 条链路按 Assumption 跳过并在报告中记录原因，`CrossDatabaseIsolationE2eTest` 静态校验通过。
- [待确认] 端到端环境需同时具备 Nacos（服务发现与配置）、MinIO（审批单/附件生成）、Redis、四个服务库；缺一晚无法跑通链路 5~9。
- [待确认] 审批流模板经 `/config/**` 创建时归属模块为 `CONFIG`，产品中心 `hasEnabledFlow(PRODUCT, …)` 无法命中，导致链路 4~9 的审批实例无法生成；需网关按来源模块下发 `X-Module-Code` 或契约补充 `moduleCode`。
- [待确认] 超时扫描仅有 `@Scheduled` 入口，端到端用例需运维/调度侧提供触发地址（`E2E_TIMEOUT_TRIGGER_URL`）才能验证 R-018。

## 审批流节点退回策略只呈现合法选项（2026-12-31）

- 口径：节点退回策略按节点位置收敛——首节点没有上一节点，「退回上一节点」「退回指定节点」均无目标可退，只保留「终止流程」；其余节点三选一，且「退回指定节点」必须落在其之前的节点。未新增结构变更，沿用 V7 的 `back_target_node_code`，Flyway 仍为 config-service V7（无新脚本）。
- 后端（config-service）
  - `ApprovalFlowServiceImpl#validateApproverAndBackTarget`：首节点退回策略非 `TERMINATE` 一律以 31022 拒绝保存；非首节点 `SPECIFIED_NODE` 仍校验目标必填且必须排在当前节点之前。
  - `ApprovalFlowServiceImpl#createFlow`：新增模板自动生成的固定三节点中，初审（首节点）默认 `TERMINATE`，复审/终审维持 `PREV_NODE`。
  - `ApprovalEngineServiceImpl#returnBack`：先解析退回策略与目标节点、再落状态，非法退回不产生任何状态变更（事务内统一回滚）；`parseBackStrategy` 对空值与非法值直接返回 31022，不再静默按「退回上一节点」处理；`resolveBackTarget` 对首节点退回、当前节点不在快照、指定目标不存在/非前序分别返回 31022 / 31019 明确错误；删除原「首节点退回 → 实例置 `PENDING_SUBMIT` 回提交人」的静默降级分支。
  - 模块内既有 CLI/接口调用方（`POST /config/platform/approval/task/{taskId}/return`）无需改动，错误经 `Result.msg` 原样下发给页面。
- 前端（ydbank-web）
  - `productservice/views/approval/flow.vue`：退回策略选项按节点下标过滤，首节点只呈现「终止流程」并给出卡片提示；新增模板首节点默认 `TERMINATE`；删除节点后新的首节点退回策略回落为「终止流程」并清空退回目标；保存前校验首节点策略、以及「退回目标节点必须是其之前的节点」。
  - `common/api/http.ts` 已统一透出后端 `msg`，非法退回（如 31022）在待审批任务页直接提示明确原因。
- 验证
  - `ApprovalFlowServiceImplTest` 新增 2 例（首节点 `PREV_NODE` 拒绝保存、首节点 `TERMINATE` 可保存），并在新增模板用例断言首节点默认 `TERMINATE`；`ApprovalEngineServiceImplTest` 新增 4 例（首节点退回被拒且任务状态不变、非首节点退回上一节点、指定目标为自身被拒、退回策略非法被拒）；`mvn -o -pl config-service -am test -Dtest=ApprovalFlowServiceImplTest,ApprovalEngineServiceImplTest` 28 例通过。
  - `ydbank-web` `npm run type-check`（`vue-tsc --noEmit`）通过；e2e 夹具 `E2eSupport#createEnabledFlow` 与 `A04ApprovalFlowConfigE2eTest#saveNodes` 首节点同步改为 `TERMINATE`，`mvn -o -pl e2e-tests test-compile` 通过。
- [待确认] 存量数据：本次只做「保存校验 + 运行期拒绝」，未新增 Flyway 数据脚本归一历史数据。已有模板若首节点为 `PREV_NODE`，编辑保存时必须改为终止流程；在途实例（节点快照按 R-016 固化）首节点执行退回会返回 31022，可改走「拒绝」。是否需要新增 V8 数据脚本统一归一，待确认。

## 产品发行信息补充页面重做（2026-12-31）

- 口径：发行阶段字段按《产品中心》11.5 的十个分组整体重设，字段总量 119 项（必填 36 项），全部由产品类型字段定义驱动，页面不写死字段；完整性判定、附件门禁与提交门禁共用同一套字段定义（R-025、R-026、R-028）；未改动并行任务范围内的 `DocTemplateController`、`DocTemplateServiceImpl`、`DocScriptExecutor`、`doc-template.vue`。
- 数据库
  - config-service `db/migration/config/V8__init_product_issue_global_dict.sql`：新增 34 类产品发行阶段全局字典（是否标志、募集失败退款时限、募集期利息处理、认购单位、超额募集处理、利率调整生效方式、费率类型、费用收取时点、费用减免规则、计息天数规则、闰年处理规则、结息日遇非工作日处理、利息入账账户类型、利息精度与舍入规则、计提频率、赎回费用规则、开放时间段、机构额度分配方式、总额度控制方式、额度耗尽处理、客户准入类型、合格投资者要求、年龄限制、可售机构范围、渠道启用顺序、风险揭示方式、投资者适当性匹配规则、回访要求、信息披露频率、资金清算方式、对账频率、差错处理方式、转存规则、到期提醒方式）与 116 项字典项，`global_flag=1`、`module_code='CONFIG'`，产品中心只读引用（R-020、R-021）；沿用 V5 固定 ID 段（类型 4240~4273，字典项 430000+(类型-4200)*100+序号）。
  - product-service `db/migration/product/V9__issue_field_def_full_version.sql`：整版发布字段定义版本 3（`prd_type.field_version` 条件推进 2→3，版本 1、2 原样保留供已创建产品快照，R-024）——申报（DECLARE）54 项由版本 2 原值复制，发行（ISSUE）119 项按十个分组写入，排序号接续申报（560~1730），枚举字段全部 `DICT` 并绑定 V8 全局字典，必填与校验规则写入 `required_flag`/`validate_rule`（沿用分号键值对语法，支持 min/max/minLength/maxLength/length/regex/enum）。
- 后端（product-service）
  - `IssueInfoVO` 新增 `prodTypeName`、`fillable`、`attachmentEnabled`、`missingRequiredAttachments`、`submitEnabled`：页面顶部的产品类型只读展示与「附件是否解锁 / 还差哪些必需附件 / 能否提交」统一由后端判定下发，前端只做显隐与提示。
  - `IssueInfoServiceImpl`：`get` 组装门禁状态并通过 `PrdTypeMapper` 回填产品类型名称；`missingRequiredAttachments` 抽取为公共方法，供附件门禁、提交校验与页面提示共用；`requireFillable`/`isFillable` 明确仅「申报通过」「发行补充中」可写。
  - 门禁保持后端强制：附件单生成、一键生成与上传在完整性未通过时返回 40022（R-026），提交在信息不完整 / 必需附件缺失时返回 40021 / 40023，一键生成与续生成仍为异步批次（R-028），完整性达标即置位 `issue_complete_flag`（R-027）。
- 前端（ydbank-web）
  - `common/components/YdSelect.vue` + `types.ts`：新增 `hideEmptyOption` 属性（展开列表只含真实数据）与未选择时的灰色占位样式；默认行为不变，其他页面不受影响。
  - `productservice/views/config/issue-info.vue` 重做：顶部只读展示产品代码、名称、类型、状态与锁定/版本信息；主体按字段定义渲染十个分组子表单，每组独立「保存本组」并标记未保存修改（分次保存、随时续写）；右侧常驻完整性视图给出完成度、按分组的未完成/校验不通过项（可点击定位字段）与附件/提交门禁状态；附件区在完整性未通过时整体置灰并以 tooltip 与横幅说明原因，通过后自动开放，展示应有附件清单（单个生成、一键生成、上传），生成批次弹窗展示逐项进度并支持续生成；提交按钮仅在发行信息完整且必需附件齐备时可用。列表操作列统一为纯图标按钮 + `YdTooltip` 文字提示。
  - 实时性：页面按字段定义的必填与校验规则做本地即时判定（与后端 `IssueCompletenessEngine` 同语义），输入过程中即提示缺项与不合规项；保存后以后端返回的完整性与门禁状态为准。
- e2e 夹具
  - `e2e-tests/.../E2eSupport#saveIssue` 补齐全部 36 项发行必填字段（含字典编码取值），配合新的必填清单，保证链路 7~9 的完整性校验、附件门禁与发行提交流程按新口径仍可跑通。
- 验证
  - V8 / V9 脚本静态校验：发行字段 119 项、编码与序号无重复、必填 36 项、十个分组计数 13/12/16/14/14/12/10/10/10/8；引用的 57 个字典类型在 V5+V8 中均已定义；V8 字典项 116 项、类型内编码与主键无重复。
  - `mvn -pl product-service -am compile` 编译通过（含新增 VO 字段、`PrdTypeMapper` 注入与单测构造器调整）；`ydbank-web` `npm run type-check`（`vue-tsc --noEmit`）通过。
  - 并行任务正在改造文档模板相关代码，`product-service` 全量测试在首次执行时因对方在途改动（`DocTemplateServiceImplTest` 引用已移除的 `PlaceholderSourceType`）无法完成测试编译，非本次改动引入；待其落地后在本地复跑全量单测。
- [待确认] 发行阶段与申报阶段同名要素（发行起始日/发行结束日、募集属性、执行利率、利率类型、利率调整周期、风险等级、可售渠道、提前支取规则、提前支取计息方式、部分支取次数、自动转存标志、到期处理方式、结息方式、备注、附件说明）因 `prd_field_def` 同版本内 `field_code` 唯一，发行阶段改用独立编码作为「发行阶段复核项」，未实现申报值自动带出；说明书未定义字段联动/继承规则，如需继承须补充规则口径。
- [待确认] 字段定义以「整版新增版本 3」落地，未回改版本 2；若后续发行阶段仍需调整字段，须继续整版发布版本 4。
- [待确认] 字典项合法性当前由页面下拉保证（仅展示启用字典项），后端完整性校验只按必填、数据类型与 `validate_rule` 判定，未跨服务校验取值是否属于对应全局字典；如需服务端强校验字典成员，须补产品→配置中心的只读字典校验契约。
- [待确认] 附件门禁按「实时完整性」判定（而不只看不可逆的 `issue_complete_flag`）：发行补充中若把必填项清空，完整性回落即重新关闭附件与提交门禁；说明书未明确完整后回退是否应继续放行。




## 全局界面规范：列表操作列图标化 + 下拉框空值表现根治（2026-12-31）

- 口径：本条只改前端 `ydbank-web`，未改后端结构、未新增 Flyway 脚本。说明书（`docs/spec/04-frontend.md`）只定义了控件清单与「三类按钮均兼容纯图标形态」，未定义操作列具体形态；按任务要求以「操作列一律纯图标 + 文字提示」落地，控件层新增统一实现，页面不再各自内联 SVG。

- 列表操作列统一为图标按钮
  - 新增 `common/components/YdIconButton.vue` + `common/components/icons.ts`：纯图标 + `YdTooltip` 文字提示 + `aria-label`，固定 `yd-btn--sm is-icon-only`，支持 `type=default|primary|danger`、`disabled`；失效时 `pointer-events: none`，保证悬停仍可看到操作说明；一个语义一个图标（33 个语义：edit/delete/add/list/view/compare/change/toggle/grant/reset/sort-up/sort-down/copy/submit/approve/reject/return/transfer/revoke/trace/link/preview/download/upload/versions/classify/export/publish/offline/schedule/generate/regenerate/settings）。
  - `common/components/types.ts` 新增 `ActionIconName`、`YdIconButtonProps`、`YdIconButtonEmits`，经 `@/common/components` 导出；`common/components/index.ts` 导出 `YdIconButton`。
  - 全站排查范围（凡表格含「操作」列或可编辑清单行的页面，共 22 个文件）：配置中心 `platform/param.vue`、`platform/dict.vue`（字典类型 + 字典项两个表）、`perm/menu.vue`（含排序列）、`perm/permission.vue`、`org/user.vue`、`org/role.vue`、`org/org.vue`、`org/dept.vue`、`org/position.vue`；产品中心 `ledger.vue`（后端下发动作为主，动作码固定映射图标）、`shelf/manage.vue`（定时计划取消）、`shelf/channel.vue`（可售机构 / 渠道配置两个可编辑清单）、`maintain/change.vue`、`dashboard/sale-view.vue`、`config/issue-info.vue`（原本已是图标）、`config/file.vue`（原本已是图标）、`config/doc-template.vue`（原本已是图标）、`base/file.vue`（主清单 + 版本弹窗）、`approval/task.vue`、`approval/flow.vue`（含节点卡片删除）、`approval/delegate.vue`、`approval/history.vue`。`productservice/views/create/new.vue`、`dashboard/board.vue`、`platform/calendar.vue` 无可操作列表，未涉及。

- 下拉框空值表现从控件层根治
  - `common/components/YdSelect.vue`：占位文案不再作为 `<option>` 存在（删除原 `hideEmptyOption` 选项与空值 option），未选择时输入框内叠加灰色占位层（`pointer-events: none`，点击仍直达原生下拉）；展开列表只含 `options` 真实数据；`options` 为空时列表显示不可选的「暂无可选项」空状态行；选项异步到位后重新对齐选中值，避免原生 select 在选项列表变化时自动选中首项破坏未选择状态。
  - `common/components/types.ts`：移除 `YdSelectProps.hideEmptyOption`（改为默认行为），在 `placeholder` 上补充「占位永不进入选项、空数据给空状态」契约说明。
  - 占位选项清理排查：全量检索 `value: ''`、`label: '全部'/'请选择'/'不限'` 与 `hideEmptyOption`，各页面 options 常量（`MODULE_OPTIONS`、各页 `STATUS_OPTIONS`、`PRODUCT_*_OPTIONS` 等）均只含真实业务值，无页面自造占位项；原「说明书写到的 hideEmptyOption」无任何页面使用，已直接改为默认行为，无需逐页改造。
  - 同类下拉形态控件：`YdMultiSelect.vue`、`YdTreeSelect.vue` 的占位文案本就独立于选项列表（列表内已分别有「暂无可选项」「暂无数据」空状态），本次补齐未选择时的灰色占位样式，与 `YdSelect` 视觉一致。业务语义不变：确需「全部 / 不限」作为真实可选项的页面（如审批委托业务类型留空表示全部）仍以真实选项值表达，与占位文案严格区分。

- 验证
  - `ydbank-web` `npm run type-check`（`vue-tsc --noEmit`）通过；`npx vite build` 通过（349 模块，产物含 `YdSelect`、`YdIconButton` 独立 chunk）。
  - 产物静态核对：`YdSelect` chunk 内已无 `<option value="">` 占位项，仅保留「暂无可选项」空状态行与独立的灰色占位层节点。
  - 控件级浏览器实测（临时 `vite` 页面挂载 `YdSelect` 三个场景，验证后已删除页面与进程）：有选项且未选择时输入框内为灰色占位「部门」、`select` 的 options 只有「研发部/运维部」；已选择时正常显示「运维部」；无数据时输入框为灰色「全部」、options 只有禁用的「暂无可选项」。
  - 图标可视化核对（`icons.ts` 33 个语义渲染总览，验证后已清理）：33 个图标均正常渲染、无空白或畸形，形状与语义一致（笔/垃圾桶/上下箭头/对勾/叉/眼睛/时钟/齿轮/盾牌+勾/日历等）。
  - 页面级联调未跑：业务页数据依赖网关与登录态，本轮以「类型检查 + 构建 + 控件级浏览器实测 + 各列表代码排查」自测；各业务列表图标按钮的实际点击链路待运行环境可用后补测。

- [待确认] `docs/spec/04-frontend.md` 仅写「新增/删除/修改按钮兼容纯图标形态」，未定义通用图标操作按钮控件与图标语义表；本次新增 `YdIconButton` 属控件层新增能力，是否回写说明书第 5.1 节控件清单待确认。
- [待确认] 列表操作列改为纯图标后，图标含义依赖悬停提示；若后续需要移动端/触屏可用性（无 hover），是否改为「图标 + 下拉更多」形态，说明书未定义。

## 全局修复：雪花 ID 超出 JS 安全整数导致 ID 被舍入（2026-01-01）

- 口径：雪花 ID 为 64 位长整型，以 JSON 数字回传会在浏览器侧被静默舍入（实测 `2138885619009400834` → `2138885619009400800`，随后审批流 `saveNodes(flowId)` 用错 ID）。本次在**后端统一出口**把 `long` / `Long` 序列化为字符串，全站只保留这一种修法：删除前端审批流页面已用的 `json-bigint` + `transformResponse` 局部方案，改为所有服务、所有接口一致的字符串 ID 契约。未新增或修改任何 Flyway 脚本（当前 config V8 / product V9 为最新已执行脚本）。
- 后端（统一出口，无逐字段注解）
  - 新增 `iam-core/src/main/java/com/target/ydbank/iam/core/LongToStringJacksonConfig.java`：以 `Jackson2ObjectMapperBuilderCustomizer` 注册 `ToStringSerializer`（`Long.class` 与 `Long.TYPE`），不依赖扫描顺序、不写死包路径；各服务启动类均为 `@SpringBootApplication(scanBasePackages = "com.target.ydbank")`，故 gateway-service、iam-service、config-service、product-service 及 deposit / marketing / report / batch 全部生效。
  - 覆盖面：Servlet 栈（`MappingJackson2HttpMessageConverter`）、Reactive 栈（WebFlux `Jackson2JsonEncoder`）、网关自行输出错误体的 `GatewayErrorWriter`（注入的 `ObjectMapper`）同一份定制；`Result.data`、VO/DTO 字段、嵌套集合与 `Map` 值统一字符串化。`GlobalExceptionHandler` 与网关 `GatewayErrorWebExceptionHandler` 的异常响应体因此自动遵守同一规约。
  - `iam-core/pom.xml`：新增 `jackson-databind`（optional，与既有 spring-web / mybatis-plus 依赖风格一致）、`spring-boot-starter-test`（test）。
  - 入参方向未做任何改动：Jackson 默认允许 JSON 字符串反序列化为 `Long` / `long`，请求体字段、路径变量 `/{flowId}`、`@RequestParam`、Feign 请求与响应解析均兼容字符串 ID（已用单测覆盖）。
  - 服务间调用：`iam-service`、`product-service` 的 Feign 客户端未自定义 Encoder/Decoder，Spring Cloud OpenFeign 复用容器内 `HttpMessageConverters`（即上述定制后的 `ObjectMapper`）；下游同样字符串化，双向均可正常读写。
  - 边界（一并字符串化的非 ID 字段）：MyBatis-Plus `Page` 的 `total/size/current/pages` 为 `long` 基本类型，计数类接口（如 `Result<Long> pending-count`、`Result<Long> pending-approvals`）与 `sizeBytes`、`DashboardVO.totalCount/newCount/pendingApprovalCount/expiringCount`、`NameCountVO.total`、`TimeoutStatVO.total` 等 `Long` 字段同样输出字符串。
- 前端（`ydbank-web`，ID 一律 string，禁止数值转换）
  - 局部修法下线：`common/api/approval.ts` 删除 `json-bigint` 与 `BIGINT_CONFIG`（含 15 处 `transformResponse` 传递），`package.json` 移除 `json-bigint`、`@types/json-bigint`；审批流 ID 直接使用后端返回的字符串，杜绝「一个页面用 bigint、其它页面用原生 JSON」两种修法并存。
  - 契约类型：`common/api/types.ts`（`UserInfo.userId/orgId/deptId/positionId`、`MenuNode.id`、`PageResult` 计数）、`common/api/file.ts`（`FileVO`/`FileVersionVO` 的 `id`、`sizeBytes`）、`common/api/approval.ts`（`TimeoutStatVO.total`、`pendingCount` 返回 string）、`configservice/api/**` 与 `productservice/api/**` 全部 ID 字段与 ID 入参改为 `string`；后端 `Result<Long>` 的新增类接口前端泛型改为 `string`。
  - 转换排查：删除 ID 的 `Number(...)` / `parseInt(...)` / 一元正号 / 无意义的 `String(id)`，URL 一律模板字符串直拼（`/flow/${flowId}/nodes`）；ID 不再参与算术、不与数字字面量 `===`、不再作 `Record<number,...>` / `Map<number,...>` 键（`RoleGrantPanel` 的 `-1` 数字哨兵改为 `id: null` 的分组行联合类型）；路由参数 `route.query.productId` 直接按字符串接收。
  - 数值控件纠偏：`approval/task.vue`（转办目标用户）、`approval/delegate.vue`（被委托人）、`config/file.vue`（批次 ID）三处原用 `YdNumberInput` 手填 ID，会经 `Number()` 截断雪花 ID，统一改为文本框（`class="yd-control"`）按字符串提交。
  - 分页：`YdPaginationProps.total`、`StandardListPageProps.total` 支持 `number | string` 并在控件内部 `Number()` 归一；各列表页 `total` 改为 `ref<string>('0')`；看板占比把 `NameCountVO.total`（字符串）显式转数字求和，避免 `0 + "12"` 的字符串拼接错误。
- 验证（实测结果）
  - 新增 `iam-core` 单测 `LongToStringJacksonConfigTest`（3 例全通过）：`Result.ok(VO)` 中 `flowId/id/parentId` 与嵌套集合、`Map` 值均为字符串；`long` 基本类型同规则；`{"id":"2138885619009400834"}` 与数字入参均可反序列化为 `Long`。
  - 新增 `gateway-service` 单测 `LongToStringJacksonWebFluxTest`（2 例全通过）：以 Boot 装配的 `ObjectMapper` 构造的 WebFlux `Jackson2JsonEncoder` 输出 `"flowId":"2138885619009400834"`；网关 `ObjectMapper` 输出 `"data":"2138885619009400834"`。
  - 后端 `mvn -pl iam-core,gateway-service,iam-service,config-service,product-service,deposit-service,marketing-service,report-service,batch-service test` 全部 SUCCESS（含 config-service 20 个测试类、product-service 既有单测）；`mvn -pl e2e-tests test-compile` 通过（e2e 断言采用 `JsonNode.asLong()`，对字符串 ID 仍成立，无需改断言）。
  - 前端 `npm run type-check`（`vue-tsc --noEmit`）通过；`npm run build-only`（`vite build`）通过。
  - 未做到的真机验证：本机未启动 Nacos / PostgreSQL / Redis / MinIO，没有以「直连某服务 HTTP 接口」的方式抓取 `Result` 报文；上述边界以「Boot 自动配置的 `ObjectMapper` + WebFlux 编码器」断言等价覆盖，待环境可用后按「新建审批流模板 → saveNodes」与「新建产品保存草稿 → updateDraft」两条链路补真机抓包。
- [待确认] 分页计数与计数类接口（`Page.total/size/current/pages`、`pending-count` 等）随 `long` 一并字符串化：前端已按 string 声明并在展示/换算处转数字，若后续希望计数保持 JSON 数字，需单独为计数接口放开该规则（会引入按字段豁免，与「统一出口」相悖）。
- [待确认] 审批节点编排的审批人、转办目标用户、被委托人、批次 ID 仍为手填文本框（沿用既有「缺选项接口」待确认项）；文本框不做格式校验，非法 ID 由后端返回参数错误。

## 缺陷修复：提交审批链路的内部文件登记丢失幂等键（R-035）（2026-01-01）

- 现象：产品中心「提交审批」时 `PlatformFileServiceImpl#commit` 在 `IdempotentUtil` 抛「幂等键不能为空」。
- 根因（不在幂等工具，而在**跨服务内部写契约把键丢了**）
  - config-service `ConfigFileFeignApi#commit`（`POST /config/internal/file/commit`）没有幂等键入参，`ConfigFileInternalController` 直接以 `null` 调服务层；`PlatformFileServiceImpl#commit` 的 `IdempotentUtil.check` 严格校验（R-035），因此必然在参数缺失处失败。
  - product-service `ConfigFileFeignClient#commit` 未携带 `Idempotent-Key` 请求头，`ConfigProductFileGateway` 生成申报审批单、发行审批单、附件、文档模板文件后登记元信息时全部以空键打配置中心——审批单文件登记只是最先被触发的一处，附件生成/上传、文档模板登记同一路径同理。
  - 同类第二处：`ProductChangeServiceImpl#doSubmit` 提交产品变更审批时给 `ProductApprovalGateway#submit` 传 `null`（外层 `submit` 已持有幂等键），同样会触发该异常。
- 修复（保留 R-035 语义，校验不放宽）
  - 契约补键：`ConfigFileFeignApi#commit` 增 `Idempotent-Key` 请求头入参，`ConfigFileInternalController` 原样透传给 `PlatformFileService#commit`；服务层校验与「业务失败释放键位」（`withIdempotent`）保持不变。
  - 发起方派生并透传：`ConfigFileFeignClient#commit` 以 `@RequestHeader("Idempotent-Key")` 必填签名发送，键由 `ConfigProductFileGateway#commitIdempotentKey` 按**登记单元 = 存储桶 + 对象路径**派生（`PRODUCT:FILE_COMMIT:{bucket}/{objectPath}`）。对象路径由预签名上传时唯一生成，故同一登记请求重复投递派生出同一键被服务端去重（R-035），重新上传/重新生成取得新对象路径与新键、仍可按版本继续登记（R-032）。派生规则收敛在网关一处，生成、上传、模板登记三类调用不可能再出现漏请求头的分支（`ProductFileGateway` 对外签名未变）。
  - 变更审批沿用外层键：`ProductChangeServiceImpl#doSubmit` 增幂等键入参，把本次提交的键透传给审批契约，不再传 `null`；失败释放键位沿用 `withIdempotent`。
- 举一反三（全仓内部写契约排查，仓库共 4 个 `@FeignClient`，无 RestTemplate/WebClient 跨服务写）
  - `ConfigApprovalFeignApi`（submit / manualSubmit）：产品申报、发行提交与台账手动提交均透传外层键，无丢失；本次补齐变更提交。
  - `ConfigFileFeignApi`：`presign-upload` 不落库、`presign-download`/`getFile` 为读，只有 `commit` 是写，已修。
  - `ConfigUserFeignApi`（清首登标志、重置密码、更新密码哈希）：`SysUserContractServiceImpl` 未接 `IdempotentUtil`，是「整值覆盖」的自然幂等写，本次不改语义也不新增键校验（登录链路无按次幂等键，强加会阻塞登录）。
  - `ConfigPermissionFeignApi#register`（启动登记权限定义）、权限变更通知（R-039 走 Redis 版本号 + 发布订阅，非 HTTP 写）：天然幂等/非跨服务写，不存在键位丢失。
- 自测（后端实测通过）
  - `product-service`：新增 `ConfigProductFileGatewayTest`（4 例）——附件登记、文档模板登记均携带非空派生键；同一对象路径键稳定（重复投递去重）、不同对象路径键不同（可继续登记新版本）；`ProductChangeServiceImplTest` 增断言「变更提交审批收到外层幂等键」；`mvn -pl product-service -am test` 133 例全通过。
  - `config-service`：新增 `ConfigFileInternalControllerTest`（2 例）——请求头键原样透传到服务层；契约 + 真实服务层串联时带键登记成功、空键仍按参数缺失拒绝（即「整条链路不再报幂等键不能为空」）；`PlatformFileServiceImplTest` 增 2 例（空键拒绝登记且不落文件/版本元信息、带键时先按 `PLATFORM_FILE_COMMIT` 抢键位再登记）；`mvn -pl config-service -am test` 191 例全通过。
  - 未做的真机验证：本机未启动 Nacos / PostgreSQL / Redis / MinIO，未以「前端提交审批 → 产品服务 → 配置中心」实链路抓包；上述以「契约透传 + 服务层校验 + 网关派生」三层单测等价覆盖。
- [待确认] 内部登记键按「存储桶 + 对象路径」派生：若同一个预签名对象路径被**有意**登记两次（例如事后想换文件编码复用同一对象），10 分钟内会按重复提交拒绝；说明书未定义该场景，若要支持需改为「登记单元 + 显式操作序号」。
