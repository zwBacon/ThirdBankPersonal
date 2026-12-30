-- =====================================================================
-- 产品中心 · 产品域（数据库：ydbank_product）
-- 版本：V1
-- 依据：docs/spec/11-appendix-model.md A.3、docs/spec/10-product.md
-- 规约：主键雪花 ID；必备审计字段；金额 decimal(20,2)、利率 decimal(12,8)、
--       时间 timestamp(3)、状态 varchar(32)；禁止物理外键；逻辑删除；
--       业务编号独立字段加唯一索引；查询条件字段建索引。
-- 注意：脚本一经执行禁止修改，变更须新增脚本。
-- =====================================================================

-- ---------------------------------------------------------------------
-- 1. 产品类型
-- ---------------------------------------------------------------------
CREATE TABLE prd_type (
    id              bigint       NOT NULL,
    prod_type_code  varchar(64)  NOT NULL,
    prod_type_name  varchar(128) NOT NULL,
    category        varchar(32)  NOT NULL DEFAULT 'DEPOSIT',
    field_version   integer      NOT NULL DEFAULT 1,
    sort_no         integer      NOT NULL DEFAULT 0,
    status          varchar(32)  NOT NULL DEFAULT 'ENABLED',
    remark          varchar(500),
    create_by       bigint,
    create_time     timestamp(3) NOT NULL DEFAULT CURRENT_TIMESTAMP,
    update_by       bigint,
    update_time     timestamp(3),
    version         integer      NOT NULL DEFAULT 0,
    del_flag        smallint     NOT NULL DEFAULT 0,
    CONSTRAINT pk_prd_type PRIMARY KEY (id)
);

COMMENT ON TABLE prd_type IS '产品类型：决定字段集合、附件清单与校验规则';
COMMENT ON COLUMN prd_type.id IS '主键，雪花 ID';
COMMENT ON COLUMN prd_type.prod_type_code IS '产品类型编码，全局唯一';
COMMENT ON COLUMN prd_type.prod_type_name IS '产品类型名称';
COMMENT ON COLUMN prd_type.category IS '产品大类：DEPOSIT-存款 / FINANCE-理财';
COMMENT ON COLUMN prd_type.field_version IS '当前字段定义版本号，产品创建时快照该版本';
COMMENT ON COLUMN prd_type.sort_no IS '排序号，升序排列';
COMMENT ON COLUMN prd_type.status IS '状态：ENABLED-启用 / DISABLED-停用';
COMMENT ON COLUMN prd_type.remark IS '备注';
COMMENT ON COLUMN prd_type.create_by IS '创建人 userId';
COMMENT ON COLUMN prd_type.create_time IS '创建时间';
COMMENT ON COLUMN prd_type.update_by IS '更新人 userId';
COMMENT ON COLUMN prd_type.update_time IS '更新时间';
COMMENT ON COLUMN prd_type.version IS '乐观锁版本号';
COMMENT ON COLUMN prd_type.del_flag IS '逻辑删除标记：0-未删除 / 1-已删除';

CREATE UNIQUE INDEX uk_prd_type_code ON prd_type (prod_type_code) WHERE del_flag = 0;
CREATE INDEX idx_prd_type_status ON prd_type (category, status);

-- ---------------------------------------------------------------------
-- 2. 产品字段定义（带版本）
-- ---------------------------------------------------------------------
CREATE TABLE prd_field_def (
    id              bigint       NOT NULL,
    prod_type_id    bigint       NOT NULL,
    def_version     integer      NOT NULL DEFAULT 1,
    field_code      varchar(64)  NOT NULL,
    field_name      varchar(128) NOT NULL,
    data_type       varchar(32)  NOT NULL,
    stage           varchar(32)  NOT NULL,
    group_name      varchar(64),
    required_flag   smallint     NOT NULL DEFAULT 0,
    validate_rule   varchar(500),
    dict_type_code  varchar(64),
    link_rule       varchar(500),
    sort_no         integer      NOT NULL DEFAULT 0,
    status          varchar(32)  NOT NULL DEFAULT 'ENABLED',
    remark          varchar(500),
    create_by       bigint,
    create_time     timestamp(3) NOT NULL DEFAULT CURRENT_TIMESTAMP,
    update_by       bigint,
    update_time     timestamp(3),
    version         integer      NOT NULL DEFAULT 0,
    del_flag        smallint     NOT NULL DEFAULT 0,
    CONSTRAINT pk_prd_field_def PRIMARY KEY (id)
);

COMMENT ON TABLE prd_field_def IS '产品字段定义：按产品类型与版本维护，字段集合驱动申报与发行表单';
COMMENT ON COLUMN prd_field_def.id IS '主键，雪花 ID';
COMMENT ON COLUMN prd_field_def.prod_type_id IS '所属产品类型 ID';
COMMENT ON COLUMN prd_field_def.def_version IS '字段定义版本号，产品创建时快照';
COMMENT ON COLUMN prd_field_def.field_code IS '字段编码，同类型同版本内唯一';
COMMENT ON COLUMN prd_field_def.field_name IS '字段名称';
COMMENT ON COLUMN prd_field_def.data_type IS '数据类型：STRING/NUMBER/AMOUNT/RATE/DATE/BOOLEAN/DICT';
COMMENT ON COLUMN prd_field_def.stage IS '所属阶段：DECLARE-申报 / ISSUE-发行';
COMMENT ON COLUMN prd_field_def.group_name IS '所属分组，对应表单分组标题';
COMMENT ON COLUMN prd_field_def.required_flag IS '是否必填：1-必填 / 0-非必填';
COMMENT ON COLUMN prd_field_def.validate_rule IS '校验规则，如长度、范围、正则';
COMMENT ON COLUMN prd_field_def.dict_type_code IS '字典来源编码，data_type 为 DICT 时使用';
COMMENT ON COLUMN prd_field_def.link_rule IS '联动规则，JSON 或表达式';
COMMENT ON COLUMN prd_field_def.sort_no IS '排序号，升序排列';
COMMENT ON COLUMN prd_field_def.status IS '状态：ENABLED-启用 / DISABLED-停用';
COMMENT ON COLUMN prd_field_def.remark IS '备注';
COMMENT ON COLUMN prd_field_def.create_by IS '创建人 userId';
COMMENT ON COLUMN prd_field_def.create_time IS '创建时间';
COMMENT ON COLUMN prd_field_def.update_by IS '更新人 userId';
COMMENT ON COLUMN prd_field_def.update_time IS '更新时间';
COMMENT ON COLUMN prd_field_def.version IS '乐观锁版本号';
COMMENT ON COLUMN prd_field_def.del_flag IS '逻辑删除标记：0-未删除 / 1-已删除';

CREATE UNIQUE INDEX uk_prd_field_def ON prd_field_def (prod_type_id, def_version, field_code) WHERE del_flag = 0;
CREATE INDEX idx_prd_field_def_type ON prd_field_def (prod_type_id, stage, sort_no);

-- ---------------------------------------------------------------------
-- 3. 产品附件类型
-- ---------------------------------------------------------------------
CREATE TABLE prd_attach_type (
    id               bigint       NOT NULL,
    prod_type_id     bigint       NOT NULL,
    attach_code      varchar(64)  NOT NULL,
    attach_name      varchar(128) NOT NULL,
    required_flag    smallint     NOT NULL DEFAULT 0,
    generable_flag   smallint     NOT NULL DEFAULT 0,
    doc_template_id  bigint,
    sort_no          integer      NOT NULL DEFAULT 0,
    status           varchar(32)  NOT NULL DEFAULT 'ENABLED',
    remark           varchar(500),
    create_by        bigint,
    create_time      timestamp(3) NOT NULL DEFAULT CURRENT_TIMESTAMP,
    update_by        bigint,
    update_time      timestamp(3),
    version          integer      NOT NULL DEFAULT 0,
    del_flag         smallint     NOT NULL DEFAULT 0,
    CONSTRAINT pk_prd_attach_type PRIMARY KEY (id)
);

COMMENT ON TABLE prd_attach_type IS '产品附件类型：按产品类型配置附件清单';
COMMENT ON COLUMN prd_attach_type.id IS '主键，雪花 ID';
COMMENT ON COLUMN prd_attach_type.prod_type_id IS '所属产品类型 ID';
COMMENT ON COLUMN prd_attach_type.attach_code IS '附件编码，同类型内唯一';
COMMENT ON COLUMN prd_attach_type.attach_name IS '附件名称';
COMMENT ON COLUMN prd_attach_type.required_flag IS '是否必需：1-必需 / 0-可选';
COMMENT ON COLUMN prd_attach_type.generable_flag IS '是否可生成：1-可生成 / 0-仅可上传';
COMMENT ON COLUMN prd_attach_type.doc_template_id IS '绑定的文档模板 ID，可生成附件使用';
COMMENT ON COLUMN prd_attach_type.sort_no IS '排序号，升序排列';
COMMENT ON COLUMN prd_attach_type.status IS '状态：ENABLED-启用 / DISABLED-停用';
COMMENT ON COLUMN prd_attach_type.remark IS '备注';
COMMENT ON COLUMN prd_attach_type.create_by IS '创建人 userId';
COMMENT ON COLUMN prd_attach_type.create_time IS '创建时间';
COMMENT ON COLUMN prd_attach_type.update_by IS '更新人 userId';
COMMENT ON COLUMN prd_attach_type.update_time IS '更新时间';
COMMENT ON COLUMN prd_attach_type.version IS '乐观锁版本号';
COMMENT ON COLUMN prd_attach_type.del_flag IS '逻辑删除标记：0-未删除 / 1-已删除';

CREATE UNIQUE INDEX uk_prd_attach_type_code ON prd_attach_type (prod_type_id, attach_code) WHERE del_flag = 0;
CREATE INDEX idx_prd_attach_type_type ON prd_attach_type (prod_type_id, sort_no);

-- ---------------------------------------------------------------------
-- 4. 产品模板
-- ---------------------------------------------------------------------
CREATE TABLE prd_template (
    id              bigint       NOT NULL,
    template_code   varchar(64)  NOT NULL,
    template_name   varchar(128) NOT NULL,
    prod_type_id    bigint       NOT NULL,
    catalog_id      bigint,
    preset_fields   text,
    status          varchar(32)  NOT NULL DEFAULT 'ENABLED',
    remark          varchar(500),
    create_by       bigint,
    create_time     timestamp(3) NOT NULL DEFAULT CURRENT_TIMESTAMP,
    update_by       bigint,
    update_time     timestamp(3),
    version         integer      NOT NULL DEFAULT 0,
    del_flag        smallint     NOT NULL DEFAULT 0,
    CONSTRAINT pk_prd_template PRIMARY KEY (id)
);

COMMENT ON TABLE prd_template IS '产品模板：预填字段值，新建产品时快速套用';
COMMENT ON COLUMN prd_template.id IS '主键，雪花 ID';
COMMENT ON COLUMN prd_template.template_code IS '模板编码，全局唯一';
COMMENT ON COLUMN prd_template.template_name IS '模板名称';
COMMENT ON COLUMN prd_template.prod_type_id IS '所属产品类型 ID';
COMMENT ON COLUMN prd_template.catalog_id IS '默认产品目录 ID';
COMMENT ON COLUMN prd_template.preset_fields IS '预填字段值，JSON 格式';
COMMENT ON COLUMN prd_template.status IS '状态：ENABLED-启用 / DISABLED-停用';
COMMENT ON COLUMN prd_template.remark IS '备注';
COMMENT ON COLUMN prd_template.create_by IS '创建人 userId';
COMMENT ON COLUMN prd_template.create_time IS '创建时间';
COMMENT ON COLUMN prd_template.update_by IS '更新人 userId';
COMMENT ON COLUMN prd_template.update_time IS '更新时间';
COMMENT ON COLUMN prd_template.version IS '乐观锁版本号';
COMMENT ON COLUMN prd_template.del_flag IS '逻辑删除标记：0-未删除 / 1-已删除';

CREATE UNIQUE INDEX uk_prd_template_code ON prd_template (template_code) WHERE del_flag = 0;
CREATE INDEX idx_prd_template_type ON prd_template (prod_type_id, status);

-- ---------------------------------------------------------------------
-- 5. 产品目录
-- ---------------------------------------------------------------------
CREATE TABLE prd_catalog (
    id              bigint       NOT NULL,
    catalog_code    varchar(64)  NOT NULL,
    catalog_name    varchar(128) NOT NULL,
    parent_id       bigint,
    catalog_path    varchar(512),
    catalog_level   integer      NOT NULL DEFAULT 1,
    sort_no         integer      NOT NULL DEFAULT 0,
    status          varchar(32)  NOT NULL DEFAULT 'ENABLED',
    remark          varchar(500),
    create_by       bigint,
    create_time     timestamp(3) NOT NULL DEFAULT CURRENT_TIMESTAMP,
    update_by       bigint,
    update_time     timestamp(3),
    version         integer      NOT NULL DEFAULT 0,
    del_flag        smallint     NOT NULL DEFAULT 0,
    CONSTRAINT pk_prd_catalog PRIMARY KEY (id)
);

COMMENT ON TABLE prd_catalog IS '产品目录：自关联树，用于产品归类与台账筛选';
COMMENT ON COLUMN prd_catalog.id IS '主键，雪花 ID';
COMMENT ON COLUMN prd_catalog.catalog_code IS '目录编码，全局唯一';
COMMENT ON COLUMN prd_catalog.catalog_name IS '目录名称';
COMMENT ON COLUMN prd_catalog.parent_id IS '上级目录 ID，顶级为空';
COMMENT ON COLUMN prd_catalog.catalog_path IS '目录层级路径，形如 /1/2/3';
COMMENT ON COLUMN prd_catalog.catalog_level IS '目录层级，根节点为 1';
COMMENT ON COLUMN prd_catalog.sort_no IS '排序号，升序排列';
COMMENT ON COLUMN prd_catalog.status IS '状态：ENABLED-启用 / DISABLED-停用';
COMMENT ON COLUMN prd_catalog.remark IS '备注';
COMMENT ON COLUMN prd_catalog.create_by IS '创建人 userId';
COMMENT ON COLUMN prd_catalog.create_time IS '创建时间';
COMMENT ON COLUMN prd_catalog.update_by IS '更新人 userId';
COMMENT ON COLUMN prd_catalog.update_time IS '更新时间';
COMMENT ON COLUMN prd_catalog.version IS '乐观锁版本号';
COMMENT ON COLUMN prd_catalog.del_flag IS '逻辑删除标记：0-未删除 / 1-已删除';

CREATE UNIQUE INDEX uk_prd_catalog_code ON prd_catalog (catalog_code) WHERE del_flag = 0;
CREATE INDEX idx_prd_catalog_parent ON prd_catalog (parent_id);

-- ---------------------------------------------------------------------
-- 6. 产品主表
-- ---------------------------------------------------------------------
CREATE TABLE prd_product (
    id                    bigint       NOT NULL,
    prod_code             varchar(64)  NOT NULL,
    prod_name             varchar(128) NOT NULL,
    prod_type_id          bigint       NOT NULL,
    prod_type_code        varchar(64)  NOT NULL,
    catalog_id            bigint,
    currency              varchar(8)   NOT NULL DEFAULT 'CNY',
    prod_status           varchar(32)  NOT NULL DEFAULT 'DRAFT',
    field_version         integer      NOT NULL DEFAULT 1,
    min_amount            decimal(20,2),
    exec_rate             decimal(12,8),
    term_value            integer,
    term_unit             varchar(16),
    sale_start_date       date,
    sale_end_date         date,
    value_date            date,
    maturity_date         date,
    declare_submit_time   timestamp(3),
    issue_complete_flag   smallint     NOT NULL DEFAULT 0,
    shelf_status          varchar(32)  NOT NULL DEFAULT 'OFF_SHELF',
    owner_user_id         bigint,
    remark                varchar(500),
    create_by             bigint,
    create_time           timestamp(3) NOT NULL DEFAULT CURRENT_TIMESTAMP,
    update_by             bigint,
    update_time           timestamp(3),
    version               integer      NOT NULL DEFAULT 0,
    del_flag              smallint     NOT NULL DEFAULT 0,
    CONSTRAINT pk_prd_product PRIMARY KEY (id)
);

COMMENT ON TABLE prd_product IS '产品主表：产品代码全局唯一，草稿态可改、提交后锁定、删除不释放代码';
COMMENT ON COLUMN prd_product.id IS '主键，雪花 ID';
COMMENT ON COLUMN prd_product.prod_code IS '产品代码，业务唯一，删除不释放';
COMMENT ON COLUMN prd_product.prod_name IS '产品名称';
COMMENT ON COLUMN prd_product.prod_type_id IS '产品类型 ID';
COMMENT ON COLUMN prd_product.prod_type_code IS '产品类型编码快照，便于跨服务只读查询';
COMMENT ON COLUMN prd_product.catalog_id IS '所属产品目录 ID';
COMMENT ON COLUMN prd_product.currency IS '币种，ISO 4217 代码';
COMMENT ON COLUMN prd_product.prod_status IS '产品状态：DRAFT-草稿 / DECLARE_PENDING-申报待审 / DECLARE_APPROVED-申报通过 / ISSUE_FILLING-发行补充中 / ISSUE_PENDING-发行待审 / ISSUE_APPROVED-发行通过 / ON_SHELF-已上架 / OFF_SHELF-已下架 / EXPIRED-到期 / CHANGING-变更审批中 / PENDING_APPROVAL-待审批';
COMMENT ON COLUMN prd_product.field_version IS '创建时快照的字段定义版本号';
COMMENT ON COLUMN prd_product.min_amount IS '起存金额';
COMMENT ON COLUMN prd_product.exec_rate IS '执行利率';
COMMENT ON COLUMN prd_product.term_value IS '存期数值';
COMMENT ON COLUMN prd_product.term_unit IS '存期单位：DAY-天 / MONTH-月 / YEAR-年';
COMMENT ON COLUMN prd_product.sale_start_date IS '发行起始日';
COMMENT ON COLUMN prd_product.sale_end_date IS '发行结束日';
COMMENT ON COLUMN prd_product.value_date IS '起息日';
COMMENT ON COLUMN prd_product.maturity_date IS '到期日';
COMMENT ON COLUMN prd_product.declare_submit_time IS '申报提交时间';
COMMENT ON COLUMN prd_product.issue_complete_flag IS '发行信息是否补充完整：1-完整 / 0-未完整';
COMMENT ON COLUMN prd_product.shelf_status IS '上下架状态：ON_SHELF-已上架 / OFF_SHELF-已下架';
COMMENT ON COLUMN prd_product.owner_user_id IS '产品归属用户 userId，用于数据范围过滤';
COMMENT ON COLUMN prd_product.remark IS '备注';
COMMENT ON COLUMN prd_product.create_by IS '创建人 userId';
COMMENT ON COLUMN prd_product.create_time IS '创建时间';
COMMENT ON COLUMN prd_product.update_by IS '更新人 userId';
COMMENT ON COLUMN prd_product.update_time IS '更新时间';
COMMENT ON COLUMN prd_product.version IS '乐观锁版本号';
COMMENT ON COLUMN prd_product.del_flag IS '逻辑删除标记：0-未删除 / 1-已删除';

CREATE UNIQUE INDEX uk_prd_product_code ON prd_product (prod_code) WHERE del_flag = 0;
CREATE INDEX idx_prd_product_name ON prd_product (prod_name);
CREATE INDEX idx_prd_product_type ON prd_product (prod_type_id, prod_status);
CREATE INDEX idx_prd_product_status ON prd_product (prod_status, declare_submit_time);
CREATE INDEX idx_prd_product_catalog ON prd_product (catalog_id);
CREATE INDEX idx_prd_product_owner ON prd_product (owner_user_id);

-- ---------------------------------------------------------------------
-- 7. 产品扩展要素
-- ---------------------------------------------------------------------
CREATE TABLE prd_product_ext (
    id              bigint       NOT NULL,
    product_id      bigint       NOT NULL,
    field_code      varchar(64)  NOT NULL,
    field_value     varchar(2000),
    stage           varchar(32)  NOT NULL,
    field_version   integer      NOT NULL,
    group_name      varchar(64),
    sort_no         integer      NOT NULL DEFAULT 0,
    remark          varchar(500),
    create_by       bigint,
    create_time     timestamp(3) NOT NULL DEFAULT CURRENT_TIMESTAMP,
    update_by       bigint,
    update_time     timestamp(3),
    version         integer      NOT NULL DEFAULT 0,
    del_flag        smallint     NOT NULL DEFAULT 0,
    CONSTRAINT pk_prd_product_ext PRIMARY KEY (id)
);

COMMENT ON TABLE prd_product_ext IS '产品扩展要素：按字段定义逐行存储，字段集合随产品类型变化';
COMMENT ON COLUMN prd_product_ext.id IS '主键，雪花 ID';
COMMENT ON COLUMN prd_product_ext.product_id IS '所属产品 ID';
COMMENT ON COLUMN prd_product_ext.field_code IS '字段编码';
COMMENT ON COLUMN prd_product_ext.field_value IS '字段值，统一以字符串存储，按定义类型解析';
COMMENT ON COLUMN prd_product_ext.stage IS '所属阶段：DECLARE-申报 / ISSUE-发行';
COMMENT ON COLUMN prd_product_ext.field_version IS '字段定义版本号快照';
COMMENT ON COLUMN prd_product_ext.group_name IS '字段分组快照';
COMMENT ON COLUMN prd_product_ext.sort_no IS '排序号，升序排列';
COMMENT ON COLUMN prd_product_ext.remark IS '备注';
COMMENT ON COLUMN prd_product_ext.create_by IS '创建人 userId';
COMMENT ON COLUMN prd_product_ext.create_time IS '创建时间';
COMMENT ON COLUMN prd_product_ext.update_by IS '更新人 userId';
COMMENT ON COLUMN prd_product_ext.update_time IS '更新时间';
COMMENT ON COLUMN prd_product_ext.version IS '乐观锁版本号';
COMMENT ON COLUMN prd_product_ext.del_flag IS '逻辑删除标记：0-未删除 / 1-已删除';

CREATE UNIQUE INDEX uk_prd_product_ext ON prd_product_ext (product_id, field_code) WHERE del_flag = 0;
CREATE INDEX idx_prd_product_ext_stage ON prd_product_ext (product_id, stage);

-- ---------------------------------------------------------------------
-- 8. 产品销售渠道
-- ---------------------------------------------------------------------
CREATE TABLE prd_product_channel (
    id              bigint       NOT NULL,
    product_id      bigint       NOT NULL,
    channel_code    varchar(64)  NOT NULL,
    channel_name    varchar(128),
    publish_status  varchar(32)  NOT NULL DEFAULT 'UNPUBLISHED',
    publish_time    timestamp(3),
    remark          varchar(500),
    create_by       bigint,
    create_time     timestamp(3) NOT NULL DEFAULT CURRENT_TIMESTAMP,
    update_by       bigint,
    update_time     timestamp(3),
    version         integer      NOT NULL DEFAULT 0,
    del_flag        smallint     NOT NULL DEFAULT 0,
    CONSTRAINT pk_prd_product_channel PRIMARY KEY (id)
);

COMMENT ON TABLE prd_product_channel IS '产品销售渠道：可售渠道与渠道发布状态';
COMMENT ON COLUMN prd_product_channel.id IS '主键，雪花 ID';
COMMENT ON COLUMN prd_product_channel.product_id IS '所属产品 ID';
COMMENT ON COLUMN prd_product_channel.channel_code IS '渠道编码';
COMMENT ON COLUMN prd_product_channel.channel_name IS '渠道名称';
COMMENT ON COLUMN prd_product_channel.publish_status IS '发布状态：UNPUBLISHED-未发布 / PUBLISHED-已发布 / OFFLINE-已下线';
COMMENT ON COLUMN prd_product_channel.publish_time IS '发布时间';
COMMENT ON COLUMN prd_product_channel.remark IS '备注';
COMMENT ON COLUMN prd_product_channel.create_by IS '创建人 userId';
COMMENT ON COLUMN prd_product_channel.create_time IS '创建时间';
COMMENT ON COLUMN prd_product_channel.update_by IS '更新人 userId';
COMMENT ON COLUMN prd_product_channel.update_time IS '更新时间';
COMMENT ON COLUMN prd_product_channel.version IS '乐观锁版本号';
COMMENT ON COLUMN prd_product_channel.del_flag IS '逻辑删除标记：0-未删除 / 1-已删除';

CREATE UNIQUE INDEX uk_prd_product_channel ON prd_product_channel (product_id, channel_code) WHERE del_flag = 0;
CREATE INDEX idx_prd_product_channel_status ON prd_product_channel (channel_code, publish_status);

-- ---------------------------------------------------------------------
-- 9. 产品版本
-- ---------------------------------------------------------------------
CREATE TABLE prd_product_version (
    id              bigint       NOT NULL,
    product_id      bigint       NOT NULL,
    version_no      integer      NOT NULL,
    change_type     varchar(32)  NOT NULL,
    change_reason   varchar(500),
    before_value    text,
    after_value     text,
    effective_date  date,
    change_status   varchar(32)  NOT NULL DEFAULT 'DRAFT',
    instance_id     bigint,
    remark          varchar(500),
    create_by       bigint,
    create_time     timestamp(3) NOT NULL DEFAULT CURRENT_TIMESTAMP,
    update_by       bigint,
    update_time     timestamp(3),
    version         integer      NOT NULL DEFAULT 0,
    del_flag        smallint     NOT NULL DEFAULT 0,
    CONSTRAINT pk_prd_product_version PRIMARY KEY (id)
);

COMMENT ON TABLE prd_product_version IS '产品版本：记录产品要素变更前后值与生效日期，已生效版本不可覆盖';
COMMENT ON COLUMN prd_product_version.id IS '主键，雪花 ID';
COMMENT ON COLUMN prd_product_version.product_id IS '所属产品 ID';
COMMENT ON COLUMN prd_product_version.version_no IS '版本号，从 1 递增';
COMMENT ON COLUMN prd_product_version.change_type IS '变更类型：CREATE-创建 / DECLARE-申报 / ISSUE-发行 / CHANGE-存续期变更 / FORCE-强制变更';
COMMENT ON COLUMN prd_product_version.change_reason IS '变更原因';
COMMENT ON COLUMN prd_product_version.before_value IS '变更前要素快照，JSON 格式';
COMMENT ON COLUMN prd_product_version.after_value IS '变更后要素快照，JSON 格式';
COMMENT ON COLUMN prd_product_version.effective_date IS '变更生效日期';
COMMENT ON COLUMN prd_product_version.change_status IS '变更状态：DRAFT-草稿 / APPROVING-审批中 / EFFECTIVE-已生效 / REJECTED-已拒绝';
COMMENT ON COLUMN prd_product_version.instance_id IS '关联审批实例 ID';
COMMENT ON COLUMN prd_product_version.remark IS '备注';
COMMENT ON COLUMN prd_product_version.create_by IS '创建人 userId';
COMMENT ON COLUMN prd_product_version.create_time IS '创建时间';
COMMENT ON COLUMN prd_product_version.update_by IS '更新人 userId';
COMMENT ON COLUMN prd_product_version.update_time IS '更新时间';
COMMENT ON COLUMN prd_product_version.version IS '乐观锁版本号';
COMMENT ON COLUMN prd_product_version.del_flag IS '逻辑删除标记：0-未删除 / 1-已删除';

CREATE UNIQUE INDEX uk_prd_product_version_no ON prd_product_version (product_id, version_no) WHERE del_flag = 0;
CREATE INDEX idx_prd_product_version_effective ON prd_product_version (product_id, effective_date);
CREATE INDEX idx_prd_product_version_status ON prd_product_version (change_status);

-- ---------------------------------------------------------------------
-- 10. 文档模板
-- ---------------------------------------------------------------------
CREATE TABLE prd_doc_template (
    id              bigint       NOT NULL,
    template_code   varchar(64)  NOT NULL,
    template_name   varchar(128) NOT NULL,
    template_type   varchar(32)  NOT NULL DEFAULT 'GENERATABLE',
    prod_type_id    bigint,
    file_id         bigint,
    script_code     varchar(128),
    script_params   varchar(1000),
    status          varchar(32)  NOT NULL DEFAULT 'DISABLED',
    remark          varchar(500),
    create_by       bigint,
    create_time     timestamp(3) NOT NULL DEFAULT CURRENT_TIMESTAMP,
    update_by       bigint,
    update_time     timestamp(3),
    version         integer      NOT NULL DEFAULT 0,
    del_flag        smallint     NOT NULL DEFAULT 0,
    CONSTRAINT pk_prd_doc_template PRIMARY KEY (id)
);

COMMENT ON TABLE prd_doc_template IS '文档模板：扫描占位符并绑定取数脚本，占位符未完成映射不可启用';
COMMENT ON COLUMN prd_doc_template.id IS '主键，雪花 ID';
COMMENT ON COLUMN prd_doc_template.template_code IS '模板编码，全局唯一';
COMMENT ON COLUMN prd_doc_template.template_name IS '模板名称';
COMMENT ON COLUMN prd_doc_template.template_type IS '模板类型：GENERATABLE-可生成 / FIXED-固定文件';
COMMENT ON COLUMN prd_doc_template.prod_type_id IS '所属产品类型 ID，可空表示通用';
COMMENT ON COLUMN prd_doc_template.file_id IS '模板文件 ID，指向文件柜';
COMMENT ON COLUMN prd_doc_template.script_code IS '取数脚本编码，仅可选择已注册脚本';
COMMENT ON COLUMN prd_doc_template.script_params IS '脚本参数配置，JSON 格式';
COMMENT ON COLUMN prd_doc_template.status IS '状态：ENABLED-启用 / DISABLED-停用';
COMMENT ON COLUMN prd_doc_template.remark IS '备注';
COMMENT ON COLUMN prd_doc_template.create_by IS '创建人 userId';
COMMENT ON COLUMN prd_doc_template.create_time IS '创建时间';
COMMENT ON COLUMN prd_doc_template.update_by IS '更新人 userId';
COMMENT ON COLUMN prd_doc_template.update_time IS '更新时间';
COMMENT ON COLUMN prd_doc_template.version IS '乐观锁版本号';
COMMENT ON COLUMN prd_doc_template.del_flag IS '逻辑删除标记：0-未删除 / 1-已删除';

CREATE UNIQUE INDEX uk_prd_doc_template_code ON prd_doc_template (template_code) WHERE del_flag = 0;
CREATE INDEX idx_prd_doc_template_type ON prd_doc_template (prod_type_id, status);

-- ---------------------------------------------------------------------
-- 11. 文档模板占位符
-- ---------------------------------------------------------------------
CREATE TABLE prd_doc_placeholder (
    id                bigint       NOT NULL,
    template_id       bigint       NOT NULL,
    placeholder_code  varchar(128) NOT NULL,
    placeholder_name  varchar(128),
    source_type       varchar(32)  NOT NULL DEFAULT 'SCRIPT',
    field_code        varchar(64),
    default_value     varchar(255),
    mapped_flag       smallint     NOT NULL DEFAULT 0,
    sort_no           integer      NOT NULL DEFAULT 0,
    remark            varchar(500),
    create_by         bigint,
    create_time       timestamp(3) NOT NULL DEFAULT CURRENT_TIMESTAMP,
    update_by         bigint,
    update_time       timestamp(3),
    version           integer      NOT NULL DEFAULT 0,
    del_flag          smallint     NOT NULL DEFAULT 0,
    CONSTRAINT pk_prd_doc_placeholder PRIMARY KEY (id)
);

COMMENT ON TABLE prd_doc_placeholder IS '文档模板占位符：上传后自动扫描生成清单，并与取数脚本输出字段建立映射';
COMMENT ON COLUMN prd_doc_placeholder.id IS '主键，雪花 ID';
COMMENT ON COLUMN prd_doc_placeholder.template_id IS '所属文档模板 ID';
COMMENT ON COLUMN prd_doc_placeholder.placeholder_code IS '占位符编码，模板内唯一';
COMMENT ON COLUMN prd_doc_placeholder.placeholder_name IS '占位符显示名称';
COMMENT ON COLUMN prd_doc_placeholder.source_type IS '取数来源：SCRIPT-脚本字段 / FIELD-产品字段 / CONSTANT-常量';
COMMENT ON COLUMN prd_doc_placeholder.field_code IS '映射的字段编码';
COMMENT ON COLUMN prd_doc_placeholder.default_value IS '默认值';
COMMENT ON COLUMN prd_doc_placeholder.mapped_flag IS '是否已完成映射：1-已完成 / 0-未完成';
COMMENT ON COLUMN prd_doc_placeholder.sort_no IS '排序号，升序排列';
COMMENT ON COLUMN prd_doc_placeholder.remark IS '备注';
COMMENT ON COLUMN prd_doc_placeholder.create_by IS '创建人 userId';
COMMENT ON COLUMN prd_doc_placeholder.create_time IS '创建时间';
COMMENT ON COLUMN prd_doc_placeholder.update_by IS '更新人 userId';
COMMENT ON COLUMN prd_doc_placeholder.update_time IS '更新时间';
COMMENT ON COLUMN prd_doc_placeholder.version IS '乐观锁版本号';
COMMENT ON COLUMN prd_doc_placeholder.del_flag IS '逻辑删除标记：0-未删除 / 1-已删除';

CREATE UNIQUE INDEX uk_prd_doc_placeholder ON prd_doc_placeholder (template_id, placeholder_code) WHERE del_flag = 0;
CREATE INDEX idx_prd_doc_placeholder_template ON prd_doc_placeholder (template_id, mapped_flag);

-- ---------------------------------------------------------------------
-- 12. 文件生成批次
-- ---------------------------------------------------------------------
CREATE TABLE prd_gen_batch (
    id              bigint       NOT NULL,
    batch_no        varchar(64)  NOT NULL,
    biz_type        varchar(64)  NOT NULL,
    product_id      bigint,
    gen_type        varchar(32)  NOT NULL DEFAULT 'ATTACHMENT',
    total_count     integer      NOT NULL DEFAULT 0,
    success_count   integer      NOT NULL DEFAULT 0,
    fail_count      integer      NOT NULL DEFAULT 0,
    status          varchar(32)  NOT NULL DEFAULT 'PENDING',
    start_time      timestamp(3),
    end_time        timestamp(3),
    remark          varchar(500),
    create_by       bigint,
    create_time     timestamp(3) NOT NULL DEFAULT CURRENT_TIMESTAMP,
    update_by       bigint,
    update_time     timestamp(3),
    version         integer      NOT NULL DEFAULT 0,
    del_flag        smallint     NOT NULL DEFAULT 0,
    CONSTRAINT pk_prd_gen_batch PRIMARY KEY (id)
);

COMMENT ON TABLE prd_gen_batch IS '文件生成批次：一键生成附件为异步批次任务，接口返回批次号供页面轮询';
COMMENT ON COLUMN prd_gen_batch.id IS '主键，雪花 ID';
COMMENT ON COLUMN prd_gen_batch.batch_no IS '批次号，业务唯一';
COMMENT ON COLUMN prd_gen_batch.biz_type IS '业务类型，如 PRODUCT_ATTACHMENT / PRODUCT_DOC';
COMMENT ON COLUMN prd_gen_batch.product_id IS '所属产品 ID';
COMMENT ON COLUMN prd_gen_batch.gen_type IS '生成类型：ATTACHMENT-附件 / DOC-文档';
COMMENT ON COLUMN prd_gen_batch.total_count IS '应生成总数';
COMMENT ON COLUMN prd_gen_batch.success_count IS '成功数';
COMMENT ON COLUMN prd_gen_batch.fail_count IS '失败数';
COMMENT ON COLUMN prd_gen_batch.status IS '批次状态：PENDING-待执行 / RUNNING-执行中 / SUCCESS-全部成功 / PARTIAL-部分成功 / FAILED-全部失败';
COMMENT ON COLUMN prd_gen_batch.start_time IS '批次开始时间';
COMMENT ON COLUMN prd_gen_batch.end_time IS '批次结束时间';
COMMENT ON COLUMN prd_gen_batch.remark IS '备注';
COMMENT ON COLUMN prd_gen_batch.create_by IS '创建人 userId';
COMMENT ON COLUMN prd_gen_batch.create_time IS '创建时间';
COMMENT ON COLUMN prd_gen_batch.update_by IS '更新人 userId';
COMMENT ON COLUMN prd_gen_batch.update_time IS '更新时间';
COMMENT ON COLUMN prd_gen_batch.version IS '乐观锁版本号';
COMMENT ON COLUMN prd_gen_batch.del_flag IS '逻辑删除标记：0-未删除 / 1-已删除';

CREATE UNIQUE INDEX uk_prd_gen_batch_no ON prd_gen_batch (batch_no) WHERE del_flag = 0;
CREATE INDEX idx_prd_gen_batch_product ON prd_gen_batch (product_id, status);
CREATE INDEX idx_prd_gen_batch_status ON prd_gen_batch (status, create_time);

-- ---------------------------------------------------------------------
-- 13. 文件生成明细
-- ---------------------------------------------------------------------
CREATE TABLE prd_gen_detail (
    id              bigint       NOT NULL,
    batch_id        bigint       NOT NULL,
    product_id      bigint,
    attach_type_id  bigint,
    attach_code     varchar(64),
    target_type     varchar(64),
    target_id       varchar(64),
    file_id         bigint,
    status          varchar(32)  NOT NULL DEFAULT 'PENDING',
    fail_reason     varchar(500),
    retry_count     integer      NOT NULL DEFAULT 0,
    start_time      timestamp(3),
    end_time        timestamp(3),
    remark          varchar(500),
    create_by       bigint,
    create_time     timestamp(3) NOT NULL DEFAULT CURRENT_TIMESTAMP,
    update_by       bigint,
    update_time     timestamp(3),
    version         integer      NOT NULL DEFAULT 0,
    del_flag        smallint     NOT NULL DEFAULT 0,
    CONSTRAINT pk_prd_gen_detail PRIMARY KEY (id)
);

COMMENT ON TABLE prd_gen_detail IS '文件生成明细：记录批次内每个附件/文档的生成状态，支持失败重试与续生成';
COMMENT ON COLUMN prd_gen_detail.id IS '主键，雪花 ID';
COMMENT ON COLUMN prd_gen_detail.batch_id IS '所属生成批次 ID';
COMMENT ON COLUMN prd_gen_detail.product_id IS '所属产品 ID';
COMMENT ON COLUMN prd_gen_detail.attach_type_id IS '附件类型 ID，附件生成时使用';
COMMENT ON COLUMN prd_gen_detail.attach_code IS '附件类型编码快照';
COMMENT ON COLUMN prd_gen_detail.target_type IS '生成目标类型，如附件类型编码 / 文档模板编码';
COMMENT ON COLUMN prd_gen_detail.target_id IS '生成目标 ID';
COMMENT ON COLUMN prd_gen_detail.file_id IS '生成成功后的文件 ID';
COMMENT ON COLUMN prd_gen_detail.status IS '生成状态：PENDING-待执行 / RUNNING-执行中 / SUCCESS-成功 / FAILED-失败 / SKIPPED-跳过';
COMMENT ON COLUMN prd_gen_detail.fail_reason IS '失败原因';
COMMENT ON COLUMN prd_gen_detail.retry_count IS '重试次数';
COMMENT ON COLUMN prd_gen_detail.start_time IS '开始时间';
COMMENT ON COLUMN prd_gen_detail.end_time IS '结束时间';
COMMENT ON COLUMN prd_gen_detail.remark IS '备注';
COMMENT ON COLUMN prd_gen_detail.create_by IS '创建人 userId';
COMMENT ON COLUMN prd_gen_detail.create_time IS '创建时间';
COMMENT ON COLUMN prd_gen_detail.update_by IS '更新人 userId';
COMMENT ON COLUMN prd_gen_detail.update_time IS '更新时间';
COMMENT ON COLUMN prd_gen_detail.version IS '乐观锁版本号';
COMMENT ON COLUMN prd_gen_detail.del_flag IS '逻辑删除标记：0-未删除 / 1-已删除';

CREATE INDEX idx_prd_gen_detail_batch ON prd_gen_detail (batch_id, status);
CREATE INDEX idx_prd_gen_detail_product ON prd_gen_detail (product_id);
