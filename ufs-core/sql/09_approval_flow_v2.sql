-- =====================================================================
-- 产品中心 · 审批流定义升级（pdc 库）
-- 依赖：06_approval_center_ddl.sql
-- 说明：流程增加状态/抄送/自审/标题模板；节点独立成表，审批人按
--       机构 -> 部门 -> 岗位 -> 用户 四段定位。
-- =====================================================================

ALTER TABLE aurum_approval_flow ADD COLUMN IF NOT EXISTS status varchar(16) NOT NULL DEFAULT 'ACTIVE';
ALTER TABLE aurum_approval_flow ADD COLUMN IF NOT EXISTS allow_cc smallint NOT NULL DEFAULT 1;
ALTER TABLE aurum_approval_flow ADD COLUMN IF NOT EXISTS allow_self_approve smallint NOT NULL DEFAULT 0;
ALTER TABLE aurum_approval_flow ADD COLUMN IF NOT EXISTS instance_title_template varchar(256);
ALTER TABLE aurum_approval_flow ADD COLUMN IF NOT EXISTS description varchar(500);
UPDATE aurum_approval_flow SET status = CASE WHEN enabled_flag = 'TRUE' THEN 'ACTIVE' ELSE 'DISABLED' END;

CREATE TABLE IF NOT EXISTS aurum_approval_node (
    id                      bigserial PRIMARY KEY,
    flow_id                 bigint       NOT NULL,
    node_code               varchar(64)  NOT NULL,
    node_name               varchar(128) NOT NULL,
    approver_org_id         bigint,
    approver_org_name       varchar(128),
    approver_dept_id        bigint,
    approver_dept_name      varchar(128),
    approver_position_id    bigint,
    approver_position_name  varchar(128),
    approver_user_id        bigint,
    approver_user_name      varchar(64),
    reject_strategy         varchar(16)  NOT NULL DEFAULT 'TO_INITIATOR',
    reject_target_node_id   bigint,
    allow_cc                smallint     NOT NULL DEFAULT 0,
    cc_user_ids             varchar(512),
    timeout_hours           integer,
    timeout_action          varchar(16),
    timeout_target_user_id  bigint,
    auto_pass_rule          varchar(256),
    comment_required        smallint     NOT NULL DEFAULT 1,
    status                  varchar(16)  NOT NULL DEFAULT 'ACTIVE',
    sort_no                 integer      NOT NULL DEFAULT 1,
    description             varchar(500),
    created_by              varchar(64),
    created_at              varchar(19),
    updated_by              varchar(64),
    updated_at              varchar(19),
    deleted_flag            varchar(1)   NOT NULL DEFAULT '0',
    version                 integer      NOT NULL DEFAULT 1
);
CREATE INDEX IF NOT EXISTS idx_aurum_approval_node_flow
    ON aurum_approval_node (flow_id, sort_no);
CREATE INDEX IF NOT EXISTS idx_aurum_approval_node_approver
    ON aurum_approval_node (approver_org_id, approver_dept_id, approver_position_id, approver_user_id);
COMMENT ON TABLE aurum_approval_node IS '审批流节点（一人一节点，按 sort_no 依次审批）';

INSERT INTO aurum_approval_node
    (flow_id, node_code, node_name, reject_strategy, allow_cc, comment_required,
     status, sort_no, created_by, created_at, deleted_flag, version)
SELECT f.id,
       'NODE_' || n.ord,
       COALESCE(NULLIF(n.node ->> 'name', ''), '节点' || n.ord),
       'TO_INITIATOR', 0, 1, 'ACTIVE', n.ord, 'system', '2026-01-01 00:00:00', '0', 1
FROM aurum_approval_flow f
CROSS JOIN LATERAL jsonb_array_elements(COALESCE(f.node_config, '[]')::jsonb)
     WITH ORDINALITY AS n(node, ord)
WHERE NOT EXISTS (SELECT 1 FROM aurum_approval_node an WHERE an.flow_id = f.id);
