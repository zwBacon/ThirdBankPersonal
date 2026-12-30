-- =====================================================================
-- 配置中心 · 组织权限域（数据库：ydbank_config）
-- 版本：V1
-- 依据：docs/spec/11-appendix-model.md A.1、docs/spec/07-org.md、docs/spec/08-menu-perm.md
-- 规约：主键雪花 ID(bigint)；必备字段 id/create_by/create_time/update_by/update_time/version/del_flag；
--       禁止物理外键，关联由应用层保证；逻辑删除；查询条件字段建索引。
-- 注意：脚本一经执行禁止修改，变更须新增脚本。
-- =====================================================================

-- ---------------------------------------------------------------------
-- 1. 机构
-- ---------------------------------------------------------------------
CREATE TABLE sys_org (
    id              bigint       NOT NULL,
    org_code        varchar(64)  NOT NULL,
    org_name        varchar(128) NOT NULL,
    org_type        varchar(32)  NOT NULL,
    parent_id       bigint,
    org_path        varchar(512),
    org_level       integer      NOT NULL DEFAULT 1,
    sort_no         integer      NOT NULL DEFAULT 0,
    contact_name    varchar(64),
    contact_phone   varchar(32),
    status          varchar(32)  NOT NULL DEFAULT 'ENABLED',
    remark          varchar(500),
    create_by       bigint,
    create_time     timestamp(3) NOT NULL DEFAULT CURRENT_TIMESTAMP,
    update_by       bigint,
    update_time     timestamp(3),
    version         integer      NOT NULL DEFAULT 0,
    del_flag        smallint     NOT NULL DEFAULT 0,
    CONSTRAINT pk_sys_org PRIMARY KEY (id)
);

COMMENT ON TABLE sys_org IS '机构：内部机构树形分级，外部机构平铺';
COMMENT ON COLUMN sys_org.id IS '主键，雪花 ID';
COMMENT ON COLUMN sys_org.org_code IS '机构代码，全局唯一，创建后不可修改，停用后不可复用';
COMMENT ON COLUMN sys_org.org_name IS '机构名称';
COMMENT ON COLUMN sys_org.org_type IS '机构类型：INTERNAL-内部 / EXTERNAL-外部';
COMMENT ON COLUMN sys_org.parent_id IS '上级机构 ID，仅内部机构有值；外部机构为空';
COMMENT ON COLUMN sys_org.org_path IS '机构层级路径，形如 /1/2/3，用于树形查询';
COMMENT ON COLUMN sys_org.org_level IS '机构层级，根节点为 1，自动计算';
COMMENT ON COLUMN sys_org.sort_no IS '排序号，升序排列';
COMMENT ON COLUMN sys_org.contact_name IS '联系人，外部机构补充';
COMMENT ON COLUMN sys_org.contact_phone IS '联系电话，外部机构补充';
COMMENT ON COLUMN sys_org.status IS '状态：ENABLED-启用 / DISABLED-停用';
COMMENT ON COLUMN sys_org.remark IS '备注';
COMMENT ON COLUMN sys_org.create_by IS '创建人 userId';
COMMENT ON COLUMN sys_org.create_time IS '创建时间';
COMMENT ON COLUMN sys_org.update_by IS '更新人 userId';
COMMENT ON COLUMN sys_org.update_time IS '更新时间';
COMMENT ON COLUMN sys_org.version IS '乐观锁版本号';
COMMENT ON COLUMN sys_org.del_flag IS '逻辑删除标记：0-未删除 / 1-已删除';

CREATE UNIQUE INDEX uk_sys_org_code ON sys_org (org_code) WHERE del_flag = 0;
CREATE INDEX idx_sys_org_parent ON sys_org (parent_id);
CREATE INDEX idx_sys_org_type_status ON sys_org (org_type, status);

-- ---------------------------------------------------------------------
-- 2. 部门
-- ---------------------------------------------------------------------
CREATE TABLE sys_dept (
    id              bigint       NOT NULL,
    dept_code       varchar(64)  NOT NULL,
    dept_name       varchar(128) NOT NULL,
    org_id          bigint       NOT NULL,
    sort_no         integer      NOT NULL DEFAULT 0,
    status          varchar(32)  NOT NULL DEFAULT 'ENABLED',
    remark          varchar(500),
    create_by       bigint,
    create_time     timestamp(3) NOT NULL DEFAULT CURRENT_TIMESTAMP,
    update_by       bigint,
    update_time     timestamp(3),
    version         integer      NOT NULL DEFAULT 0,
    del_flag        smallint     NOT NULL DEFAULT 0,
    CONSTRAINT pk_sys_dept PRIMARY KEY (id)
);

COMMENT ON TABLE sys_dept IS '部门：归属内部机构，机构与部门一对多';
COMMENT ON COLUMN sys_dept.id IS '主键，雪花 ID';
COMMENT ON COLUMN sys_dept.dept_code IS '部门编码，全局唯一';
COMMENT ON COLUMN sys_dept.dept_name IS '部门名称，同一机构内唯一';
COMMENT ON COLUMN sys_dept.org_id IS '所属机构 ID，仅内部机构可建部门';
COMMENT ON COLUMN sys_dept.sort_no IS '排序号，升序排列';
COMMENT ON COLUMN sys_dept.status IS '状态：ENABLED-启用 / DISABLED-停用';
COMMENT ON COLUMN sys_dept.remark IS '备注';
COMMENT ON COLUMN sys_dept.create_by IS '创建人 userId';
COMMENT ON COLUMN sys_dept.create_time IS '创建时间';
COMMENT ON COLUMN sys_dept.update_by IS '更新人 userId';
COMMENT ON COLUMN sys_dept.update_time IS '更新时间';
COMMENT ON COLUMN sys_dept.version IS '乐观锁版本号';
COMMENT ON COLUMN sys_dept.del_flag IS '逻辑删除标记：0-未删除 / 1-已删除';

CREATE UNIQUE INDEX uk_sys_dept_code ON sys_dept (dept_code) WHERE del_flag = 0;
CREATE UNIQUE INDEX uk_sys_dept_org_name ON sys_dept (org_id, dept_name) WHERE del_flag = 0;
CREATE INDEX idx_sys_dept_org ON sys_dept (org_id, status);

-- ---------------------------------------------------------------------
-- 3. 角色
-- ---------------------------------------------------------------------
CREATE TABLE sys_role (
    id                bigint       NOT NULL,
    role_code         varchar(64)  NOT NULL,
    role_name         varchar(128) NOT NULL,
    role_type         varchar(32)  NOT NULL DEFAULT 'BUSINESS',
    super_admin_flag  smallint     NOT NULL DEFAULT 0,
    status            varchar(32)  NOT NULL DEFAULT 'ENABLED',
    remark            varchar(500),
    create_by         bigint,
    create_time       timestamp(3) NOT NULL DEFAULT CURRENT_TIMESTAMP,
    update_by         bigint,
    update_time       timestamp(3),
    version           integer      NOT NULL DEFAULT 0,
    del_flag          smallint     NOT NULL DEFAULT 0,
    CONSTRAINT pk_sys_role PRIMARY KEY (id)
);

COMMENT ON TABLE sys_role IS '角色：连接用户、权限、岗位与模块范围的授权中枢';
COMMENT ON COLUMN sys_role.id IS '主键，雪花 ID';
COMMENT ON COLUMN sys_role.role_code IS '角色编码，全局唯一';
COMMENT ON COLUMN sys_role.role_name IS '角色名称';
COMMENT ON COLUMN sys_role.role_type IS '角色类型：SYSTEM-内置角色 / BUSINESS-业务角色';
COMMENT ON COLUMN sys_role.super_admin_flag IS '是否超级管理员角色：1-是（不可编辑、停用、删除）/ 0-否';
COMMENT ON COLUMN sys_role.status IS '状态：ENABLED-启用 / DISABLED-停用';
COMMENT ON COLUMN sys_role.remark IS '备注';
COMMENT ON COLUMN sys_role.create_by IS '创建人 userId';
COMMENT ON COLUMN sys_role.create_time IS '创建时间';
COMMENT ON COLUMN sys_role.update_by IS '更新人 userId';
COMMENT ON COLUMN sys_role.update_time IS '更新时间';
COMMENT ON COLUMN sys_role.version IS '乐观锁版本号';
COMMENT ON COLUMN sys_role.del_flag IS '逻辑删除标记：0-未删除 / 1-已删除';

CREATE UNIQUE INDEX uk_sys_role_code ON sys_role (role_code) WHERE del_flag = 0;
CREATE INDEX idx_sys_role_status ON sys_role (status);

-- ---------------------------------------------------------------------
-- 4. 岗位
-- ---------------------------------------------------------------------
CREATE TABLE sys_position (
    id              bigint       NOT NULL,
    position_code   varchar(64)  NOT NULL,
    position_name   varchar(128) NOT NULL,
    org_id          bigint       NOT NULL,
    dept_id         bigint       NOT NULL,
    role_id         bigint       NOT NULL,
    sort_no         integer      NOT NULL DEFAULT 0,
    status          varchar(32)  NOT NULL DEFAULT 'ENABLED',
    remark          varchar(500),
    create_by       bigint,
    create_time     timestamp(3) NOT NULL DEFAULT CURRENT_TIMESTAMP,
    update_by       bigint,
    update_time     timestamp(3),
    version         integer      NOT NULL DEFAULT 0,
    del_flag        smallint     NOT NULL DEFAULT 0,
    CONSTRAINT pk_sys_position PRIMARY KEY (id)
);

COMMENT ON TABLE sys_position IS '岗位：归属部门，必须绑定一个岗位角色';
COMMENT ON COLUMN sys_position.id IS '主键，雪花 ID';
COMMENT ON COLUMN sys_position.position_code IS '岗位编码，全局唯一';
COMMENT ON COLUMN sys_position.position_name IS '岗位名称，同一部门内唯一';
COMMENT ON COLUMN sys_position.org_id IS '所属机构 ID，由部门带出，便于机构+部门组合筛选';
COMMENT ON COLUMN sys_position.dept_id IS '所属部门 ID';
COMMENT ON COLUMN sys_position.role_id IS '岗位角色 ID，岗位必须绑定一个角色';
COMMENT ON COLUMN sys_position.sort_no IS '排序号，升序排列';
COMMENT ON COLUMN sys_position.status IS '状态：ENABLED-启用 / DISABLED-停用';
COMMENT ON COLUMN sys_position.remark IS '备注';
COMMENT ON COLUMN sys_position.create_by IS '创建人 userId';
COMMENT ON COLUMN sys_position.create_time IS '创建时间';
COMMENT ON COLUMN sys_position.update_by IS '更新人 userId';
COMMENT ON COLUMN sys_position.update_time IS '更新时间';
COMMENT ON COLUMN sys_position.version IS '乐观锁版本号';
COMMENT ON COLUMN sys_position.del_flag IS '逻辑删除标记：0-未删除 / 1-已删除';

CREATE UNIQUE INDEX uk_sys_position_code ON sys_position (position_code) WHERE del_flag = 0;
CREATE UNIQUE INDEX uk_sys_position_dept_name ON sys_position (dept_id, position_name) WHERE del_flag = 0;
CREATE INDEX idx_sys_position_org_dept ON sys_position (org_id, dept_id, status);
CREATE INDEX idx_sys_position_role ON sys_position (role_id);

-- ---------------------------------------------------------------------
-- 5. 用户
-- ---------------------------------------------------------------------
CREATE TABLE sys_user (
    id                    bigint       NOT NULL,
    username              varchar(64)  NOT NULL,
    password              varchar(100) NOT NULL,
    real_name             varchar(64)  NOT NULL,
    org_id                bigint       NOT NULL,
    dept_id               bigint       NOT NULL,
    position_id           bigint       NOT NULL,
    role_id               bigint       NOT NULL,
    mobile                varchar(32),
    email                 varchar(128),
    phone                 varchar(32),
    address               varchar(255),
    avatar                varchar(512),
    status                varchar(32)  NOT NULL DEFAULT 'ENABLED',
    first_login_flag      smallint     NOT NULL DEFAULT 1,
    approval_enabled      smallint     NOT NULL DEFAULT 0,
    super_admin_flag      smallint     NOT NULL DEFAULT 0,
    last_login_time       timestamp(3),
    password_update_time  timestamp(3),
    remark                varchar(500),
    create_by             bigint,
    create_time           timestamp(3) NOT NULL DEFAULT CURRENT_TIMESTAMP,
    update_by             bigint,
    update_time           timestamp(3),
    version               integer      NOT NULL DEFAULT 0,
    del_flag              smallint     NOT NULL DEFAULT 0,
    CONSTRAINT pk_sys_user PRIMARY KEY (id)
);

COMMENT ON TABLE sys_user IS '用户：全系统业务人员台账，必须四要素齐全（机构、部门、岗位、岗位角色）';
COMMENT ON COLUMN sys_user.id IS '主键，雪花 ID';
COMMENT ON COLUMN sys_user.username IS '用户名，全局唯一，登录名';
COMMENT ON COLUMN sys_user.password IS 'BCrypt 加密后的密码，任何接口禁止回显';
COMMENT ON COLUMN sys_user.real_name IS '姓名';
COMMENT ON COLUMN sys_user.org_id IS '所属机构 ID';
COMMENT ON COLUMN sys_user.dept_id IS '所属部门 ID';
COMMENT ON COLUMN sys_user.position_id IS '所属岗位 ID';
COMMENT ON COLUMN sys_user.role_id IS '岗位角色 ID，由所属岗位自动带出，不可手工修改';
COMMENT ON COLUMN sys_user.mobile IS '手机号';
COMMENT ON COLUMN sys_user.email IS '邮箱';
COMMENT ON COLUMN sys_user.phone IS '联系电话';
COMMENT ON COLUMN sys_user.address IS '地址';
COMMENT ON COLUMN sys_user.avatar IS '头像地址';
COMMENT ON COLUMN sys_user.status IS '状态：ENABLED-启用 / DISABLED-停用；停用即禁止登录';
COMMENT ON COLUMN sys_user.first_login_flag IS '首登标志：1-首次登录须改密（仅可访问改密接口）/ 0-已完成首登';
COMMENT ON COLUMN sys_user.approval_enabled IS '审批资格开关：1-具备审批资格 / 0-不具备';
COMMENT ON COLUMN sys_user.super_admin_flag IS '是否超级管理员：1-是（全局唯一，按属性判定，禁止以用户名字符串判定）/ 0-否';
COMMENT ON COLUMN sys_user.last_login_time IS '最近登录时间';
COMMENT ON COLUMN sys_user.password_update_time IS '最近一次密码修改时间';
COMMENT ON COLUMN sys_user.remark IS '备注';
COMMENT ON COLUMN sys_user.create_by IS '创建人 userId';
COMMENT ON COLUMN sys_user.create_time IS '创建时间';
COMMENT ON COLUMN sys_user.update_by IS '更新人 userId';
COMMENT ON COLUMN sys_user.update_time IS '更新时间';
COMMENT ON COLUMN sys_user.version IS '乐观锁版本号';
COMMENT ON COLUMN sys_user.del_flag IS '逻辑删除标记：0-未删除 / 1-已删除';

CREATE UNIQUE INDEX uk_sys_user_username ON sys_user (username) WHERE del_flag = 0;
CREATE INDEX idx_sys_user_org_dept ON sys_user (org_id, dept_id, status);
CREATE INDEX idx_sys_user_position ON sys_user (position_id);
CREATE INDEX idx_sys_user_mobile ON sys_user (mobile);
CREATE INDEX idx_sys_user_approval ON sys_user (approval_enabled, status);

-- ---------------------------------------------------------------------
-- 6. 用户附加角色
-- ---------------------------------------------------------------------
CREATE TABLE sys_user_role (
    id              bigint       NOT NULL,
    user_id         bigint       NOT NULL,
    role_id         bigint       NOT NULL,
    create_by       bigint,
    create_time     timestamp(3) NOT NULL DEFAULT CURRENT_TIMESTAMP,
    update_by       bigint,
    update_time     timestamp(3),
    version         integer      NOT NULL DEFAULT 0,
    del_flag        smallint     NOT NULL DEFAULT 0,
    CONSTRAINT pk_sys_user_role PRIMARY KEY (id)
);

COMMENT ON TABLE sys_user_role IS '用户附加角色：用户最终权限为岗位角色与附加角色的并集';
COMMENT ON COLUMN sys_user_role.id IS '主键，雪花 ID';
COMMENT ON COLUMN sys_user_role.user_id IS '用户 ID';
COMMENT ON COLUMN sys_user_role.role_id IS '附加角色 ID';
COMMENT ON COLUMN sys_user_role.create_by IS '创建人 userId';
COMMENT ON COLUMN sys_user_role.create_time IS '创建时间';
COMMENT ON COLUMN sys_user_role.update_by IS '更新人 userId';
COMMENT ON COLUMN sys_user_role.update_time IS '更新时间';
COMMENT ON COLUMN sys_user_role.version IS '乐观锁版本号';
COMMENT ON COLUMN sys_user_role.del_flag IS '逻辑删除标记：0-未删除 / 1-已删除';

CREATE UNIQUE INDEX uk_sys_user_role ON sys_user_role (user_id, role_id) WHERE del_flag = 0;
CREATE INDEX idx_sys_user_role_role ON sys_user_role (role_id);

-- ---------------------------------------------------------------------
-- 7. 模块注册
-- ---------------------------------------------------------------------
CREATE TABLE sys_module (
    id              bigint       NOT NULL,
    module_code     varchar(32)  NOT NULL,
    module_name     varchar(128) NOT NULL,
    service_name    varchar(64),
    sort_no         integer      NOT NULL DEFAULT 0,
    status          varchar(32)  NOT NULL DEFAULT 'ENABLED',
    remark          varchar(500),
    create_by       bigint,
    create_time     timestamp(3) NOT NULL DEFAULT CURRENT_TIMESTAMP,
    update_by       bigint,
    update_time     timestamp(3),
    version         integer      NOT NULL DEFAULT 0,
    del_flag        smallint     NOT NULL DEFAULT 0,
    CONSTRAINT pk_sys_module PRIMARY KEY (id)
);

COMMENT ON TABLE sys_module IS '模块注册：业务领域单元，module_code 为全局隔离标识';
COMMENT ON COLUMN sys_module.id IS '主键，雪花 ID';
COMMENT ON COLUMN sys_module.module_code IS '模块编码，全局唯一，如 CONFIG/PRODUCT';
COMMENT ON COLUMN sys_module.module_name IS '模块名称';
COMMENT ON COLUMN sys_module.service_name IS '承载服务名，如 product-service';
COMMENT ON COLUMN sys_module.sort_no IS '排序号，升序排列';
COMMENT ON COLUMN sys_module.status IS '状态：ENABLED-启用 / DISABLED-停用';
COMMENT ON COLUMN sys_module.remark IS '备注';
COMMENT ON COLUMN sys_module.create_by IS '创建人 userId';
COMMENT ON COLUMN sys_module.create_time IS '创建时间';
COMMENT ON COLUMN sys_module.update_by IS '更新人 userId';
COMMENT ON COLUMN sys_module.update_time IS '更新时间';
COMMENT ON COLUMN sys_module.version IS '乐观锁版本号';
COMMENT ON COLUMN sys_module.del_flag IS '逻辑删除标记：0-未删除 / 1-已删除';

CREATE UNIQUE INDEX uk_sys_module_code ON sys_module (module_code) WHERE del_flag = 0;

-- ---------------------------------------------------------------------
-- 8. 菜单
-- ---------------------------------------------------------------------
CREATE TABLE sys_menu (
    id              bigint       NOT NULL,
    module_code     varchar(32)  NOT NULL,
    parent_id       bigint,
    menu_code       varchar(64)  NOT NULL,
    menu_name       varchar(128) NOT NULL,
    menu_type       varchar(32)  NOT NULL DEFAULT 'PAGE',
    route_path      varchar(255),
    component       varchar(255),
    icon            varchar(64),
    visible         smallint     NOT NULL DEFAULT 1,
    build_status    varchar(32)  NOT NULL DEFAULT 'ENABLED',
    sort_no         integer      NOT NULL DEFAULT 0,
    status          varchar(32)  NOT NULL DEFAULT 'ENABLED',
    remark          varchar(500),
    create_by       bigint,
    create_time     timestamp(3) NOT NULL DEFAULT CURRENT_TIMESTAMP,
    update_by       bigint,
    update_time     timestamp(3),
    version         integer      NOT NULL DEFAULT 0,
    del_flag        smallint     NOT NULL DEFAULT 0,
    CONSTRAINT pk_sys_menu PRIMARY KEY (id)
);

COMMENT ON TABLE sys_menu IS '菜单：归属模块固定，模块内自关联树，禁止跨模块迁移';
COMMENT ON COLUMN sys_menu.id IS '主键，雪花 ID';
COMMENT ON COLUMN sys_menu.module_code IS '所属模块编码，菜单禁止跨模块迁移';
COMMENT ON COLUMN sys_menu.parent_id IS '上级菜单 ID，顶级菜单为空';
COMMENT ON COLUMN sys_menu.menu_code IS '菜单编码，全局唯一';
COMMENT ON COLUMN sys_menu.menu_name IS '菜单名称';
COMMENT ON COLUMN sys_menu.menu_type IS '菜单类型：CATALOG-目录 / PAGE-页面 / BUTTON-按钮';
COMMENT ON COLUMN sys_menu.route_path IS '前端路由路径';
COMMENT ON COLUMN sys_menu.component IS '前端组件路径';
COMMENT ON COLUMN sys_menu.icon IS '菜单图标';
COMMENT ON COLUMN sys_menu.visible IS '是否显示：1-显示 / 0-隐藏';
COMMENT ON COLUMN sys_menu.build_status IS '建设状态：ENABLED-已启用 / BUILDING-建设中（页面展示建设提示）';
COMMENT ON COLUMN sys_menu.sort_no IS '排序号，升序排列';
COMMENT ON COLUMN sys_menu.status IS '状态：ENABLED-启用 / DISABLED-停用';
COMMENT ON COLUMN sys_menu.remark IS '备注';
COMMENT ON COLUMN sys_menu.create_by IS '创建人 userId';
COMMENT ON COLUMN sys_menu.create_time IS '创建时间';
COMMENT ON COLUMN sys_menu.update_by IS '更新人 userId';
COMMENT ON COLUMN sys_menu.update_time IS '更新时间';
COMMENT ON COLUMN sys_menu.version IS '乐观锁版本号';
COMMENT ON COLUMN sys_menu.del_flag IS '逻辑删除标记：0-未删除 / 1-已删除';

CREATE UNIQUE INDEX uk_sys_menu_code ON sys_menu (menu_code) WHERE del_flag = 0;
CREATE INDEX idx_sys_menu_module_parent ON sys_menu (module_code, parent_id);
CREATE INDEX idx_sys_menu_status ON sys_menu (module_code, status);

-- ---------------------------------------------------------------------
-- 9. 权限资源
-- ---------------------------------------------------------------------
CREATE TABLE sys_permission (
    id              bigint       NOT NULL,
    module_code     varchar(32)  NOT NULL,
    menu_id         bigint,
    perm_code       varchar(128) NOT NULL,
    perm_name       varchar(128) NOT NULL,
    perm_type       varchar(32)  NOT NULL DEFAULT 'QUERY',
    group_name      varchar(128),
    status          varchar(32)  NOT NULL DEFAULT 'ENABLED',
    remark          varchar(500),
    create_by       bigint,
    create_time     timestamp(3) NOT NULL DEFAULT CURRENT_TIMESTAMP,
    update_by       bigint,
    update_time     timestamp(3),
    version         integer      NOT NULL DEFAULT 0,
    del_flag        smallint     NOT NULL DEFAULT 0,
    CONSTRAINT pk_sys_permission PRIMARY KEY (id)
);

COMMENT ON TABLE sys_permission IS '权限资源：由服务启动扫描注解自动注册，权限码不可修改、不可手工新增';
COMMENT ON COLUMN sys_permission.id IS '主键，雪花 ID';
COMMENT ON COLUMN sys_permission.module_code IS '所属模块编码';
COMMENT ON COLUMN sys_permission.menu_id IS '所属页面菜单 ID，未归类时为空';
COMMENT ON COLUMN sys_permission.perm_code IS '权限码，全局唯一，由代码定义';
COMMENT ON COLUMN sys_permission.perm_name IS '权限名称';
COMMENT ON COLUMN sys_permission.perm_type IS '权限类型：CREATE/DELETE/UPDATE/QUERY/TRADE/FILE/OTHER';
COMMENT ON COLUMN sys_permission.group_name IS '权限分组，扫描新增为未分组待归类';
COMMENT ON COLUMN sys_permission.status IS '状态：ENABLED-启用 / DISABLED-停用（网关拦截返回 423）';
COMMENT ON COLUMN sys_permission.remark IS '备注';
COMMENT ON COLUMN sys_permission.create_by IS '创建人 userId';
COMMENT ON COLUMN sys_permission.create_time IS '创建时间';
COMMENT ON COLUMN sys_permission.update_by IS '更新人 userId';
COMMENT ON COLUMN sys_permission.update_time IS '更新时间';
COMMENT ON COLUMN sys_permission.version IS '乐观锁版本号';
COMMENT ON COLUMN sys_permission.del_flag IS '逻辑删除标记：0-未删除 / 1-已删除';

CREATE UNIQUE INDEX uk_sys_permission_code ON sys_permission (perm_code) WHERE del_flag = 0;
CREATE INDEX idx_sys_permission_module_menu ON sys_permission (module_code, menu_id);
CREATE INDEX idx_sys_permission_status ON sys_permission (status);

-- ---------------------------------------------------------------------
-- 10. 角色-菜单
-- ---------------------------------------------------------------------
CREATE TABLE sys_role_menu (
    id              bigint       NOT NULL,
    role_id         bigint       NOT NULL,
    menu_id         bigint       NOT NULL,
    create_by       bigint,
    create_time     timestamp(3) NOT NULL DEFAULT CURRENT_TIMESTAMP,
    update_by       bigint,
    update_time     timestamp(3),
    version         integer      NOT NULL DEFAULT 0,
    del_flag        smallint     NOT NULL DEFAULT 0,
    CONSTRAINT pk_sys_role_menu PRIMARY KEY (id)
);

COMMENT ON TABLE sys_role_menu IS '角色菜单授权：页面可见范围';
COMMENT ON COLUMN sys_role_menu.id IS '主键，雪花 ID';
COMMENT ON COLUMN sys_role_menu.role_id IS '角色 ID';
COMMENT ON COLUMN sys_role_menu.menu_id IS '菜单 ID，删除菜单前须解除引用';
COMMENT ON COLUMN sys_role_menu.create_by IS '创建人 userId';
COMMENT ON COLUMN sys_role_menu.create_time IS '创建时间';
COMMENT ON COLUMN sys_role_menu.update_by IS '更新人 userId';
COMMENT ON COLUMN sys_role_menu.update_time IS '更新时间';
COMMENT ON COLUMN sys_role_menu.version IS '乐观锁版本号';
COMMENT ON COLUMN sys_role_menu.del_flag IS '逻辑删除标记：0-未删除 / 1-已删除';

CREATE UNIQUE INDEX uk_sys_role_menu ON sys_role_menu (role_id, menu_id) WHERE del_flag = 0;
CREATE INDEX idx_sys_role_menu_menu ON sys_role_menu (menu_id);

-- ---------------------------------------------------------------------
-- 11. 角色-权限
-- ---------------------------------------------------------------------
CREATE TABLE sys_role_permission (
    id              bigint       NOT NULL,
    role_id         bigint       NOT NULL,
    permission_id   bigint       NOT NULL,
    create_by       bigint,
    create_time     timestamp(3) NOT NULL DEFAULT CURRENT_TIMESTAMP,
    update_by       bigint,
    update_time     timestamp(3),
    version         integer      NOT NULL DEFAULT 0,
    del_flag        smallint     NOT NULL DEFAULT 0,
    CONSTRAINT pk_sys_role_permission PRIMARY KEY (id)
);

COMMENT ON TABLE sys_role_permission IS '角色权限授权：以权限码为原子单位';
COMMENT ON COLUMN sys_role_permission.id IS '主键，雪花 ID';
COMMENT ON COLUMN sys_role_permission.role_id IS '角色 ID';
COMMENT ON COLUMN sys_role_permission.permission_id IS '权限资源 ID';
COMMENT ON COLUMN sys_role_permission.create_by IS '创建人 userId';
COMMENT ON COLUMN sys_role_permission.create_time IS '创建时间';
COMMENT ON COLUMN sys_role_permission.update_by IS '更新人 userId';
COMMENT ON COLUMN sys_role_permission.update_time IS '更新时间';
COMMENT ON COLUMN sys_role_permission.version IS '乐观锁版本号';
COMMENT ON COLUMN sys_role_permission.del_flag IS '逻辑删除标记：0-未删除 / 1-已删除';

CREATE UNIQUE INDEX uk_sys_role_permission ON sys_role_permission (role_id, permission_id) WHERE del_flag = 0;
CREATE INDEX idx_sys_role_permission_perm ON sys_role_permission (permission_id);

-- ---------------------------------------------------------------------
-- 12. 角色-模块范围
-- ---------------------------------------------------------------------
CREATE TABLE sys_role_module (
    id              bigint       NOT NULL,
    role_id         bigint       NOT NULL,
    module_code     varchar(32)  NOT NULL,
    create_by       bigint,
    create_time     timestamp(3) NOT NULL DEFAULT CURRENT_TIMESTAMP,
    update_by       bigint,
    update_time     timestamp(3),
    version         integer      NOT NULL DEFAULT 0,
    del_flag        smallint     NOT NULL DEFAULT 0,
    CONSTRAINT pk_sys_role_module PRIMARY KEY (id)
);

COMMENT ON TABLE sys_role_module IS '角色模块范围：决定角色可管理的平台能力数据范围';
COMMENT ON COLUMN sys_role_module.id IS '主键，雪花 ID';
COMMENT ON COLUMN sys_role_module.role_id IS '角色 ID';
COMMENT ON COLUMN sys_role_module.module_code IS '可管理模块编码';
COMMENT ON COLUMN sys_role_module.create_by IS '创建人 userId';
COMMENT ON COLUMN sys_role_module.create_time IS '创建时间';
COMMENT ON COLUMN sys_role_module.update_by IS '更新人 userId';
COMMENT ON COLUMN sys_role_module.update_time IS '更新时间';
COMMENT ON COLUMN sys_role_module.version IS '乐观锁版本号';
COMMENT ON COLUMN sys_role_module.del_flag IS '逻辑删除标记：0-未删除 / 1-已删除';

CREATE UNIQUE INDEX uk_sys_role_module ON sys_role_module (role_id, module_code) WHERE del_flag = 0;
CREATE INDEX idx_sys_role_module_code ON sys_role_module (module_code);
