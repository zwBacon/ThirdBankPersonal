-- =====================================================================
-- 统一认证 · 认证记录（数据库：ydbank_iam）
-- 版本：V1
-- 依据：docs/spec/06-security.md 7.1~7.5、docs/spec/01-overview.md
-- 规约：主键雪花 ID；必备审计字段；禁止物理外键；逻辑删除；查询条件字段建索引。
-- 注意：脚本一经执行禁止修改，变更须新增脚本。
-- =====================================================================

-- ---------------------------------------------------------------------
-- 1. 登录日志
-- ---------------------------------------------------------------------
CREATE TABLE iam_login_log (
    id            bigint       NOT NULL,
    user_id       bigint,
    username      varchar(64)  NOT NULL,
    login_ip      varchar(64),
    login_time    timestamp(3) NOT NULL DEFAULT CURRENT_TIMESTAMP,
    login_result  varchar(32)  NOT NULL,
    fail_reason   varchar(255),
    device_type   varchar(64),
    user_agent    varchar(512),
    trace_id      varchar(64),
    create_by     bigint,
    create_time   timestamp(3) NOT NULL DEFAULT CURRENT_TIMESTAMP,
    update_by     bigint,
    update_time   timestamp(3),
    version       integer      NOT NULL DEFAULT 0,
    del_flag      smallint     NOT NULL DEFAULT 0,
    CONSTRAINT pk_iam_login_log PRIMARY KEY (id)
);

COMMENT ON TABLE iam_login_log IS '登录日志：记录每次登录结果，超级管理员登录同样完整记录';
COMMENT ON COLUMN iam_login_log.id IS '主键，雪花 ID';
COMMENT ON COLUMN iam_login_log.user_id IS '用户 ID，用户名不存在时为空';
COMMENT ON COLUMN iam_login_log.username IS '登录用户名快照';
COMMENT ON COLUMN iam_login_log.login_ip IS '登录来源 IP';
COMMENT ON COLUMN iam_login_log.login_time IS '登录时间';
COMMENT ON COLUMN iam_login_log.login_result IS '登录结果：SUCCESS-成功 / FAIL-失败';
COMMENT ON COLUMN iam_login_log.fail_reason IS '失败原因，如验证码错误、密码错误、账号锁定、账号停用';
COMMENT ON COLUMN iam_login_log.device_type IS '设备类型：WEB/APP/OTHER';
COMMENT ON COLUMN iam_login_log.user_agent IS '浏览器或客户端 User-Agent';
COMMENT ON COLUMN iam_login_log.trace_id IS '全链路 traceId';
COMMENT ON COLUMN iam_login_log.create_by IS '创建人 userId';
COMMENT ON COLUMN iam_login_log.create_time IS '创建时间';
COMMENT ON COLUMN iam_login_log.update_by IS '更新人 userId';
COMMENT ON COLUMN iam_login_log.update_time IS '更新时间';
COMMENT ON COLUMN iam_login_log.version IS '乐观锁版本号';
COMMENT ON COLUMN iam_login_log.del_flag IS '逻辑删除标记：0-未删除 / 1-已删除';

CREATE INDEX idx_iam_login_log_user ON iam_login_log (user_id, login_time);
CREATE INDEX idx_iam_login_log_username ON iam_login_log (username, login_time);
CREATE INDEX idx_iam_login_log_result ON iam_login_log (login_result, login_time);
CREATE INDEX idx_iam_login_log_ip ON iam_login_log (login_ip, login_time);

-- ---------------------------------------------------------------------
-- 2. 密码重置记录
-- ---------------------------------------------------------------------
CREATE TABLE iam_password_reset_log (
    id                bigint       NOT NULL,
    operator_id       bigint,
    operator_name     varchar(64),
    target_user_id    bigint       NOT NULL,
    target_username   varchar(64)  NOT NULL,
    reset_type        varchar(32)  NOT NULL,
    reset_time        timestamp(3) NOT NULL DEFAULT CURRENT_TIMESTAMP,
    remark            varchar(500),
    trace_id          varchar(64),
    create_by         bigint,
    create_time       timestamp(3) NOT NULL DEFAULT CURRENT_TIMESTAMP,
    update_by         bigint,
    update_time       timestamp(3),
    version           integer      NOT NULL DEFAULT 0,
    del_flag          smallint     NOT NULL DEFAULT 0,
    CONSTRAINT pk_iam_password_reset_log PRIMARY KEY (id)
);

COMMENT ON TABLE iam_password_reset_log IS '密码重置记录：管理员重置与用户首登改密均留痕，不记录密码明文或密文';
COMMENT ON COLUMN iam_password_reset_log.id IS '主键，雪花 ID';
COMMENT ON COLUMN iam_password_reset_log.operator_id IS '操作人 userId，用户自助改密时为本人';
COMMENT ON COLUMN iam_password_reset_log.operator_name IS '操作人姓名快照';
COMMENT ON COLUMN iam_password_reset_log.target_user_id IS '目标用户 ID';
COMMENT ON COLUMN iam_password_reset_log.target_username IS '目标用户名快照';
COMMENT ON COLUMN iam_password_reset_log.reset_type IS '重置类型：ADMIN_RESET-管理员重置 / EMERGENCY-应急通道 / FIRST_LOGIN-首登改密 / SELF_CHANGE-自助改密';
COMMENT ON COLUMN iam_password_reset_log.reset_time IS '重置时间';
COMMENT ON COLUMN iam_password_reset_log.remark IS '备注，应急通道须记录原因';
COMMENT ON COLUMN iam_password_reset_log.trace_id IS '全链路 traceId';
COMMENT ON COLUMN iam_password_reset_log.create_by IS '创建人 userId';
COMMENT ON COLUMN iam_password_reset_log.create_time IS '创建时间';
COMMENT ON COLUMN iam_password_reset_log.update_by IS '更新人 userId';
COMMENT ON COLUMN iam_password_reset_log.update_time IS '更新时间';
COMMENT ON COLUMN iam_password_reset_log.version IS '乐观锁版本号';
COMMENT ON COLUMN iam_password_reset_log.del_flag IS '逻辑删除标记：0-未删除 / 1-已删除';

CREATE INDEX idx_iam_password_reset_log_target ON iam_password_reset_log (target_user_id, reset_time);
CREATE INDEX idx_iam_password_reset_log_operator ON iam_password_reset_log (operator_id, reset_time);
CREATE INDEX idx_iam_password_reset_log_type ON iam_password_reset_log (reset_type, reset_time);

-- ---------------------------------------------------------------------
-- 3. 会话记录
-- ---------------------------------------------------------------------
CREATE TABLE iam_session (
    id            bigint       NOT NULL,
    user_id       bigint       NOT NULL,
    username      varchar(64)  NOT NULL,
    token_id      varchar(64),
    device_type   varchar(64),
    device_info   varchar(512),
    login_ip      varchar(64),
    login_time    timestamp(3) NOT NULL DEFAULT CURRENT_TIMESTAMP,
    expire_time   timestamp(3) NOT NULL,
    logout_time   timestamp(3),
    status        varchar(32)  NOT NULL DEFAULT 'ACTIVE',
    create_by     bigint,
    create_time   timestamp(3) NOT NULL DEFAULT CURRENT_TIMESTAMP,
    update_by     bigint,
    update_time   timestamp(3),
    version       integer      NOT NULL DEFAULT 0,
    del_flag      smallint     NOT NULL DEFAULT 0,
    CONSTRAINT pk_iam_session PRIMARY KEY (id)
);

COMMENT ON TABLE iam_session IS '会话记录：登录签发的令牌会话，登出或过期后更新状态';
COMMENT ON COLUMN iam_session.id IS '主键，雪花 ID';
COMMENT ON COLUMN iam_session.user_id IS '用户 ID';
COMMENT ON COLUMN iam_session.username IS '用户名快照';
COMMENT ON COLUMN iam_session.token_id IS '令牌唯一标识（jti），用于黑名单与失效';
COMMENT ON COLUMN iam_session.device_type IS '设备类型：WEB/APP/OTHER';
COMMENT ON COLUMN iam_session.device_info IS '设备与客户端信息';
COMMENT ON COLUMN iam_session.login_ip IS '登录来源 IP';
COMMENT ON COLUMN iam_session.login_time IS '登录时间';
COMMENT ON COLUMN iam_session.expire_time IS '会话过期时间，accessToken 30 分钟、refreshToken 7 天';
COMMENT ON COLUMN iam_session.logout_time IS '登出时间';
COMMENT ON COLUMN iam_session.status IS '会话状态：ACTIVE-有效 / LOGOUT-已登出 / EXPIRED-已过期 / KICKED-被踢下线';
COMMENT ON COLUMN iam_session.create_by IS '创建人 userId';
COMMENT ON COLUMN iam_session.create_time IS '创建时间';
COMMENT ON COLUMN iam_session.update_by IS '更新人 userId';
COMMENT ON COLUMN iam_session.update_time IS '更新时间';
COMMENT ON COLUMN iam_session.version IS '乐观锁版本号';
COMMENT ON COLUMN iam_session.del_flag IS '逻辑删除标记：0-未删除 / 1-已删除';

CREATE UNIQUE INDEX uk_iam_session_token ON iam_session (token_id) WHERE token_id IS NOT NULL AND del_flag = 0;
CREATE INDEX idx_iam_session_user ON iam_session (user_id, status);
CREATE INDEX idx_iam_session_expire ON iam_session (status, expire_time);
