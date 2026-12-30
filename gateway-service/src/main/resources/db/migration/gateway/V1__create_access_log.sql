-- =====================================================================
-- 网关 · 访问日志（数据库：ydbank_gateway）
-- 版本：V1
-- 依据：docs/spec/06-security.md 7.5、docs/spec/03-arch.md 4.1
-- 说明：记录路径、参数、IP、用户、耗时、响应码与时间；第一阶段落库，
--       第二阶段接入 Elasticsearch，供驾驶舱与各模块看板最近动态使用。
-- =====================================================================

CREATE TABLE gw_access_log (
    id              bigint       NOT NULL,
    trace_id        varchar(64)  NOT NULL,
    module_code     varchar(32),
    request_path    varchar(512) NOT NULL,
    request_method  varchar(16)  NOT NULL,
    query_params    text,
    request_params  text,
    client_ip       varchar(64),
    user_id         bigint,
    username        varchar(64),
    cost_ms         bigint       NOT NULL DEFAULT 0,
    response_code   integer      NOT NULL DEFAULT 0,
    access_time     timestamp(3) NOT NULL DEFAULT CURRENT_TIMESTAMP,
    user_agent      varchar(512),
    create_by       bigint,
    create_time     timestamp(3) NOT NULL DEFAULT CURRENT_TIMESTAMP,
    update_by       bigint,
    update_time     timestamp(3),
    version         integer      NOT NULL DEFAULT 0,
    del_flag        smallint     NOT NULL DEFAULT 0,
    CONSTRAINT pk_gw_access_log PRIMARY KEY (id)
);

COMMENT ON TABLE gw_access_log IS '访问日志：网关统一记录每次请求的路径、参数、IP、用户、耗时与响应码';
COMMENT ON COLUMN gw_access_log.id IS '主键，雪花 ID';
COMMENT ON COLUMN gw_access_log.trace_id IS '全链路 traceId，由网关生成并透传';
COMMENT ON COLUMN gw_access_log.module_code IS '请求归属模块编码，解析失败时为空';
COMMENT ON COLUMN gw_access_log.request_path IS '请求路径';
COMMENT ON COLUMN gw_access_log.request_method IS 'HTTP 方法：GET/POST/PUT/DELETE 等';
COMMENT ON COLUMN gw_access_log.query_params IS 'URL 查询参数，敏感字段脱敏后记录';
COMMENT ON COLUMN gw_access_log.request_params IS '请求体参数，敏感字段脱敏后记录';
COMMENT ON COLUMN gw_access_log.client_ip IS '客户端 IP';
COMMENT ON COLUMN gw_access_log.user_id IS '用户 ID，白名单接口为空';
COMMENT ON COLUMN gw_access_log.username IS '用户名快照，白名单接口为空';
COMMENT ON COLUMN gw_access_log.cost_ms IS '请求耗时（毫秒）';
COMMENT ON COLUMN gw_access_log.response_code IS 'HTTP 响应码：200/401/403/404/409/423/429 等';
COMMENT ON COLUMN gw_access_log.access_time IS '访问时间';
COMMENT ON COLUMN gw_access_log.user_agent IS '浏览器或客户端 User-Agent';
COMMENT ON COLUMN gw_access_log.create_by IS '创建人 userId';
COMMENT ON COLUMN gw_access_log.create_time IS '创建时间';
COMMENT ON COLUMN gw_access_log.update_by IS '更新人 userId';
COMMENT ON COLUMN gw_access_log.update_time IS '更新时间';
COMMENT ON COLUMN gw_access_log.version IS '乐观锁版本号';
COMMENT ON COLUMN gw_access_log.del_flag IS '逻辑删除标记：0-未删除 / 1-已删除';

CREATE INDEX idx_gw_access_log_trace ON gw_access_log (trace_id);
CREATE INDEX idx_gw_access_log_time ON gw_access_log (access_time);
CREATE INDEX idx_gw_access_log_user ON gw_access_log (user_id, access_time);
CREATE INDEX idx_gw_access_log_path ON gw_access_log (request_path, access_time);
CREATE INDEX idx_gw_access_log_code ON gw_access_log (response_code, access_time);
CREATE INDEX idx_gw_access_log_module ON gw_access_log (module_code, access_time);
