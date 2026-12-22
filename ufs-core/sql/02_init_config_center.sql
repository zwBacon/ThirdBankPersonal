-- =====================================================================
-- 配置中心 · 初始化数据
-- 依赖：01_config_center_schema.sql
-- 内容：业务中心、机构、部门、角色、超级管理员、字典类型与字典项
-- 说明：
--   1. 超级管理员 AurumMG / B9JHji$Hsx7127%T（BCrypt），无限权限；
--   2. 权限与菜单由服务启动扫描生成，脚本只建立角色；
--      启动扫描完成后会自动为超管授予全部权限，为各中心管理员授予本中心权限；
--   3. 机构、部门、角色、用户四者通过 app_code / main_org_id / main_dept_id / aurum_user_role 绑定。
-- =====================================================================

-- ---------------------------------------------------------------------
-- 业务中心
-- ---------------------------------------------------------------------
INSERT INTO aurum_app (id, app_code, app_name, app_type, home_route, sort_no, status)
VALUES
    (1, 'PLATFORM',    '平台管理',     'PLATFORM', 'dashboard',        1, 'ENABLED'),
    (2, 'PRODUCT',     '产品中心',     'BUSINESS', 'product-board',    2, 'ENABLED'),
    (3, 'DEPOSIT',     '存款中心',     'BUSINESS', NULL,               3, 'ENABLED'),
    (4, 'MARKETING',   '营销中心',     'BUSINESS', NULL,               4, 'ENABLED'),
    (5, 'REGULATORY',  '监管报送中心', 'BUSINESS', NULL,               5, 'ENABLED'),
    (6, 'CONFIG',      '配置中心',     'BUSINESS', 'config-overview',  6, 'ENABLED'),
    (7, 'DISCLOSURE',  '披露调度平台', 'BUSINESS', NULL,               7, 'ENABLED');

-- ---------------------------------------------------------------------
-- 机构（每个业务中心一个机构，统一挂在总行下）
-- ---------------------------------------------------------------------
INSERT INTO aurum_org (id, org_code, org_name, short_name, app_code, org_type, org_level, parent_id, sort_no) VALUES
    (1, 'ORG-HQ',         '总行',           '总行',     'PLATFORM',   'HEAD_OFFICE', 1, 0, 1),
    (2, 'ORG-PRODUCT',    '总行产品中心',   '产品中心', 'PRODUCT',    'CENTER',      2, 1, 2),
    (3, 'ORG-DEPOSIT',    '总行存款中心',   '存款中心', 'DEPOSIT',    'CENTER',      2, 1, 3),
    (4, 'ORG-MARKETING',  '总行营销中心',   '营销中心', 'MARKETING',  'CENTER',      2, 1, 4),
    (5, 'ORG-REGULATORY', '总行监管报送中心','报送中心', 'REGULATORY', 'CENTER',      2, 1, 5),
    (6, 'ORG-CONFIG',     '总行配置中心',   '配置中心', 'CONFIG',     'CENTER',      2, 1, 6),
    (7, 'ORG-DISCLOSURE', '总行披露调度平台','调度平台', 'DISCLOSURE', 'CENTER',      2, 1, 7);

-- ---------------------------------------------------------------------
-- 部门（每个中心下设 3 个部门）
-- ---------------------------------------------------------------------
INSERT INTO aurum_dept (id, dept_code, dept_name, app_code, org_id, parent_id, dept_type, sort_no) VALUES
    (100, 'DEPT-HQ-GA',          '综合管理部',       'PLATFORM',   1, 0, 'MANAGEMENT', 1),
    (101, 'DEPT-PRODUCT-GA',     '综合管理部',       'PRODUCT',    2, 0, 'MANAGEMENT', 1),
    (102, 'DEPT-PRODUCT-BIZ',    '产品研发部',       'PRODUCT',    2, 0, 'BUSINESS',   2),
    (103, 'DEPT-PRODUCT-OPS',    '产品运营部',       'PRODUCT',    2, 0, 'OPERATION',  3),
    (111, 'DEPT-DEPOSIT-GA',     '综合管理部',       'DEPOSIT',    3, 0, 'MANAGEMENT', 1),
    (112, 'DEPT-DEPOSIT-BIZ',    '存款业务部',       'DEPOSIT',    3, 0, 'BUSINESS',   2),
    (113, 'DEPT-DEPOSIT-OPS',    '存款运营部',       'DEPOSIT',    3, 0, 'OPERATION',  3),
    (121, 'DEPT-MARKETING-GA',   '综合管理部',       'MARKETING',  4, 0, 'MANAGEMENT', 1),
    (122, 'DEPT-MARKETING-BIZ',  '营销策划部',       'MARKETING',  4, 0, 'BUSINESS',   2),
    (123, 'DEPT-MARKETING-OPS',  '营销运营部',       'MARKETING',  4, 0, 'OPERATION',  3),
    (131, 'DEPT-REGULATORY-GA',  '综合管理部',       'REGULATORY', 5, 0, 'MANAGEMENT', 1),
    (132, 'DEPT-REGULATORY-BIZ', '监管报送部',       'REGULATORY', 5, 0, 'BUSINESS',   2),
    (133, 'DEPT-REGULATORY-OPS', '报送运营部',       'REGULATORY', 5, 0, 'OPERATION',  3),
    (141, 'DEPT-CONFIG-GA',      '综合管理部',       'CONFIG',     6, 0, 'MANAGEMENT', 1),
    (142, 'DEPT-CONFIG-SEC',     '安全与权限管理部', 'CONFIG',     6, 0, 'BUSINESS',   2),
    (143, 'DEPT-CONFIG-OPS',     '配置运营部',       'CONFIG',     6, 0, 'OPERATION',  3),
    (151, 'DEPT-DISCLOSURE-GA',  '综合管理部',       'DISCLOSURE', 7, 0, 'MANAGEMENT', 1),
    (152, 'DEPT-DISCLOSURE-BIZ', '披露管理部',       'DISCLOSURE', 7, 0, 'BUSINESS',   2),
    (153, 'DEPT-DISCLOSURE-OPS', '调度运营部',       'DISCLOSURE', 7, 0, 'OPERATION',  3);

-- ---------------------------------------------------------------------
-- 角色（超管 + 每中心管理员/操作员）
-- ---------------------------------------------------------------------
INSERT INTO aurum_role (id, role_code, role_name, role_category, app_code, data_scope, status, description, sort_no) VALUES
    (1,  'PLATFORM_SUPER_ADMIN', '超级管理员',         'SYSTEM',   'PLATFORM',   'ALL',  'ENABLED', '平台超级管理员，拥有全部业务中心无限权限', 1),
    (10, 'PRODUCT_ADMIN',        '产品中心管理员',     'BUSINESS', 'PRODUCT',    'ORG',  'ENABLED', '产品中心管理员，拥有本中心全部权限',       10),
    (11, 'PRODUCT_OPERATOR',     '产品中心操作员',     'BUSINESS', 'PRODUCT',    'DEPT', 'ENABLED', '产品中心操作员，拥有本中心页面查看权限',   11),
    (20, 'DEPOSIT_ADMIN',        '存款中心管理员',     'BUSINESS', 'DEPOSIT',    'ORG',  'ENABLED', '存款中心管理员',                           20),
    (21, 'DEPOSIT_OPERATOR',     '存款中心操作员',     'BUSINESS', 'DEPOSIT',    'DEPT', 'ENABLED', '存款中心操作员',                           21),
    (30, 'MARKETING_ADMIN',      '营销中心管理员',     'BUSINESS', 'MARKETING',  'ORG',  'ENABLED', '营销中心管理员',                           30),
    (31, 'MARKETING_OPERATOR',   '营销中心操作员',     'BUSINESS', 'MARKETING',  'DEPT', 'ENABLED', '营销中心操作员',                           31),
    (40, 'REGULATORY_ADMIN',     '监管报送中心管理员', 'BUSINESS', 'REGULATORY', 'ORG',  'ENABLED', '监管报送中心管理员',                       40),
    (41, 'REGULATORY_OPERATOR',  '监管报送中心操作员', 'BUSINESS', 'REGULATORY', 'DEPT', 'ENABLED', '监管报送中心操作员',                       41),
    (50, 'CONFIG_ADMIN',         '配置中心管理员',     'BUSINESS', 'CONFIG',     'ORG',  'ENABLED', '配置中心管理员',                           50),
    (51, 'CONFIG_OPERATOR',      '配置中心操作员',     'BUSINESS', 'CONFIG',     'DEPT', 'ENABLED', '配置中心操作员',                           51),
    (60, 'DISCLOSURE_ADMIN',     '披露调度平台管理员', 'BUSINESS', 'DISCLOSURE', 'ORG',  'ENABLED', '披露调度平台管理员',                       60),
    (61, 'DISCLOSURE_OPERATOR',  '披露调度平台操作员', 'BUSINESS', 'DISCLOSURE', 'DEPT', 'ENABLED', '披露调度平台操作员',                       61);

-- ---------------------------------------------------------------------
-- 超级管理员用户（密码 B9JHji$Hsx7127%T）
-- ---------------------------------------------------------------------
INSERT INTO aurum_user (id, user_code, username, real_name, password_hash, app_code, status,
                        is_super_admin, main_org_id, main_dept_id, employee_no, remark)
VALUES (1, 'U-AURUMMG', 'AurumMG', '系统超级管理员',
        '$2a$10$M0AR3i.nveh4RPVEo85Vu.T.reNsL74enbpcYw3tN5O8K3iOett6G',
        'PLATFORM', 'ENABLED', 1, 1, 100, 'A0001', '初始化超级管理员账号');

INSERT INTO aurum_user_role (id, user_id, role_id) VALUES (1, 1, 1);

-- ---------------------------------------------------------------------
-- 字典类型（配置中心本地维护 + 产品中心远程维护）
-- ---------------------------------------------------------------------
INSERT INTO aurum_dict_type (id, dict_type_code, dict_type_name, app_code, storage_type, status, remark) VALUES
    (1,  'CONFIG_APP_STATUS',        '业务中心状态',   'CONFIG',  'LOCAL',  'ENABLED', '配置中心本地字典'),
    (2,  'CONFIG_ORG_TYPE',          '机构类型',       'CONFIG',  'LOCAL',  'ENABLED', '配置中心本地字典'),
    (3,  'CONFIG_DEPT_TYPE',         '部门类型',       'CONFIG',  'LOCAL',  'ENABLED', '配置中心本地字典'),
    (4,  'CONFIG_USER_STATUS',       '用户状态',       'CONFIG',  'LOCAL',  'ENABLED', '配置中心本地字典'),
    (5,  'CONFIG_ROLE_CATEGORY',     '角色分类',       'CONFIG',  'LOCAL',  'ENABLED', '配置中心本地字典'),
    (6,  'CONFIG_DATA_SCOPE',        '数据权限范围',   'CONFIG',  'LOCAL',  'ENABLED', '配置中心本地字典'),
    (7,  'CONFIG_MENU_TYPE',         '菜单类型',       'CONFIG',  'LOCAL',  'ENABLED', '配置中心本地字典'),
    (8,  'CONFIG_PERMISSION_TYPE',   '权限类型',       'CONFIG',  'LOCAL',  'ENABLED', '配置中心本地字典'),
    (9,  'CONFIG_DICT_STORAGE_TYPE', '字典存储方式',   'CONFIG',  'LOCAL',  'ENABLED', '配置中心本地字典'),
    (10, 'CONFIG_COMMON_STATUS',     '通用启用状态',   'CONFIG',  'LOCAL',  'ENABLED', '配置中心本地字典'),
    (20, 'PRODUCT_STATUS',           '产品状态',       'PRODUCT', 'REMOTE', 'ENABLED', '字典值存储于产品中心库（pdc），由产品中心维护'),
    (21, 'PRODUCT_CATEGORY',         '产品分类',       'PRODUCT', 'REMOTE', 'ENABLED', '字典值存储于产品中心库（pdc），由产品中心维护'),
    (22, 'PRODUCT_RISK_LEVEL',       '风险等级',       'PRODUCT', 'REMOTE', 'ENABLED', '字典值存储于产品中心库（pdc），由产品中心维护'),
    (23, 'PRODUCT_CURRENCY',         '币种',           'PRODUCT', 'REMOTE', 'ENABLED', '字典值存储于产品中心库（pdc），由产品中心维护'),
    (30, 'DEPOSIT_ACCT_STATUS',      '存款账户状态',   'DEPOSIT', 'REMOTE', 'ENABLED', '字典值存储于存款中心库，由存款中心维护');

-- ---------------------------------------------------------------------
-- 字典项（仅 LOCAL）
-- ---------------------------------------------------------------------
INSERT INTO aurum_dict_item (dict_type_code, item_code, item_label, item_value, sort_no) VALUES
    ('CONFIG_APP_STATUS', 'ENABLED',  '启用', 'ENABLED',  1),
    ('CONFIG_APP_STATUS', 'DISABLED', '停用', 'DISABLED', 2),

    ('CONFIG_ORG_TYPE', 'HEAD_OFFICE', '总行',   'HEAD_OFFICE', 1),
    ('CONFIG_ORG_TYPE', 'CENTER',      '业务中心','CENTER',     2),
    ('CONFIG_ORG_TYPE', 'BRANCH',      '分行',   'BRANCH',     3),
    ('CONFIG_ORG_TYPE', 'SUB_BRANCH',  '支行',   'SUB_BRANCH', 4),

    ('CONFIG_DEPT_TYPE', 'MANAGEMENT', '管理部门', 'MANAGEMENT', 1),
    ('CONFIG_DEPT_TYPE', 'BUSINESS',   '业务部门', 'BUSINESS',   2),
    ('CONFIG_DEPT_TYPE', 'OPERATION',  '运营部门', 'OPERATION',  3),

    ('CONFIG_USER_STATUS', 'ENABLED',  '正常', 'ENABLED',  1),
    ('CONFIG_USER_STATUS', 'DISABLED', '停用', 'DISABLED', 2),
    ('CONFIG_USER_STATUS', 'LOCKED',   '锁定', 'LOCKED',   3),

    ('CONFIG_ROLE_CATEGORY', 'SYSTEM',   '系统角色', 'SYSTEM',   1),
    ('CONFIG_ROLE_CATEGORY', 'BUSINESS', '业务角色', 'BUSINESS', 2),

    ('CONFIG_DATA_SCOPE', 'ALL',  '全部数据', 'ALL',  1),
    ('CONFIG_DATA_SCOPE', 'ORG',  '本机构',   'ORG',  2),
    ('CONFIG_DATA_SCOPE', 'DEPT', '本部门',   'DEPT', 3),
    ('CONFIG_DATA_SCOPE', 'SELF', '仅本人',   'SELF', 4),

    ('CONFIG_MENU_TYPE', 'DIRECTORY', '目录', 'DIRECTORY', 1),
    ('CONFIG_MENU_TYPE', 'MENU',      '菜单', 'MENU',      2),

    ('CONFIG_PERMISSION_TYPE', 'DIRECTORY', '目录',   'DIRECTORY', 1),
    ('CONFIG_PERMISSION_TYPE', 'MENU',      '菜单',   'MENU',      2),
    ('CONFIG_PERMISSION_TYPE', 'PAGE',      '页面',   'PAGE',      3),
    ('CONFIG_PERMISSION_TYPE', 'BUTTON',    '按钮',   'BUTTON',    4),
    ('CONFIG_PERMISSION_TYPE', 'API',       '接口',   'API',       5),

    ('CONFIG_DICT_STORAGE_TYPE', 'LOCAL',  '本库存储', 'LOCAL',  1),
    ('CONFIG_DICT_STORAGE_TYPE', 'REMOTE', '业务库存储','REMOTE', 2),

    ('CONFIG_COMMON_STATUS', 'ENABLED',  '启用', 'ENABLED',  1),
    ('CONFIG_COMMON_STATUS', 'DISABLED', '停用', 'DISABLED', 2);

-- ---------------------------------------------------------------------
-- 修正自增序列（显式插入 id 后必须推进）
-- ---------------------------------------------------------------------
SELECT setval(pg_get_serial_sequence('aurum_app', 'id'),        (SELECT COALESCE(MAX(id), 1) FROM aurum_app));
SELECT setval(pg_get_serial_sequence('aurum_org', 'id'),        (SELECT COALESCE(MAX(id), 1) FROM aurum_org));
SELECT setval(pg_get_serial_sequence('aurum_dept', 'id'),       (SELECT COALESCE(MAX(id), 1) FROM aurum_dept));
SELECT setval(pg_get_serial_sequence('aurum_role', 'id'),       (SELECT COALESCE(MAX(id), 1) FROM aurum_role));
SELECT setval(pg_get_serial_sequence('aurum_user', 'id'),       (SELECT COALESCE(MAX(id), 1) FROM aurum_user));
SELECT setval(pg_get_serial_sequence('aurum_user_role', 'id'),  (SELECT COALESCE(MAX(id), 1) FROM aurum_user_role));
SELECT setval(pg_get_serial_sequence('aurum_dict_type', 'id'),  (SELECT COALESCE(MAX(id), 1) FROM aurum_dict_type));
SELECT setval(pg_get_serial_sequence('aurum_dict_item', 'id'),  (SELECT COALESCE(MAX(id), 1) FROM aurum_dict_item));
