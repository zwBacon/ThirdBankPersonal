-- =====================================================================
-- 产品中心 · 审批中心 DDL（在 pdc 库执行）
-- 内容：
--   1. aurum_approval_flow      审批流模板（node_config 为节点 JSON 数组）
--   2. aurum_approval_instance  审批实例
--   3. aurum_approval_task      审批任务（节点级待办）
--   4. 审批相关字典类型/字典项
--   5. 三条默认审批流（研发准入 / 发行准入 / 产品变更）
-- 说明：脚本幂等，可重复执行。
-- =====================================================================

-- ---------------------------------------------------------------------
-- 一、审批流模板
-- ---------------------------------------------------------------------
CREATE TABLE IF NOT EXISTS aurum_approval_flow (
    id           bigserial PRIMARY KEY,
    flow_code    varchar(64)  NOT NULL,
    flow_name    varchar(128) NOT NULL,
    biz_type     varchar(32),
    node_config  text,
    enabled_flag varchar(8)   NOT NULL DEFAULT 'TRUE',
    created_by   varchar(64),
    created_at   varchar(19),
    updated_by   varchar(64),
    updated_at   varchar(19),
    deleted_flag varchar(1)   NOT NULL DEFAULT '0',
    version      integer      NOT NULL DEFAULT 1
);
CREATE UNIQUE INDEX IF NOT EXISTS uk_aurum_approval_flow_code
    ON aurum_approval_flow (flow_code) WHERE deleted_flag = '0';
CREATE INDEX IF NOT EXISTS idx_aurum_approval_flow_biz
    ON aurum_approval_flow (biz_type, enabled_flag);
COMMENT ON TABLE aurum_approval_flow IS '审批流模板';

-- ---------------------------------------------------------------------
-- 二、审批实例
-- ---------------------------------------------------------------------
CREATE TABLE IF NOT EXISTS aurum_approval_instance (
    id             bigserial PRIMARY KEY,
    instance_code  varchar(64)  NOT NULL,
    flow_id        varchar(64),
    biz_type       varchar(32)  NOT NULL,
    biz_id         varchar(64)  NOT NULL,
    biz_title      varchar(256),
    product_id     varchar(64),
    biz_code       varchar(64),
    urgency        varchar(16)  NOT NULL DEFAULT 'NORMAL',
    approval_type  varchar(32),
    status         varchar(16)  NOT NULL DEFAULT 'PENDING',
    submitter_id   varchar(64),
    submitter_name varchar(64),
    submitted_at   varchar(19),
    completed_at   varchar(19),
    created_by     varchar(64),
    created_at     varchar(19),
    updated_by     varchar(64),
    updated_at     varchar(19),
    deleted_flag   varchar(1)   NOT NULL DEFAULT '0',
    version        integer      NOT NULL DEFAULT 1
);
CREATE UNIQUE INDEX IF NOT EXISTS uk_aurum_approval_instance_code
    ON aurum_approval_instance (instance_code);
CREATE INDEX IF NOT EXISTS idx_aurum_approval_instance_biz
    ON aurum_approval_instance (biz_type, biz_id, status);
CREATE INDEX IF NOT EXISTS idx_aurum_approval_instance_product
    ON aurum_approval_instance (product_id);
CREATE INDEX IF NOT EXISTS idx_aurum_approval_instance_status
    ON aurum_approval_instance (status, submitted_at);
COMMENT ON TABLE aurum_approval_instance IS '审批实例';

-- ---------------------------------------------------------------------
-- 三、审批任务
-- ---------------------------------------------------------------------
CREATE TABLE IF NOT EXISTS aurum_approval_task (
    id            bigserial PRIMARY KEY,
    instance_id   varchar(64) NOT NULL,
    node_code     varchar(64),
    node_name     varchar(128),
    node_order    varchar(16),
    approver_id   varchar(64),
    approver_name varchar(64),
    approver_role varchar(64),
    task_status   varchar(16) NOT NULL DEFAULT 'PENDING',
    comment_text  varchar(1000),
    handled_at    varchar(19),
    created_by    varchar(64),
    created_at    varchar(19),
    updated_by    varchar(64),
    updated_at    varchar(19),
    deleted_flag  varchar(1)  NOT NULL DEFAULT '0',
    version       integer     NOT NULL DEFAULT 1
);
CREATE INDEX IF NOT EXISTS idx_aurum_approval_task_instance
    ON aurum_approval_task (instance_id, node_order);
CREATE INDEX IF NOT EXISTS idx_aurum_approval_task_status
    ON aurum_approval_task (task_status, created_at);
COMMENT ON TABLE aurum_approval_task IS '审批任务（节点级待办）';

-- ---------------------------------------------------------------------
-- 四、审批字典
-- ---------------------------------------------------------------------
INSERT INTO aurum_dict_type (type_code, type_name, description, category, is_system, enabled_flag, sort_order)
SELECT v.type_code, v.type_name, v.description, 'BUSINESS', 'FALSE', 'TRUE', v.sort_order
FROM (VALUES
    ('APPROVAL_TYPE',   '审批业务类型', '审批中心业务类型', '800'),
    ('APPROVAL_STATUS', '审批状态',     '实例/任务审批状态', '810'),
    ('CHANGE_LEVEL',    '紧急程度',     '审批紧急程度',     '820'),
    ('LIFECYCLE_STAGE', '生命周期阶段', '产品生命周期阶段', '830')
) AS v(type_code, type_name, description, sort_order)
WHERE NOT EXISTS (
    SELECT 1 FROM aurum_dict_type t WHERE t.type_code = v.type_code AND t.deleted_flag = '0'
);

INSERT INTO aurum_dict_item (type_code, item_code, item_label, item_value, sort_order, enabled_flag)
SELECT v.type_code, v.item_code, v.item_label, v.item_value, v.sort_order, 'TRUE'
FROM (VALUES
    ('APPROVAL_TYPE', 'PRODUCT',                   '研发准入',       'PRODUCT',                   '10'),
    ('APPROVAL_TYPE', 'PRODUCT_ISSUE',             '发行准入',       'PRODUCT_ISSUE',             '20'),
    ('APPROVAL_TYPE', 'PRE_ISSUANCE',              '发行前审批',     'PRE_ISSUANCE',              '30'),
    ('APPROVAL_TYPE', 'PRE_ISSUANCE_CORRECTION',   '发行前更正审批', 'PRE_ISSUANCE_CORRECTION',   '40'),
    ('APPROVAL_TYPE', 'CHANGE',                    '产品变更',       'CHANGE',                    '50'),
    ('APPROVAL_TYPE', 'RATE',                      '利率调整',       'RATE',                      '60'),
    ('APPROVAL_TYPE', 'FEE',                       '费率调整',       'FEE',                       '70'),
    ('APPROVAL_TYPE', 'QUOTA',                     '额度调整',       'QUOTA',                     '80'),
    ('APPROVAL_TYPE', 'SHELF',                     '上下架审批',     'SHELF',                     '90'),

    ('APPROVAL_STATUS', 'DRAFT',     '草稿',   'DRAFT',     '10'),
    ('APPROVAL_STATUS', 'PENDING',   '审批中', 'PENDING',   '20'),
    ('APPROVAL_STATUS', 'APPROVED',  '已通过', 'APPROVED',  '30'),
    ('APPROVAL_STATUS', 'REJECTED',  '已驳回', 'REJECTED',  '40'),
    ('APPROVAL_STATUS', 'WITHDRAWN', '已撤回', 'WITHDRAWN', '50'),
    ('APPROVAL_STATUS', 'CANCELLED', '已取消', 'CANCELLED', '60'),

    ('CHANGE_LEVEL', 'NORMAL',    '普通', 'NORMAL',    '10'),
    ('CHANGE_LEVEL', 'IMPORTANT', '重要', 'IMPORTANT', '20'),
    ('CHANGE_LEVEL', 'URGENT',    '紧急', 'URGENT',    '30'),

    ('LIFECYCLE_STAGE', 'RESEARCH_ADMISSION', '研发准入',   'RESEARCH_ADMISSION', '10'),
    ('LIFECYCLE_STAGE', 'ISSUANCE_PREP',      '发行准备',   'ISSUANCE_PREP',      '20'),
    ('LIFECYCLE_STAGE', 'ISSUED',             '已发行',     'ISSUED',             '30'),
    ('LIFECYCLE_STAGE', 'ON_SALE',            '在售',       'ON_SALE',            '40'),
    ('LIFECYCLE_STAGE', 'IN_FORCE',           '存续中',     'IN_FORCE',           '50'),
    ('LIFECYCLE_STAGE', 'TERMINATED',         '已终止',     'TERMINATED',         '60'),
    ('LIFECYCLE_STAGE', 'RESEARCH_PENDING',   '研发待审',   'RESEARCH_PENDING',   '70'),
    ('LIFECYCLE_STAGE', 'ISSUE_PREPARING',    '发行准备中', 'ISSUE_PREPARING',    '80')
) AS v(type_code, item_code, item_label, item_value, sort_order)
WHERE NOT EXISTS (
    SELECT 1 FROM aurum_dict_item i
    WHERE i.type_code = v.type_code AND i.item_code = v.item_code AND i.deleted_flag = '0'
);

-- ---------------------------------------------------------------------
-- 五、默认审批流
-- ---------------------------------------------------------------------
INSERT INTO aurum_approval_flow
    (flow_code, flow_name, biz_type, node_config, enabled_flag, created_by, created_at, deleted_flag, version)
SELECT v.flow_code, v.flow_name, v.biz_type, v.node_config, 'TRUE', 'system', '2026-01-01 00:00:00', '0', 1
FROM (VALUES
    ('FC-PRODUCT-ADMISSION', '研发准入审批流', 'PRODUCT',
     '[{"code":"NODE_1","name":"产品经理初审","role":"PRODUCT_MANAGER"},{"code":"NODE_2","name":"风险复核","role":"RISK_MANAGER"},{"code":"NODE_3","name":"合规终审","role":"COMPLIANCE_MANAGER"}]'),
    ('FC-PRODUCT-ISSUE', '发行准入审批流', 'PRODUCT_ISSUE',
     '[{"code":"NODE_1","name":"投资经理初审","role":"INVESTMENT_MANAGER"},{"code":"NODE_2","name":"风险复核","role":"RISK_MANAGER"},{"code":"NODE_3","name":"合规终审","role":"COMPLIANCE_MANAGER"}]'),
    ('FC-PRODUCT-CHANGE', '产品变更审批流', 'CHANGE',
     '[{"code":"NODE_1","name":"变更初审","role":"PRODUCT_MANAGER"},{"code":"NODE_2","name":"合规终审","role":"COMPLIANCE_MANAGER"}]')
) AS v(flow_code, flow_name, biz_type, node_config)
WHERE NOT EXISTS (
    SELECT 1 FROM aurum_approval_flow f WHERE f.flow_code = v.flow_code AND f.deleted_flag = '0'
);
