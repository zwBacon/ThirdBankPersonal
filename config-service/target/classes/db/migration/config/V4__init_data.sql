-- =====================================================================
-- 配置中心 · 初始化数据（数据库：ydbank_config）
-- 版本：V4
-- 依据：docs/spec/13-appendix-init.md 附录 D（第 1~7 项）、docs/spec/07-org.md、
--       docs/spec/08-menu-perm.md、docs/spec/09-platform.md、docs/spec/10-product.md
-- 说明：
--   1. 初始化数据使用固定小整数 ID，避免与运行时雪花 ID 冲突；
--   2. 内置账号初始口令为 Ydbank@123456，密码以 BCrypt 存储，且均置首登标志；
--   3. 权限资源由服务启动扫描注解自动注册，不在脚本中写入；
--   4. 附录 D 第 8 项（产品类型、字段定义、附件类型）属产品库，见 product-service V3 脚本。
-- =====================================================================

-- ---------------------------------------------------------------------
-- 1. 模块注册（附录 D-1）
-- ---------------------------------------------------------------------
INSERT INTO sys_module (id, module_code, module_name, service_name, sort_no, status) VALUES
(1001, 'CONFIG',    '配置中心',   'config-service',    10, 'ENABLED'),
(1002, 'IAM',       '统一认证',   'iam-service',       20, 'ENABLED'),
(1003, 'PRODUCT',   '产品中心',   'product-service',   30, 'ENABLED'),
(1004, 'DEPOSIT',   '存款中心',   'deposit-service',   40, 'ENABLED'),
(1005, 'MARKETING', '营销中心',   'marketing-service', 50, 'ENABLED'),
(1006, 'REPORT',    '监管报送',   'report-service',    60, 'ENABLED'),
(1007, 'BATCH',     '批量调度',   'batch-service',     70, 'ENABLED');

-- ---------------------------------------------------------------------
-- 2. 组织：云盾银行总行 → 信息科技部（附录 D-2）
-- ---------------------------------------------------------------------
INSERT INTO sys_org (id, org_code, org_name, org_type, parent_id, org_path, org_level, sort_no, status, remark) VALUES
(2001, 'YDBANK', '云盾银行总行', 'INTERNAL', NULL, '/2001', 1, 10, 'ENABLED', '初始化内置机构');

INSERT INTO sys_dept (id, dept_code, dept_name, org_id, sort_no, status, remark) VALUES
(2101, 'DEPT_IT', '信息科技部', 2001, 10, 'ENABLED', '初始化内置部门');

-- ---------------------------------------------------------------------
-- 3. 角色与岗位（附录 D-3）
-- ---------------------------------------------------------------------
INSERT INTO sys_role (id, role_code, role_name, role_type, super_admin_flag, status, remark) VALUES
(2201, 'SUPER_ADMIN',  '超级管理员', 'SYSTEM', 1, 'ENABLED', '内置角色，不可编辑、停用、删除，全局唯一'),
(2202, 'SYSTEM_ADMIN', '系统管理员', 'SYSTEM', 0, 'ENABLED', '内置角色，备份管理员，具备应急通道能力');

INSERT INTO sys_position (id, position_code, position_name, org_id, dept_id, role_id, sort_no, status) VALUES
(2301, 'POS_SUPER_ADMIN',  '超级管理员岗', 2001, 2101, 2201, 10, 'ENABLED'),
(2302, 'POS_SYSTEM_ADMIN', '系统管理员岗', 2001, 2101, 2202, 20, 'ENABLED');

-- ---------------------------------------------------------------------
-- 4. 内置账号（附录 D-4）
--    初始口令 Ydbank@123456（BCrypt），首次登录强制修改
-- ---------------------------------------------------------------------
INSERT INTO sys_user (id, username, password, real_name, org_id, dept_id, position_id, role_id,
                      status, first_login_flag, approval_enabled, super_admin_flag, remark) VALUES
(2401, 'admin',  '$2a$10$jYGyEwIPt02EIaf2/71gNu4MNvmViJk3Oadh3ogYbBsn0rHucKTVq', '超级管理员',
 2001, 2101, 2301, 2201, 'ENABLED', 1, 0, 1, '开发与初始化使用，不发放业务人员，须限制内网 IP 访问'),
(2402, 'system', '$2a$10$jYGyEwIPt02EIaf2/71gNu4MNvmViJk3Oadh3ogYbBsn0rHucKTVq', '系统管理员',
 2001, 2101, 2302, 2202, 'ENABLED', 1, 0, 0, '备份管理员，具备应急通道能力');

-- ---------------------------------------------------------------------
-- 5. 完整菜单树（附录 D-5）
--    CONFIG：机构、部门、岗位、角色、用户、菜单、权限、平台能力
-- ---------------------------------------------------------------------
INSERT INTO sys_menu (id, module_code, parent_id, menu_code, menu_name, menu_type, route_path, visible, build_status, sort_no, status) VALUES
(3001, 'CONFIG', NULL, 'CONFIG_ROOT',              '配置中心',         'CATALOG', '/config',                          1, 'ENABLED',  10, 'ENABLED'),
(3002, 'CONFIG', 3001, 'CONFIG_ORG',               '组织机构',         'CATALOG', '/config/org',                      1, 'ENABLED',  10, 'ENABLED'),
(3003, 'CONFIG', 3002, 'CONFIG_ORG_ORG',           '机构管理',         'PAGE',    '/config/org/org',                  1, 'ENABLED',  10, 'ENABLED'),
(3004, 'CONFIG', 3002, 'CONFIG_ORG_DEPT',          '部门管理',         'PAGE',    '/config/org/dept',                 1, 'ENABLED',  20, 'ENABLED'),
(3005, 'CONFIG', 3002, 'CONFIG_ORG_POSITION',      '岗位管理',         'PAGE',    '/config/org/position',             1, 'ENABLED',  30, 'ENABLED'),
(3006, 'CONFIG', 3002, 'CONFIG_ORG_ROLE',          '角色管理',         'PAGE',    '/config/org/role',                 1, 'ENABLED',  40, 'ENABLED'),
(3007, 'CONFIG', 3002, 'CONFIG_ORG_USER',          '用户管理',         'PAGE',    '/config/org/user',                 1, 'ENABLED',  50, 'ENABLED'),
(3008, 'CONFIG', 3001, 'CONFIG_PERM',              '菜单权限',         'CATALOG', '/config/perm',                     1, 'ENABLED',  20, 'ENABLED'),
(3009, 'CONFIG', 3008, 'CONFIG_PERM_MENU',         '菜单管理',         'PAGE',    '/config/perm/menu',                1, 'ENABLED',  10, 'ENABLED'),
(3010, 'CONFIG', 3008, 'CONFIG_PERM_PERMISSION',   '权限管理',         'PAGE',    '/config/perm/permission',          1, 'ENABLED',  20, 'ENABLED'),
(3011, 'CONFIG', 3001, 'CONFIG_PLATFORM',          '平台能力',         'CATALOG', '/config/platform',                 1, 'ENABLED',  30, 'ENABLED'),
(3012, 'CONFIG', 3011, 'CONFIG_PLATFORM_APPROVAL_FLOW',     '审批流模板配置', 'PAGE', '/config/platform/approval-flow',     1, 'ENABLED', 10, 'ENABLED'),
(3013, 'CONFIG', 3011, 'CONFIG_PLATFORM_APPROVAL_TASK',     '待审批任务',     'PAGE', '/config/platform/approval-task',     1, 'ENABLED', 20, 'ENABLED'),
(3014, 'CONFIG', 3011, 'CONFIG_PLATFORM_APPROVAL_HISTORY',  '审批历史',       'PAGE', '/config/platform/approval-history',  1, 'ENABLED', 30, 'ENABLED'),
(3015, 'CONFIG', 3011, 'CONFIG_PLATFORM_APPROVAL_DELEGATE', '审批委托',       'PAGE', '/config/platform/approval-delegate', 1, 'ENABLED', 40, 'ENABLED'),
(3016, 'CONFIG', 3011, 'CONFIG_PLATFORM_FILE',              '文件柜',         'PAGE', '/config/platform/file',              1, 'ENABLED', 50, 'ENABLED'),
(3017, 'CONFIG', 3011, 'CONFIG_PLATFORM_DICT',              '字典管理',       'PAGE', '/config/platform/dict',              1, 'ENABLED', 60, 'ENABLED'),
(3018, 'CONFIG', 3011, 'CONFIG_PLATFORM_PARAM',             '参数管理',       'PAGE', '/config/platform/param',             1, 'ENABLED', 70, 'ENABLED'),
(3019, 'CONFIG', 3011, 'CONFIG_PLATFORM_CALENDAR',          '工作日管理',     'PAGE', '/config/platform/calendar',          1, 'ENABLED', 80, 'ENABLED'),
(3020, 'CONFIG', 3001, 'CONFIG_AUDIT',             '操作审计',         'PAGE',    '/config/audit',                    1, 'ENABLED',  40, 'ENABLED');

-- PRODUCT：产品中心菜单树（docs/spec/10-product.md 11.1）
INSERT INTO sys_menu (id, module_code, parent_id, menu_code, menu_name, menu_type, route_path, visible, build_status, sort_no, status) VALUES
(3101, 'PRODUCT', NULL, 'PRODUCT_DASHBOARD',            '产品看板',   'CATALOG', '/product/dashboard',                 1, 'ENABLED',  10, 'ENABLED'),
(3102, 'PRODUCT', 3101, 'PRODUCT_DASHBOARD_BOARD',      '产品看板',   'PAGE',    '/product/dashboard/board',           1, 'ENABLED',  10, 'ENABLED'),
(3103, 'PRODUCT', 3101, 'PRODUCT_DASHBOARD_SALE_VIEW',  '可售产品视图', 'PAGE',  '/product/dashboard/sale-view',       1, 'ENABLED',  20, 'ENABLED'),
(3104, 'PRODUCT', NULL, 'PRODUCT_LEDGER',               '产品台账',   'PAGE',    '/product/ledger',                    1, 'ENABLED',  20, 'ENABLED'),
(3105, 'PRODUCT', NULL, 'PRODUCT_CREATE',               '产品创建',   'CATALOG', '/product/create',                    1, 'ENABLED',  30, 'ENABLED'),
(3106, 'PRODUCT', 3105, 'PRODUCT_CREATE_TEMPLATE',      '产品模板',   'PAGE',    '/product/create/template',           1, 'BUILDING', 10, 'ENABLED'),
(3107, 'PRODUCT', 3105, 'PRODUCT_CREATE_CATALOG',       '产品目录',   'PAGE',    '/product/create/catalog',            1, 'BUILDING', 20, 'ENABLED'),
(3108, 'PRODUCT', 3105, 'PRODUCT_CREATE_NEW',           '新建产品',   'PAGE',    '/product/create/new',                1, 'ENABLED',  30, 'ENABLED'),
(3109, 'PRODUCT', NULL, 'PRODUCT_CONFIG',               '产品配置',   'CATALOG', '/product/config',                    1, 'ENABLED',  40, 'ENABLED'),
(3110, 'PRODUCT', 3109, 'PRODUCT_CONFIG_DOC_TEMPLATE',  '文档模板管理', 'PAGE',  '/product/config/doc-template',       1, 'ENABLED',  10, 'ENABLED'),
(3111, 'PRODUCT', 3109, 'PRODUCT_CONFIG_FILE',          '产品文件管理', 'PAGE',  '/product/config/file',               1, 'ENABLED',  20, 'ENABLED'),
(3112, 'PRODUCT', 3109, 'PRODUCT_CONFIG_ISSUE_INFO',    '产品发行信息补充', 'PAGE', '/product/config/issue-info',       1, 'ENABLED',  30, 'ENABLED'),
(3113, 'PRODUCT', NULL, 'PRODUCT_ISSUE',                '发行管理',   'CATALOG', '/product/issue',                     1, 'ENABLED',  50, 'ENABLED'),
(3114, 'PRODUCT', 3113, 'PRODUCT_ISSUE_ACCESS',         '发行与准入管理', 'PAGE', '/product/issue/access',              1, 'BUILDING', 10, 'ENABLED'),
(3115, 'PRODUCT', 3113, 'PRODUCT_ISSUE_QUOTA',          '额度管理',   'PAGE',    '/product/issue/quota',               1, 'BUILDING', 20, 'ENABLED'),
(3116, 'PRODUCT', NULL, 'PRODUCT_APPROVAL',             '审批中心',   'CATALOG', '/product/approval',                  1, 'ENABLED',  60, 'ENABLED'),
(3117, 'PRODUCT', 3116, 'PRODUCT_APPROVAL_FLOW',        '审批流模板配置', 'PAGE', '/product/approval/flow',             1, 'ENABLED',  10, 'ENABLED'),
(3118, 'PRODUCT', 3116, 'PRODUCT_APPROVAL_TASK',        '待审批任务', 'PAGE',    '/product/approval/task',             1, 'ENABLED',  20, 'ENABLED'),
(3119, 'PRODUCT', 3116, 'PRODUCT_APPROVAL_HISTORY',     '审批历史',   'PAGE',    '/product/approval/history',          1, 'ENABLED',  30, 'ENABLED'),
(3120, 'PRODUCT', 3116, 'PRODUCT_APPROVAL_DELEGATE',    '审批委托',   'PAGE',    '/product/approval/delegate',         1, 'ENABLED',  40, 'ENABLED'),
(3121, 'PRODUCT', NULL, 'PRODUCT_SHELF',                '上下架管理', 'CATALOG', '/product/shelf',                     1, 'ENABLED',  70, 'ENABLED'),
(3122, 'PRODUCT', 3121, 'PRODUCT_SHELF_MANAGE',         '上下架管理', 'PAGE',    '/product/shelf/manage',              1, 'ENABLED',  10, 'ENABLED'),
(3123, 'PRODUCT', 3121, 'PRODUCT_SHELF_CHANNEL',        '渠道发布',   'PAGE',    '/product/shelf/channel',             1, 'ENABLED',  20, 'ENABLED'),
(3124, 'PRODUCT', NULL, 'PRODUCT_EXPIRE',               '到期管理',   'CATALOG', '/product/expire',                    1, 'ENABLED',  80, 'ENABLED'),
(3125, 'PRODUCT', 3124, 'PRODUCT_EXPIRE_WARNING',       '到期预警',   'PAGE',    '/product/expire/warning',            1, 'BUILDING', 10, 'ENABLED'),
(3126, 'PRODUCT', 3124, 'PRODUCT_EXPIRE_RENEW',         '续作管理',   'PAGE',    '/product/expire/renew',              1, 'BUILDING', 20, 'ENABLED'),
(3127, 'PRODUCT', 3124, 'PRODUCT_EXPIRE_REMIND',        '到期提醒',   'PAGE',    '/product/expire/remind',             1, 'BUILDING', 30, 'ENABLED'),
(3128, 'PRODUCT', NULL, 'PRODUCT_REPORT',               '产品报表',   'CATALOG', '/product/report',                    1, 'ENABLED',  90, 'ENABLED'),
(3129, 'PRODUCT', 3128, 'PRODUCT_REPORT_SALE',          '销售统计',   'PAGE',    '/product/report/sale',               1, 'BUILDING', 10, 'ENABLED'),
(3130, 'PRODUCT', 3128, 'PRODUCT_REPORT_INCOME',        '收益分析',   'PAGE',    '/product/report/income',             1, 'BUILDING', 20, 'ENABLED'),
(3131, 'PRODUCT', 3128, 'PRODUCT_REPORT_HOLD',          '客户持有',   'PAGE',    '/product/report/hold',               1, 'BUILDING', 30, 'ENABLED'),
(3132, 'PRODUCT', NULL, 'PRODUCT_MAINTAIN',             '产品维护',   'CATALOG', '/product/maintain',                  1, 'ENABLED', 100, 'ENABLED'),
(3133, 'PRODUCT', 3132, 'PRODUCT_MAINTAIN_CHANGE',      '产品变更',   'PAGE',    '/product/maintain/change',           1, 'ENABLED',  10, 'ENABLED'),
(3134, 'PRODUCT', 3132, 'PRODUCT_MAINTAIN_AUDIT',       '操作审计',   'PAGE',    '/product/maintain/audit',            1, 'BUILDING', 20, 'ENABLED'),
(3135, 'PRODUCT', NULL, 'PRODUCT_BASE',                 '公共底座',   'CATALOG', '/product/base',                      1, 'ENABLED', 110, 'ENABLED'),
(3136, 'PRODUCT', 3135, 'PRODUCT_BASE_PARAM',           '参数管理',   'PAGE',    '/product/base/param',                1, 'ENABLED',  10, 'ENABLED'),
(3137, 'PRODUCT', 3135, 'PRODUCT_BASE_FILE',            '文件柜',     'PAGE',    '/product/base/file',                 1, 'ENABLED',  20, 'ENABLED'),
(3138, 'PRODUCT', 3135, 'PRODUCT_BASE_DICT',            '字典管理',   'PAGE',    '/product/base/dict',                 1, 'ENABLED',  30, 'ENABLED'),
(3139, 'PRODUCT', 3135, 'PRODUCT_BASE_CALENDAR',        '工作日管理', 'PAGE',    '/product/base/calendar',             1, 'ENABLED',  40, 'ENABLED');

-- 其他业务模块：菜单先注册并标记建设中（说明书未展开二级菜单，第二阶段补齐）
INSERT INTO sys_menu (id, module_code, parent_id, menu_code, menu_name, menu_type, route_path, visible, build_status, sort_no, status) VALUES
(3201, 'DEPOSIT',   NULL, 'DEPOSIT_ROOT',   '存款中心', 'CATALOG', '/deposit',   1, 'BUILDING', 10, 'ENABLED'),
(3202, 'MARKETING', NULL, 'MARKETING_ROOT', '营销中心', 'CATALOG', '/marketing', 1, 'BUILDING', 10, 'ENABLED'),
(3203, 'REPORT',    NULL, 'REPORT_ROOT',    '监管报送', 'CATALOG', '/report',    1, 'BUILDING', 10, 'ENABLED'),
(3204, 'BATCH',     NULL, 'BATCH_ROOT',     '批量调度', 'CATALOG', '/batch',     1, 'BUILDING', 10, 'ENABLED');

-- ---------------------------------------------------------------------
-- 6. 全局字典（附录 D-6）
-- ---------------------------------------------------------------------
INSERT INTO plt_dict_type (id, module_code, dict_type_code, dict_type_name, global_flag, status, remark) VALUES
(4001, 'CONFIG', 'ORG_TYPE',                    '机构类型',     1, 'ENABLED', '全局字典，业务模块只读'),
(4002, 'CONFIG', 'COMMON_STATUS',               '通用状态',     1, 'ENABLED', '全局字典，业务模块只读'),
(4003, 'CONFIG', 'URGENCY_LEVEL',               '紧急程度',     1, 'ENABLED', '全局字典，业务模块只读'),
(4004, 'CONFIG', 'PERM_TYPE',                   '权限类型',     1, 'ENABLED', '全局字典，业务模块只读'),
(4005, 'CONFIG', 'APPROVAL_BACK_STRATEGY',      '审批退回策略', 1, 'ENABLED', '全局字典，业务模块只读'),
(4006, 'CONFIG', 'APPROVAL_TIMEOUT_STRATEGY',   '审批超时策略', 1, 'ENABLED', '全局字典，业务模块只读');

INSERT INTO plt_dict_item (id, module_code, dict_type_id, item_code, item_value, item_label, sort_no, enabled_flag) VALUES
(4101, 'CONFIG', 4001, 'INTERNAL',        'INTERNAL',        '内部机构', 10, 1),
(4102, 'CONFIG', 4001, 'EXTERNAL',        'EXTERNAL',        '外部机构', 20, 1),
(4103, 'CONFIG', 4002, 'ENABLED',         'ENABLED',         '启用',     10, 1),
(4104, 'CONFIG', 4002, 'DISABLED',        'DISABLED',        '停用',     20, 1),
(4105, 'CONFIG', 4003, 'NORMAL',          'NORMAL',          '普通',     10, 1),
(4106, 'CONFIG', 4003, 'IMPORTANT',       'IMPORTANT',       '重要',     20, 1),
(4107, 'CONFIG', 4003, 'URGENT',          'URGENT',          '紧急',     30, 1),
(4111, 'CONFIG', 4004, 'CREATE',          'CREATE',          '新增',     10, 1),
(4112, 'CONFIG', 4004, 'UPDATE',          'UPDATE',          '修改',     20, 1),
(4113, 'CONFIG', 4004, 'DELETE',          'DELETE',          '删除',     30, 1),
(4114, 'CONFIG', 4004, 'QUERY',           'QUERY',           '查询',     40, 1),
(4115, 'CONFIG', 4004, 'TRADE',           'TRADE',           '交易',     50, 1),
(4116, 'CONFIG', 4004, 'FILE',            'FILE',            '文件',     60, 1),
(4117, 'CONFIG', 4004, 'OTHER',           'OTHER',           '其他',     70, 1),
(4121, 'CONFIG', 4005, 'PREV_NODE',       'PREV_NODE',       '退回上一节点', 10, 1),
(4122, 'CONFIG', 4005, 'SPECIFIED_NODE',  'SPECIFIED_NODE',  '退回指定节点', 20, 1),
(4123, 'CONFIG', 4005, 'TERMINATE',       'TERMINATE',       '终止流程',     30, 1),
(4131, 'CONFIG', 4006, 'REMIND',          'REMIND',          '提醒',         10, 1),
(4132, 'CONFIG', 4006, 'ESCALATE',        'ESCALATE',        '上升上级',     20, 1),
(4133, 'CONFIG', 4006, 'BACK_SUBMITTER',  'BACK_SUBMITTER',  '退回提交人',   30, 1),
(4134, 'CONFIG', 4006, 'TERMINATE',       'TERMINATE',       '终止流程',     40, 1);

-- ---------------------------------------------------------------------
-- 7. 各模块参数默认值（附录 D-7、docs/spec/09-platform.md 10.7）
-- ---------------------------------------------------------------------
INSERT INTO plt_param (id, module_code, param_key, param_name, param_value, default_value, param_type, sort_no, status, remark)
SELECT 700000 + m.m_idx * 100 + p.p_idx,
       m.module_code,
       p.param_key,
       p.param_name,
       p.param_value,
       p.param_value,
       p.param_type,
       p.p_idx * 10,
       'ENABLED',
       p.remark
FROM (VALUES ('PRODUCT', 1), ('DEPOSIT', 2), ('MARKETING', 3), ('REPORT', 4), ('BATCH', 5), ('CONFIG', 6))
         AS m(module_code, m_idx)
CROSS JOIN (VALUES
    (1, 'file.storage.bucket',          '文件存储桶',          'ydbank-file',  'TEXT',    '对象存储桶，禁止使用服务本地磁盘'),
    (2, 'file.path.prefix',             '文件路径前缀',        '/file',        'PATH',    '对象存储统一路径前缀'),
    (3, 'file.template.path.prefix',    '模板文件路径前缀',    '/template',    'PATH',    '模板文件存储路径前缀'),
    (4, 'file.generated.path.prefix',   '生成文件路径前缀',    '/generated',   'PATH',    '生成文件存储路径前缀'),
    (5, 'file.max.size.mb',             '单文件大小上限(MB)',  '50',           'NUMBER',  '上传与生成文件的单文件大小上限'),
    (6, 'file.preview.enabled',         '是否开启在线预览',    'TRUE',         'BOOLEAN', '关闭后文件柜仅提供下载'),
    (7, 'workday.enabled',              '是否启用系统工作日',  'TRUE',         'BOOLEAN', '工作日判定以日历表为准'),
    (8, 'workday.biz.date',             '当前业务日期',        to_char(CURRENT_DATE, 'YYYY-MM-DD'), 'TEXT', '业务日期，由工作日管理维护')
) AS p(p_idx, param_key, param_name, param_value, param_type, remark);

-- ---------------------------------------------------------------------
-- 8. 当年工作日历（附录 D-7）
--    仅按自然周末生成基础日历，法定节假日与调休由工作日管理页面手工维护
-- ---------------------------------------------------------------------
INSERT INTO plt_calendar (id, module_code, cal_date, work_flag)
SELECT 800000000000000 + m.m_idx * 100000 + (EXTRACT(DOY FROM d.cal_date))::integer,
       m.module_code,
       d.cal_date,
       CASE WHEN EXTRACT(ISODOW FROM d.cal_date) IN (6, 7) THEN 0 ELSE 1 END
FROM (VALUES ('PRODUCT', 1), ('DEPOSIT', 2), ('MARKETING', 3), ('REPORT', 4), ('BATCH', 5), ('CONFIG', 6))
         AS m(module_code, m_idx)
CROSS JOIN (
    SELECT generate_series(TIMESTAMP '2026-01-01', TIMESTAMP '2026-12-31', INTERVAL '1 day')::date AS cal_date
) AS d;
