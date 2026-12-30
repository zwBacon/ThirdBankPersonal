-- =====================================================================
-- 产品中心 · 上下架、可售机构与变更（数据库：ydbank_product）
-- 版本：V5
-- 依据：docs/spec/10-product.md 11.8、11.10、《附录 B.1》产品状态、《附录 C》R-033~R-035
-- 规约：主键雪花 ID；必备审计字段；时间 timestamp(3)；状态 varchar(32)；
--       禁止物理外键；逻辑删除；业务唯一键加唯一索引；查询条件字段建索引。
-- 说明：说明书未定义可售机构、上下架操作记录与定时计划表结构，按业务需要补充，
--       已在 docs/progress.md 记录 [待确认]。
-- 注意：脚本一经执行禁止修改，变更须新增脚本。
-- =====================================================================

-- ---------------------------------------------------------------------
-- 1. 产品可售机构
-- ---------------------------------------------------------------------
CREATE TABLE prd_product_sale_org (
    id              bigint       NOT NULL,
    product_id      bigint       NOT NULL,
    org_code        varchar(64)  NOT NULL,
    org_name        varchar(128),
    sort_no         integer      NOT NULL DEFAULT 0,
    remark          varchar(500),
    create_by       bigint,
    create_time     timestamp(3) NOT NULL DEFAULT CURRENT_TIMESTAMP,
    update_by       bigint,
    update_time     timestamp(3),
    version         integer      NOT NULL DEFAULT 0,
    del_flag        smallint     NOT NULL DEFAULT 0,
    CONSTRAINT pk_prd_product_sale_org PRIMARY KEY (id)
);

COMMENT ON TABLE prd_product_sale_org IS '产品可售机构：上架前须配置，可售产品视图按机构范围过滤';
COMMENT ON COLUMN prd_product_sale_org.id IS '主键，雪花 ID';
COMMENT ON COLUMN prd_product_sale_org.product_id IS '所属产品 ID';
COMMENT ON COLUMN prd_product_sale_org.org_code IS '可售机构编码，机构主数据由配置中心维护';
COMMENT ON COLUMN prd_product_sale_org.org_name IS '机构名称快照';
COMMENT ON COLUMN prd_product_sale_org.sort_no IS '排序号，升序排列';
COMMENT ON COLUMN prd_product_sale_org.remark IS '备注';
COMMENT ON COLUMN prd_product_sale_org.create_by IS '创建人 userId';
COMMENT ON COLUMN prd_product_sale_org.create_time IS '创建时间';
COMMENT ON COLUMN prd_product_sale_org.update_by IS '更新人 userId';
COMMENT ON COLUMN prd_product_sale_org.update_time IS '更新时间';
COMMENT ON COLUMN prd_product_sale_org.version IS '乐观锁版本号';
COMMENT ON COLUMN prd_product_sale_org.del_flag IS '逻辑删除标记：0-未删除 / 1-已删除';

CREATE UNIQUE INDEX uk_prd_product_sale_org ON prd_product_sale_org (product_id, org_code) WHERE del_flag = 0;
CREATE INDEX idx_prd_product_sale_org_code ON prd_product_sale_org (org_code);

-- ---------------------------------------------------------------------
-- 2. 上下架操作记录
-- ---------------------------------------------------------------------
CREATE TABLE prd_product_shelf_log (
    id              bigint       NOT NULL,
    product_id      bigint       NOT NULL,
    operate_type    varchar(32)  NOT NULL,
    before_status   varchar(32),
    after_status    varchar(32),
    channel_scope   varchar(500),
    effective_time  timestamp(3),
    plan_time       timestamp(3),
    remark          varchar(500),
    create_by       bigint,
    create_time     timestamp(3) NOT NULL DEFAULT CURRENT_TIMESTAMP,
    update_by       bigint,
    update_time     timestamp(3),
    version         integer      NOT NULL DEFAULT 0,
    del_flag        smallint     NOT NULL DEFAULT 0,
    CONSTRAINT pk_prd_product_shelf_log PRIMARY KEY (id)
);

COMMENT ON TABLE prd_product_shelf_log IS '上下架操作记录：上架、下架、渠道发布/下线与定时计划执行留痕';
COMMENT ON COLUMN prd_product_shelf_log.id IS '主键，雪花 ID';
COMMENT ON COLUMN prd_product_shelf_log.product_id IS '所属产品 ID';
COMMENT ON COLUMN prd_product_shelf_log.operate_type IS '操作类型：SHELF-上架 / UNSHELF-下架 / CHANNEL_PUBLISH-渠道发布 / CHANNEL_OFFLINE-渠道下线';
COMMENT ON COLUMN prd_product_shelf_log.before_status IS '操作前上下架状态';
COMMENT ON COLUMN prd_product_shelf_log.after_status IS '操作后上下架状态';
COMMENT ON COLUMN prd_product_shelf_log.channel_scope IS '渠道范围，逗号分隔的渠道编码';
COMMENT ON COLUMN prd_product_shelf_log.effective_time IS '生效时间';
COMMENT ON COLUMN prd_product_shelf_log.plan_time IS '所属定时计划时间，手动操作为空';
COMMENT ON COLUMN prd_product_shelf_log.remark IS '备注';
COMMENT ON COLUMN prd_product_shelf_log.create_by IS '操作人 userId';
COMMENT ON COLUMN prd_product_shelf_log.create_time IS '创建时间';
COMMENT ON COLUMN prd_product_shelf_log.update_by IS '更新人 userId';
COMMENT ON COLUMN prd_product_shelf_log.update_time IS '更新时间';
COMMENT ON COLUMN prd_product_shelf_log.version IS '乐观锁版本号';
COMMENT ON COLUMN prd_product_shelf_log.del_flag IS '逻辑删除标记：0-未删除 / 1-已删除';

CREATE INDEX idx_prd_product_shelf_log_product ON prd_product_shelf_log (product_id, create_time);
CREATE INDEX idx_prd_product_shelf_log_type ON prd_product_shelf_log (operate_type, create_time);

-- ---------------------------------------------------------------------
-- 3. 定时上下架计划
-- ---------------------------------------------------------------------
CREATE TABLE prd_product_shelf_plan (
    id              bigint       NOT NULL,
    product_id      bigint       NOT NULL,
    plan_action     varchar(32)  NOT NULL,
    plan_time       timestamp(3) NOT NULL,
    status          varchar(32)  NOT NULL DEFAULT 'PENDING',
    executed_time   timestamp(3),
    fail_reason     varchar(500),
    remark          varchar(500),
    create_by       bigint,
    create_time     timestamp(3) NOT NULL DEFAULT CURRENT_TIMESTAMP,
    update_by       bigint,
    update_time     timestamp(3),
    version         integer      NOT NULL DEFAULT 0,
    del_flag        smallint     NOT NULL DEFAULT 0,
    CONSTRAINT pk_prd_product_shelf_plan PRIMARY KEY (id)
);

COMMENT ON TABLE prd_product_shelf_plan IS '定时上下架计划：按计划时间触发上架或下架，执行结果回写状态与失败原因';
COMMENT ON COLUMN prd_product_shelf_plan.id IS '主键，雪花 ID';
COMMENT ON COLUMN prd_product_shelf_plan.product_id IS '所属产品 ID';
COMMENT ON COLUMN prd_product_shelf_plan.plan_action IS '计划动作：SHELF-上架 / UNSHELF-下架';
COMMENT ON COLUMN prd_product_shelf_plan.plan_time IS '计划执行时间';
COMMENT ON COLUMN prd_product_shelf_plan.status IS '计划状态：PENDING-待执行 / EXECUTED-已执行 / FAILED-执行失败 / CANCELED-已取消';
COMMENT ON COLUMN prd_product_shelf_plan.executed_time IS '实际执行时间';
COMMENT ON COLUMN prd_product_shelf_plan.fail_reason IS '执行失败原因';
COMMENT ON COLUMN prd_product_shelf_plan.remark IS '备注';
COMMENT ON COLUMN prd_product_shelf_plan.create_by IS '创建人 userId';
COMMENT ON COLUMN prd_product_shelf_plan.create_time IS '创建时间';
COMMENT ON COLUMN prd_product_shelf_plan.update_by IS '更新人 userId';
COMMENT ON COLUMN prd_product_shelf_plan.update_time IS '更新时间';
COMMENT ON COLUMN prd_product_shelf_plan.version IS '乐观锁版本号';
COMMENT ON COLUMN prd_product_shelf_plan.del_flag IS '逻辑删除标记：0-未删除 / 1-已删除';

CREATE INDEX idx_prd_product_shelf_plan_product ON prd_product_shelf_plan (product_id, status);
CREATE INDEX idx_prd_product_shelf_plan_due ON prd_product_shelf_plan (status, plan_time);
