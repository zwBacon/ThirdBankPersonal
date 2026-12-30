-- =====================================================================
-- 统一认证 · 认证审计（数据库：ydbank_iam）
-- 版本：V2
-- 依据：docs/spec/05-conventions.md 6.6、docs/spec/06-security.md 7.4
-- 说明：审计数据只增不改不删；应急通道重置密码等敏感操作须全程审计并告警。
-- =====================================================================

CREATE TABLE iam_audit_log (
    id             bigint       NOT NULL,
    module_code    varchar(32)  NOT NULL DEFAULT 'IAM',
    operator_id    bigint,
    operator_name  varchar(64),
    operate_time   timestamp(3) NOT NULL DEFAULT CURRENT_TIMESTAMP,
    operate_type   varchar(32)  NOT NULL,
    target_type    varchar(64),
    target_id      varchar(64),
    target_name    varchar(255),
    before_value   text,
    after_value    text,
    trace_id       varchar(64),
    ip             varchar(64),
    remark         varchar(500),
    create_by      bigint,
    create_time    timestamp(3) NOT NULL DEFAULT CURRENT_TIMESTAMP,
    update_by      bigint,
    update_time    timestamp(3),
    version        integer      NOT NULL DEFAULT 0,
    del_flag       smallint     NOT NULL DEFAULT 0,
    CONSTRAINT pk_iam_audit_log PRIMARY KEY (id)
);

COMMENT ON TABLE iam_audit_log IS '认证审计日志：登录、登出、改密、重置、应急通道等操作留痕，只增不改不删';
COMMENT ON COLUMN iam_audit_log.id IS '主键，雪花 ID';
COMMENT ON COLUMN iam_audit_log.module_code IS '所属模块编码，固定 IAM';
COMMENT ON COLUMN iam_audit_log.operator_id IS '操作人 userId';
COMMENT ON COLUMN iam_audit_log.operator_name IS '操作人姓名快照';
COMMENT ON COLUMN iam_audit_log.operate_time IS '操作时间';
COMMENT ON COLUMN iam_audit_log.operate_type IS '操作类型：LOGIN/LOGOUT/CHANGE_PASSWORD/RESET_PASSWORD/EMERGENCY_RESET/KICK_SESSION 等';
COMMENT ON COLUMN iam_audit_log.target_type IS '目标对象类型，如 sys_user / iam_session';
COMMENT ON COLUMN iam_audit_log.target_id IS '目标对象 ID';
COMMENT ON COLUMN iam_audit_log.target_name IS '目标对象名称快照';
COMMENT ON COLUMN iam_audit_log.before_value IS '变更前值，JSON 格式';
COMMENT ON COLUMN iam_audit_log.after_value IS '变更后值，JSON 格式';
COMMENT ON COLUMN iam_audit_log.trace_id IS '全链路 traceId';
COMMENT ON COLUMN iam_audit_log.ip IS '操作来源 IP';
COMMENT ON COLUMN iam_audit_log.remark IS '备注';
COMMENT ON COLUMN iam_audit_log.create_by IS '创建人 userId';
COMMENT ON COLUMN iam_audit_log.create_time IS '创建时间';
COMMENT ON COLUMN iam_audit_log.update_by IS '更新人 userId';
COMMENT ON COLUMN iam_audit_log.update_time IS '更新时间';
COMMENT ON COLUMN iam_audit_log.version IS '乐观锁版本号';
COMMENT ON COLUMN iam_audit_log.del_flag IS '逻辑删除标记：0-未删除 / 1-已删除';

CREATE INDEX idx_iam_audit_log_module ON iam_audit_log (module_code, operate_time);
CREATE INDEX idx_iam_audit_log_operator ON iam_audit_log (operator_id, operate_time);
CREATE INDEX idx_iam_audit_log_target ON iam_audit_log (target_type, target_id);
CREATE INDEX idx_iam_audit_log_trace ON iam_audit_log (trace_id);
