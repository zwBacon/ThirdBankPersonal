
ALTER TABLE prd_doc_template ADD COLUMN content text;
COMMENT ON COLUMN prd_doc_template.content IS '模板正文：占位符扫描与渲染源，文件本体仍存于对象存储（file_id）';

CREATE TABLE prd_product_file (
    id              bigint       NOT NULL,
    product_id      bigint       NOT NULL,
    file_code       varchar(128) NOT NULL,
    file_name       varchar(256) NOT NULL,
    file_type       varchar(32)  NOT NULL,
    attach_code     varchar(64),
    source_type     varchar(32)  NOT NULL DEFAULT 'GENERATED',
    file_id         bigint       NOT NULL,
    version_no      integer      NOT NULL DEFAULT 1,
    ref_flag        smallint     NOT NULL DEFAULT 0,
    status          varchar(32)  NOT NULL DEFAULT 'ENABLED',
    remark          varchar(500),
    create_by       bigint,
    create_time     timestamp(3) NOT NULL DEFAULT CURRENT_TIMESTAMP,
    update_by       bigint,
    update_time     timestamp(3),
    version         integer      NOT NULL DEFAULT 0,
    del_flag        smallint     NOT NULL DEFAULT 0,
    CONSTRAINT pk_prd_product_file PRIMARY KEY (id)
);

COMMENT ON TABLE prd_product_file IS '产品文件登记簿：审批单与产品附件统一登记，支撑文件管理、版本管理与引用保护';
COMMENT ON COLUMN prd_product_file.id IS '主键，雪花 ID';
COMMENT ON COLUMN prd_product_file.product_id IS '所属产品 ID';
COMMENT ON COLUMN prd_product_file.file_code IS '文件业务编码，同一产品内同名文件共用编码并递增版本';
COMMENT ON COLUMN prd_product_file.file_name IS '文件名';
COMMENT ON COLUMN prd_product_file.file_type IS '文件类型：APPROVAL-审批单 / ATTACHMENT-产品附件';
COMMENT ON COLUMN prd_product_file.attach_code IS '附件编码，附件类文件使用';
COMMENT ON COLUMN prd_product_file.source_type IS '来源：GENERATED-生成 / UPLOADED-上传';
COMMENT ON COLUMN prd_product_file.file_id IS '文件柜文件 ID';
COMMENT ON COLUMN prd_product_file.version_no IS '文件版本号，同一文件编码从 1 递增';
COMMENT ON COLUMN prd_product_file.ref_flag IS '是否被审批引用：1-已引用（不可删除）/ 0-未引用';
COMMENT ON COLUMN prd_product_file.status IS '版本状态：ENABLED-当前版本 / HISTORY-历史版本';
COMMENT ON COLUMN prd_product_file.remark IS '备注';
COMMENT ON COLUMN prd_product_file.create_by IS '创建人 userId';
COMMENT ON COLUMN prd_product_file.create_time IS '创建时间';
COMMENT ON COLUMN prd_product_file.update_by IS '更新人 userId';
COMMENT ON COLUMN prd_product_file.update_time IS '更新时间';
COMMENT ON COLUMN prd_product_file.version IS '乐观锁版本号';
COMMENT ON COLUMN prd_product_file.del_flag IS '逻辑删除标记：0-未删除 / 1-已删除';

CREATE UNIQUE INDEX uk_prd_product_file_version
    ON prd_product_file (product_id, file_code, version_no) WHERE del_flag = 0;
CREATE INDEX idx_prd_product_file_product
    ON prd_product_file (product_id, file_type, status);
