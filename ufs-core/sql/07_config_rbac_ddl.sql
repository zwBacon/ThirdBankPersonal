-- =====================================================================
-- 配置中心 · RBAC + 数据权限改造（global_config_center 库）
-- 依赖：01_config_center_schema.sql、02_init_config_center.sql
-- 说明：脚本幂等；状态统一为 DRAFT/ACTIVE/DISABLED，用户扩展
--       LOCKED/EXPIRED；新增岗位、岗位角色、用户岗位、用户部门关系表。
-- =====================================================================

-- ---------------------------------------------------------------------
-- 一、业务中心：隐藏路由属性，新增是否展示
-- ---------------------------------------------------------------------
ALTER TABLE aurum_app ADD COLUMN IF NOT EXISTS visible smallint NOT NULL DEFAULT 1;
COMMENT ON COLUMN aurum_app.visible IS '是否在前端展示：1 是 / 0 否';

-- ---------------------------------------------------------------------
-- 二、机构
-- ---------------------------------------------------------------------
ALTER TABLE aurum_org ADD COLUMN IF NOT EXISTS org_path varchar(512);
ALTER TABLE aurum_org ADD COLUMN IF NOT EXISTS approval_enabled smallint NOT NULL DEFAULT 0;
ALTER TABLE aurum_org ADD COLUMN IF NOT EXISTS parent_org_id bigint;
ALTER TABLE aurum_org ADD COLUMN IF NOT EXISTS is_deleted smallint NOT NULL DEFAULT 0;
ALTER TABLE aurum_org ADD COLUMN IF NOT EXISTS created_by bigint;
ALTER TABLE aurum_org ADD COLUMN IF NOT EXISTS updated_by bigint;
UPDATE aurum_org SET parent_org_id = NULLIF(parent_id, 0) WHERE parent_org_id IS NULL;
UPDATE aurum_org SET status = 'ACTIVE' WHERE status = 'ENABLED';
UPDATE aurum_org SET org_type = 'BRANCH' WHERE org_type = 'CENTER';
UPDATE aurum_org SET org_path = '/' || id WHERE org_path IS NULL;
CREATE INDEX IF NOT EXISTS idx_aurum_org_status ON aurum_org (status, is_deleted);
CREATE UNIQUE INDEX IF NOT EXISTS uk_aurum_org_code_active
    ON aurum_org (org_code) WHERE is_deleted = 0;
CREATE UNIQUE INDEX IF NOT EXISTS uk_aurum_org_head_office
    ON aurum_org (org_type) WHERE org_type = 'HEAD_OFFICE' AND is_deleted = 0;

-- ---------------------------------------------------------------------
-- 三、部门
-- ---------------------------------------------------------------------
ALTER TABLE aurum_dept ADD COLUMN IF NOT EXISTS leader_user_id bigint;
ALTER TABLE aurum_dept ADD COLUMN IF NOT EXISTS approval_enabled smallint NOT NULL DEFAULT 0;
ALTER TABLE aurum_dept ADD COLUMN IF NOT EXISTS is_deleted smallint NOT NULL DEFAULT 0;
ALTER TABLE aurum_dept ADD COLUMN IF NOT EXISTS created_by bigint;
ALTER TABLE aurum_dept ADD COLUMN IF NOT EXISTS updated_by bigint;
UPDATE aurum_dept SET status = 'ACTIVE' WHERE status = 'ENABLED';
UPDATE aurum_dept SET dept_type = 'FUNCTION' WHERE dept_type IN ('MANAGEMENT', 'OPERATION');
CREATE INDEX IF NOT EXISTS idx_aurum_dept_status ON aurum_dept (status, is_deleted);
CREATE UNIQUE INDEX IF NOT EXISTS uk_aurum_dept_code_active
    ON aurum_dept (dept_code) WHERE is_deleted = 0;

-- ---------------------------------------------------------------------
-- 四、用户
-- ---------------------------------------------------------------------
ALTER TABLE aurum_user ADD COLUMN IF NOT EXISTS user_type varchar(16) NOT NULL DEFAULT 'EMPLOYEE';
ALTER TABLE aurum_user ADD COLUMN IF NOT EXISTS main_position_id bigint;
ALTER TABLE aurum_user ADD COLUMN IF NOT EXISTS approval_enabled smallint NOT NULL DEFAULT 0;
ALTER TABLE aurum_user ADD COLUMN IF NOT EXISTS effective_start timestamp;
ALTER TABLE aurum_user ADD COLUMN IF NOT EXISTS effective_end timestamp;
ALTER TABLE aurum_user ADD COLUMN IF NOT EXISTS mfa_flag smallint NOT NULL DEFAULT 0;
ALTER TABLE aurum_user ADD COLUMN IF NOT EXISTS exception_scope varchar(256);
ALTER TABLE aurum_user ADD COLUMN IF NOT EXISTS is_deleted smallint NOT NULL DEFAULT 0;
ALTER TABLE aurum_user ADD COLUMN IF NOT EXISTS created_by bigint;
ALTER TABLE aurum_user ADD COLUMN IF NOT EXISTS updated_by bigint;
UPDATE aurum_user SET status = 'ACTIVE' WHERE status = 'ENABLED';
CREATE INDEX IF NOT EXISTS idx_aurum_user_status ON aurum_user (status, is_deleted);
CREATE INDEX IF NOT EXISTS idx_aurum_user_position ON aurum_user (main_position_id);
CREATE UNIQUE INDEX IF NOT EXISTS uk_aurum_user_employee_no
    ON aurum_user (employee_no) WHERE employee_no IS NOT NULL AND is_deleted = 0;
CREATE UNIQUE INDEX IF NOT EXISTS uk_aurum_user_mobile_active
    ON aurum_user (mobile) WHERE mobile IS NOT NULL AND status = 'ACTIVE' AND is_deleted = 0;
CREATE UNIQUE INDEX IF NOT EXISTS uk_aurum_user_email_active
    ON aurum_user (email) WHERE email IS NOT NULL AND status = 'ACTIVE' AND is_deleted = 0;

-- ---------------------------------------------------------------------
-- 五、角色
-- ---------------------------------------------------------------------
ALTER TABLE aurum_role ADD COLUMN IF NOT EXISTS role_type varchar(16) NOT NULL DEFAULT 'BUSINESS';
ALTER TABLE aurum_role ADD COLUMN IF NOT EXISTS approval_enabled smallint NOT NULL DEFAULT 0;
ALTER TABLE aurum_role ADD COLUMN IF NOT EXISTS is_deleted smallint NOT NULL DEFAULT 0;
ALTER TABLE aurum_role ADD COLUMN IF NOT EXISTS created_by bigint;
ALTER TABLE aurum_role ADD COLUMN IF NOT EXISTS updated_by bigint;
UPDATE aurum_role SET status = 'ACTIVE' WHERE status = 'ENABLED';
UPDATE aurum_role SET role_type = 'SYSTEM' WHERE role_category = 'SYSTEM';
UPDATE aurum_role SET role_category = 'CONFIG' WHERE role_category IN ('SYSTEM');
UPDATE aurum_role SET role_category = 'GENERAL' WHERE role_category IN ('BUSINESS');
CREATE INDEX IF NOT EXISTS idx_aurum_role_status ON aurum_role (status, is_deleted);
CREATE UNIQUE INDEX IF NOT EXISTS uk_aurum_role_code_active
    ON aurum_role (role_code) WHERE is_deleted = 0;

-- ---------------------------------------------------------------------
-- 六、岗位
-- ---------------------------------------------------------------------
CREATE TABLE IF NOT EXISTS aurum_position (
    id              bigint GENERATED BY DEFAULT AS IDENTITY PRIMARY KEY,
    position_code   varchar(64)  NOT NULL,
    position_name   varchar(128) NOT NULL,
    dept_id         bigint       NOT NULL,
    position_level  varchar(32),
    approval_enabled smallint    NOT NULL DEFAULT 0,
    status          varchar(16)  NOT NULL DEFAULT 'DRAFT',
    sort_no         integer      NOT NULL DEFAULT 0,
    description     varchar(500),
    is_deleted      smallint     NOT NULL DEFAULT 0,
    created_by      bigint,
    created_time    timestamp    NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_by      bigint,
    updated_time    timestamp
);
CREATE UNIQUE INDEX IF NOT EXISTS uk_aurum_position_code
    ON aurum_position (position_code) WHERE is_deleted = 0;
CREATE INDEX IF NOT EXISTS idx_aurum_position_dept ON aurum_position (dept_id, is_deleted);
COMMENT ON TABLE aurum_position IS '岗位表（归属部门）';

CREATE TABLE IF NOT EXISTS aurum_position_role (
    id          bigint GENERATED BY DEFAULT AS IDENTITY PRIMARY KEY,
    position_id bigint NOT NULL,
    role_id     bigint NOT NULL,
    created_time timestamp NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT uk_aurum_position_role UNIQUE (position_id, role_id)
);
COMMENT ON TABLE aurum_position_role IS '岗位角色关联表';

CREATE TABLE IF NOT EXISTS aurum_user_position (
    id            bigint GENERATED BY DEFAULT AS IDENTITY PRIMARY KEY,
    user_id       bigint NOT NULL,
    position_id   bigint NOT NULL,
    is_primary    smallint NOT NULL DEFAULT 0,
    created_time  timestamp NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT uk_aurum_user_position UNIQUE (user_id, position_id)
);
CREATE INDEX IF NOT EXISTS idx_aurum_user_position_user ON aurum_user_position (user_id);
COMMENT ON TABLE aurum_user_position IS '用户岗位关联表（主岗位唯一，兼任多值）';

CREATE TABLE IF NOT EXISTS aurum_user_dept (
    id           bigint GENERATED BY DEFAULT AS IDENTITY PRIMARY KEY,
    user_id      bigint NOT NULL,
    dept_id      bigint NOT NULL,
    is_primary   smallint NOT NULL DEFAULT 0,
    created_time timestamp NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT uk_aurum_user_dept UNIQUE (user_id, dept_id)
);
COMMENT ON TABLE aurum_user_dept IS '用户兼任部门表';
