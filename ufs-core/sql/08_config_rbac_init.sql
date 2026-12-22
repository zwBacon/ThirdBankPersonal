-- =====================================================================
-- 配置中心 · RBAC 初始化数据（global_config_center 库）
-- 依赖：01、02、07 脚本；幂等，可重复执行
-- 内容：1 总行 + 3 分行 + 3 支行 + 2 专营机构，部门/岗位/角色/用户，
--       系统管理员 approval_enabled=否，审批类角色与审批用户具备资格
-- =====================================================================

-- ---------------------------------------------------------------------
-- 一、机构：总行 / 分行 / 支行 / 专营机构
-- ---------------------------------------------------------------------
UPDATE aurum_org SET org_type = 'SPECIALIZED', approval_enabled = 1
WHERE org_code <> 'ORG-HQ' AND org_type = 'BRANCH';

UPDATE aurum_org SET approval_enabled = 1 WHERE org_code = 'ORG-HQ';

INSERT INTO aurum_org (org_code, org_name, short_name, app_code, org_type, org_level,
                       parent_id, parent_org_id, approval_enabled, status, sort_no)
SELECT v.code, v.name, v.short_name, 'PLATFORM', v.type, v.level,
       COALESCE(p.id, 0), p.id, 1, 'ACTIVE', v.sort
FROM (VALUES
    ('ORG-BRANCH-01', '北京分行', '京分', 'BRANCH', 2, 'ORG-HQ', 11),
    ('ORG-BRANCH-02', '上海分行', '沪分', 'BRANCH', 2, 'ORG-HQ', 12),
    ('ORG-BRANCH-03', '深圳分行', '深分', 'BRANCH', 2, 'ORG-HQ', 13),
    ('ORG-SUB-0101', '北京朝阳支行', '朝阳支行', 'SUB_BRANCH', 3, 'ORG-BRANCH-01', 21),
    ('ORG-SUB-0201', '上海浦东支行', '浦东支行', 'SUB_BRANCH', 3, 'ORG-BRANCH-02', 22),
    ('ORG-SUB-0301', '深圳南山支行', '南山支行', 'SUB_BRANCH', 3, 'ORG-BRANCH-03', 23),
    ('ORG-SPEC-01', '理财专营机构', '理财专营', 'SPECIALIZED', 2, 'ORG-HQ', 31),
    ('ORG-SPEC-02', '信用卡专营机构', '信用卡专营', 'SPECIALIZED', 2, 'ORG-HQ', 32)
) AS v(code, name, short_name, type, level, parent_code, sort)
LEFT JOIN aurum_org p ON p.org_code = v.parent_code AND p.is_deleted = 0
WHERE NOT EXISTS (SELECT 1 FROM aurum_org o WHERE o.org_code = v.code AND o.is_deleted = 0);

UPDATE aurum_org o SET org_path = '/' || o.id
WHERE o.parent_org_id IS NULL AND (o.org_path IS NULL OR o.org_path = '');
UPDATE aurum_org o SET org_path = p.org_path || '/' || o.id
FROM aurum_org p WHERE o.parent_org_id = p.id AND p.app_code = o.app_code;
UPDATE aurum_org o SET org_path = p.org_path || '/' || o.id
FROM aurum_org p WHERE o.parent_org_id = p.id;

-- ---------------------------------------------------------------------
-- 二、部门：总行审批部门 + 分行/支行部门
-- ---------------------------------------------------------------------
INSERT INTO aurum_dept (dept_code, dept_name, app_code, org_id, parent_id, dept_type,
                        approval_enabled, status, sort_no)
SELECT v.code, v.name, 'PLATFORM', o.id, 0, v.type, v.approval, 'ACTIVE', v.sort
FROM (VALUES
    ('DEPT-HQ-PRODUCT', '产品管理部', 'ORG-HQ', 'BUSINESS', 1, 1),
    ('DEPT-HQ-RISK',    '风险管理部', 'ORG-HQ', 'FUNCTION', 1, 2),
    ('DEPT-HQ-COMP',    '合规管理部', 'ORG-HQ', 'FUNCTION', 1, 3),
    ('DEPT-BJ-GA',      '北京分行综合管理部', 'ORG-BRANCH-01', 'FUNCTION', 1, 1),
    ('DEPT-BJ-BIZ',     '北京分行公司业务部', 'ORG-BRANCH-01', 'BUSINESS', 1, 2),
    ('DEPT-SH-GA',      '上海分行综合管理部', 'ORG-BRANCH-02', 'FUNCTION', 1, 1),
    ('DEPT-SH-BIZ',     '上海分行公司业务部', 'ORG-BRANCH-02', 'BUSINESS', 1, 2),
    ('DEPT-SZ-GA',      '深圳分行综合管理部', 'ORG-BRANCH-03', 'FUNCTION', 1, 1),
    ('DEPT-SZ-BIZ',     '深圳分行公司业务部', 'ORG-BRANCH-03', 'BUSINESS', 1, 2),
    ('DEPT-SUB-CY',     '朝阳支行营业部',     'ORG-SUB-0101', 'BUSINESS', 1, 1),
    ('DEPT-SUB-PD',     '浦东支行营业部',     'ORG-SUB-0201', 'BUSINESS', 1, 1),
    ('DEPT-SUB-NS',     '南山支行营业部',     'ORG-SUB-0301', 'BUSINESS', 1, 1),
    ('DEPT-SPEC-LC',    '理财专营事业部',     'ORG-SPEC-01', 'SPECIALIZED', 1, 1),
    ('DEPT-SPEC-XY',    '信用卡专营事业部',   'ORG-SPEC-02', 'SPECIALIZED', 1, 1)
) AS v(code, name, org_code, type, approval, sort)
JOIN aurum_org o ON o.org_code = v.org_code AND o.is_deleted = 0
WHERE NOT EXISTS (SELECT 1 FROM aurum_dept d WHERE d.dept_code = v.code AND d.is_deleted = 0);

UPDATE aurum_dept SET approval_enabled = 1

WHERE org_id = (SELECT id FROM aurum_org WHERE org_code = 'ORG-HQ' AND is_deleted = 0);

-- ---------------------------------------------------------------------
-- 三、岗位（归属部门）
-- ---------------------------------------------------------------------
INSERT INTO aurum_position (position_code, position_name, dept_id, position_level,
                            approval_enabled, status, sort_no, description)
SELECT v.code, v.name, d.id, v.level, v.approval, 'ACTIVE', v.sort, v.description
FROM (VALUES
    ('POS-HQ-PM',    '产品经理岗',   'DEPT-HQ-PRODUCT', 'P5', 1, 1, '产品准入初审'),
    ('POS-HQ-INV',   '投资经理岗',   'DEPT-HQ-PRODUCT', 'P5', 1, 2, '发行准入初审'),
    ('POS-HQ-RISK',  '风险经理岗',   'DEPT-HQ-RISK',    'P6', 1, 3, '风险复核'),
    ('POS-HQ-COMP',  '合规经理岗',   'DEPT-HQ-COMP',    'P6', 1, 4, '合规终审'),
    ('POS-BJ-CUST',  '客户经理岗',   'DEPT-BJ-BIZ',     'P4', 1, 5, '分行客户经理'),
    ('POS-SH-CUST',  '客户经理岗',   'DEPT-SH-BIZ',     'P4', 1, 6, '分行客户经理'),
    ('POS-SZ-CUST',  '客户经理岗',   'DEPT-SZ-BIZ',     'P4', 1, 7, '分行客户经理'),
    ('POS-CONFIG-ADMIN', '配置管理岗', 'DEPT-CONFIG-SEC', 'P5', 0, 8, '配置中心管理岗'),
    ('POS-HQ-GA',    '综合管理岗',   'DEPT-HQ-GA',      'P3', 0, 9, '总行综合管理')
) AS v(code, name, dept_code, level, approval, sort, description)
JOIN aurum_dept d ON d.dept_code = v.dept_code AND d.is_deleted = 0
WHERE NOT EXISTS (SELECT 1 FROM aurum_position p WHERE p.position_code = v.code AND p.is_deleted = 0);

-- ---------------------------------------------------------------------
-- 四、角色：系统管理员 / 审批类 / 配置类 / 通用类
-- ---------------------------------------------------------------------
INSERT INTO aurum_role (role_code, role_name, role_category, role_type, app_code, data_scope,
                        approval_enabled, status, description, sort_no)
SELECT v.code, v.name, v.category, v.type, 'PLATFORM', v.scope, v.approval, 'ACTIVE', v.description, v.sort
FROM (VALUES
    ('SYS_ADMIN',             '系统管理员',       'CONFIG',   'SYSTEM',   'ALL',           0, '配置中心系统管理员，不参与业务审批', 1),
    ('PRODUCT_MANAGER',       '产品经理',         'APPROVAL', 'BUSINESS', 'ORG',           1, '研发/发行准入初审',                 20),
    ('INVESTMENT_MANAGER',    '投资经理',         'APPROVAL', 'BUSINESS', 'ORG',           1, '发行准入初审',                     21),
    ('RISK_MANAGER',          '风险经理',         'APPROVAL', 'BUSINESS', 'ORG',           1, '风险复核',                         22),
    ('COMPLIANCE_MANAGER',    '合规经理',         'APPROVAL', 'BUSINESS', 'ALL',           1, '合规终审',                         23),
    ('BRANCH_MANAGER',        '分行行长',         'APPROVAL', 'BUSINESS', 'ORG_AND_SUB',   1, '分支机构审批',                     24),
    ('PRODUCT_OPERATOR',      '产品运营',         'GENERAL',  'BUSINESS', 'DEPT',          0, '产品中心操作员',                   30),
    ('CONFIG_OPERATOR',       '配置运维',         'GENERAL',  'BUSINESS', 'DEPT',          0, '配置中心操作员',                   31)
) AS v(code, name, category, type, scope, approval, description, sort)
WHERE NOT EXISTS (SELECT 1 FROM aurum_role r WHERE r.role_code = v.code AND r.is_deleted = 0);

UPDATE aurum_role SET role_type = 'SYSTEM', role_category = 'CONFIG', approval_enabled = 0
WHERE role_code IN ('PLATFORM_SUPER_ADMIN', 'SYS_ADMIN');
UPDATE aurum_role SET role_category = 'CONFIG', approval_enabled = 0
WHERE role_code IN ('CONFIG_ADMIN', 'CONFIG_OPERATOR');
UPDATE aurum_role SET role_category = 'APPROVAL', approval_enabled = 1
WHERE role_code IN ('PRODUCT_MANAGER', 'INVESTMENT_MANAGER', 'RISK_MANAGER', 'COMPLIANCE_MANAGER', 'BRANCH_MANAGER');
UPDATE aurum_role SET role_category = 'GENERAL', approval_enabled = 0
WHERE role_code NOT IN ('PLATFORM_SUPER_ADMIN', 'SYS_ADMIN', 'CONFIG_ADMIN', 'CONFIG_OPERATOR',
                        'PRODUCT_MANAGER', 'INVESTMENT_MANAGER', 'RISK_MANAGER', 'COMPLIANCE_MANAGER', 'BRANCH_MANAGER');

-- ---------------------------------------------------------------------
-- 五、岗位 - 角色
-- ---------------------------------------------------------------------
INSERT INTO aurum_position_role (position_id, role_id)
SELECT p.id, r.id
FROM (VALUES
    ('POS-HQ-PM', 'PRODUCT_MANAGER'),
    ('POS-HQ-INV', 'INVESTMENT_MANAGER'),
    ('POS-HQ-RISK', 'RISK_MANAGER'),
    ('POS-HQ-COMP', 'COMPLIANCE_MANAGER'),
    ('POS-BJ-CUST', 'PRODUCT_MANAGER'),
    ('POS-SH-CUST', 'PRODUCT_MANAGER'),
    ('POS-SZ-CUST', 'PRODUCT_MANAGER'),
    ('POS-CONFIG-ADMIN', 'CONFIG_OPERATOR')
) AS v(position_code, role_code)
JOIN aurum_position p ON p.position_code = v.position_code AND p.is_deleted = 0
JOIN aurum_role r ON r.role_code = v.role_code AND r.is_deleted = 0
WHERE NOT EXISTS (
    SELECT 1 FROM aurum_position_role pr WHERE pr.position_id = p.id AND pr.role_id = r.id
);

-- ---------------------------------------------------------------------
-- 六、用户（系统管理员 + 审批类用户 + 分支行用户）
-- ---------------------------------------------------------------------
UPDATE aurum_user SET approval_enabled = 0, user_type = 'SYSTEM'
WHERE username = 'AurumMG';

INSERT INTO aurum_user (user_code, username, real_name, password_hash, app_code, status,
                        is_super_admin, main_org_id, main_dept_id, main_position_id,
                        approval_enabled, user_type, employee_no, mobile, email, remark)
SELECT 'U-' || UPPER(v.username), v.username, v.name,
       '$2a$10$M0AR3i.nveh4RPVEo85Vu.T.reNsL74enbpcYw3tN5O8K3iOett6G',
       'PLATFORM', 'ACTIVE', 0, d.org_id, d.id, p.id,
       v.approval, 'EMPLOYEE', v.employee_no, v.mobile, v.email, v.description
FROM (VALUES
    ('pm01',   '产品经理01',   'E10001', 'DEPT-HQ-PRODUCT', 'POS-HQ-PM',   1, '13800000001', 'pm01@aurum.com',   '研发准入初审'),
    ('inv01',  '投资经理01',   'E10002', 'DEPT-HQ-PRODUCT', 'POS-HQ-INV',  1, '13800000002', 'inv01@aurum.com',  '发行准入初审'),
    ('risk01', '风险经理01',   'E10003', 'DEPT-HQ-RISK',    'POS-HQ-RISK', 1, '13800000003', 'risk01@aurum.com', '风险复核'),
    ('comp01', '合规经理01',   'E10004', 'DEPT-HQ-COMP',    'POS-HQ-COMP', 1, '13800000004', 'comp01@aurum.com', '合规终审'),
    ('bj01',   '北京分行客户经理', 'E10005', 'DEPT-BJ-BIZ', 'POS-BJ-CUST', 1, '13800000005', 'bj01@aurum.com',   '分行审批人'),
    ('sh01',   '上海分行客户经理', 'E10006', 'DEPT-SH-BIZ', 'POS-SH-CUST', 1, '13800000006', 'sh01@aurum.com',   '分行审批人'),
    ('sz01',   '深圳分行客户经理', 'E10007', 'DEPT-SZ-BIZ', 'POS-SZ-CUST', 1, '13800000007', 'sz01@aurum.com',   '分行审批人'),
    ('config01', '配置管理员01', 'E10008', 'DEPT-CONFIG-SEC', 'POS-CONFIG-ADMIN', 0, '13800000008', 'config01@aurum.com', '配置中心操作')
) AS v(username, name, employee_no, dept_code, position_code, approval, mobile, email, description)
JOIN aurum_dept d ON d.dept_code = v.dept_code AND d.is_deleted = 0
JOIN aurum_position p ON p.position_code = v.position_code AND p.is_deleted = 0
WHERE NOT EXISTS (SELECT 1 FROM aurum_user u WHERE u.username = v.username AND u.is_deleted = 0);

-- 系统管理员角色
INSERT INTO aurum_user_role (user_id, role_id)
SELECT u.id, r.id
FROM aurum_user u JOIN aurum_role r ON r.role_code = 'SYS_ADMIN' AND r.is_deleted = 0
WHERE u.username = 'AurumMG'
  AND NOT EXISTS (SELECT 1 FROM aurum_user_role ur WHERE ur.user_id = u.id AND ur.role_id = r.id);

-- 审批类用户角色
INSERT INTO aurum_user_role (user_id, role_id)
SELECT u.id, r.id
FROM (VALUES
    ('pm01', 'PRODUCT_MANAGER'),
    ('inv01', 'INVESTMENT_MANAGER'),
    ('risk01', 'RISK_MANAGER'),
    ('comp01', 'COMPLIANCE_MANAGER'),
    ('bj01', 'PRODUCT_MANAGER'),
    ('sh01', 'PRODUCT_MANAGER'),
    ('sz01', 'PRODUCT_MANAGER'),
    ('config01', 'CONFIG_OPERATOR')
) AS v(username, role_code)
JOIN aurum_user u ON u.username = v.username AND u.is_deleted = 0
JOIN aurum_role r ON r.role_code = v.role_code AND r.is_deleted = 0
WHERE NOT EXISTS (SELECT 1 FROM aurum_user_role ur WHERE ur.user_id = u.id AND ur.role_id = r.id);

-- 主岗位绑定
INSERT INTO aurum_user_position (user_id, position_id, is_primary)
SELECT u.id, p.id, 1
FROM aurum_user u
JOIN aurum_position p ON p.id = u.main_position_id
WHERE u.main_position_id IS NOT NULL
  AND NOT EXISTS (SELECT 1 FROM aurum_user_position up WHERE up.user_id = u.id AND up.position_id = p.id);

-- 主部门绑定
INSERT INTO aurum_user_dept (user_id, dept_id, is_primary)
SELECT u.id, u.main_dept_id, 1
FROM aurum_user u
WHERE u.main_dept_id IS NOT NULL
  AND NOT EXISTS (SELECT 1 FROM aurum_user_dept ud WHERE ud.user_id = u.id AND ud.dept_id = u.main_dept_id);

-- ---------------------------------------------------------------------
-- 七、字典项（对齐新枚举）
-- ---------------------------------------------------------------------
DELETE FROM aurum_dict_item WHERE dict_type_code IN (
    'CONFIG_ORG_TYPE', 'CONFIG_DEPT_TYPE', 'CONFIG_USER_STATUS',
    'CONFIG_ROLE_CATEGORY', 'CONFIG_DATA_SCOPE', 'CONFIG_COMMON_STATUS'
);

INSERT INTO aurum_dict_item (dict_type_code, item_code, item_label, item_value, sort_no) VALUES
    ('CONFIG_ORG_TYPE', 'HEAD_OFFICE', '总行',     'HEAD_OFFICE', 1),
    ('CONFIG_ORG_TYPE', 'BRANCH',      '分行',     'BRANCH',      2),
    ('CONFIG_ORG_TYPE', 'SUB_BRANCH',  '支行',     'SUB_BRANCH',  3),
    ('CONFIG_ORG_TYPE', 'SPECIALIZED', '专营机构', 'SPECIALIZED', 4),

    ('CONFIG_DEPT_TYPE', 'BUSINESS',    '业务部门', 'BUSINESS',    1),
    ('CONFIG_DEPT_TYPE', 'FUNCTION',    '职能部门', 'FUNCTION',    2),
    ('CONFIG_DEPT_TYPE', 'SPECIALIZED', '专营部门', 'SPECIALIZED', 3),

    ('CONFIG_USER_STATUS', 'ACTIVE',   '启用', 'ACTIVE',   1),
    ('CONFIG_USER_STATUS', 'DISABLED', '停用', 'DISABLED', 2),
    ('CONFIG_USER_STATUS', 'LOCKED',   '锁定', 'LOCKED',   3),
    ('CONFIG_USER_STATUS', 'EXPIRED',  '过期', 'EXPIRED',  4),

    ('CONFIG_ROLE_CATEGORY', 'CONFIG',   '配置类', 'CONFIG',   1),
    ('CONFIG_ROLE_CATEGORY', 'APPROVAL', '审批类', 'APPROVAL', 2),
    ('CONFIG_ROLE_CATEGORY', 'GENERAL',  '通用类', 'GENERAL',  3),

    ('CONFIG_DATA_SCOPE', 'ALL',          '全行',         'ALL',          1),
    ('CONFIG_DATA_SCOPE', 'ORG_AND_SUB',  '本机构及下级', 'ORG_AND_SUB',  2),
    ('CONFIG_DATA_SCOPE', 'ORG',          '本机构',       'ORG',          3),
    ('CONFIG_DATA_SCOPE', 'DEPT_AND_SUB', '本部门及下级', 'DEPT_AND_SUB', 4),
    ('CONFIG_DATA_SCOPE', 'DEPT',         '本部门',       'DEPT',         5),
    ('CONFIG_DATA_SCOPE', 'SELF',         '本人',         'SELF',         6),
    ('CONFIG_DATA_SCOPE', 'CUSTOM',       '自定义',       'CUSTOM',       7),

    ('CONFIG_COMMON_STATUS', 'DRAFT',    '草稿', 'DRAFT',    1),
    ('CONFIG_COMMON_STATUS', 'ACTIVE',   '启用', 'ACTIVE',   2),
    ('CONFIG_COMMON_STATUS', 'DISABLED', '停用', 'DISABLED', 3);

-- ---------------------------------------------------------------------
-- 八、岗位管理菜单
-- ---------------------------------------------------------------------
DELETE FROM aurum_menu WHERE menu_code = 'config-positions';

INSERT INTO aurum_menu (menu_code, menu_name, menu_type, app_code, parent_code, route_name,
                        route_path, component, icon, permission_code, sort_no, visible, source, status)
VALUES ('config-positions', '岗位管理', 'MENU', 'CONFIG', NULL, 'config-positions',
        '/config/positions', 'config-center/views/ConfigPositionView', 'team', NULL, 3, 1, 'MANUAL', 'ENABLED');
