-- =====================================================================
-- 配置中心 · 平台能力域（数据库：ydbank_config）
-- 版本：V2
-- 依据：docs/spec/11-appendix-model.md A.2、docs/spec/09-platform.md
-- 规约：平台能力表全部携带 module_code，按 module_code 隔离；
--       主键雪花 ID；必备审计字段；禁止物理外键；逻辑删除；查询条件字段建索引。
-- 注意：脚本一经执行禁止修改，变更须新增脚本。
-- =====================================================================

-- ---------------------------------------------------------------------
-- 1. 审批流模板
-- ---------------------------------------------------------------------
CREATE TABLE plt_approval_flow (
    id              bigint       NOT NULL,
    module_code     varchar(32)  NOT NULL,
    flow_code       varchar(64)  NOT NULL,
    flow_name       varchar(128) NOT NULL,
    biz_type        varchar(64)  NOT NULL,
    title_prefix    varchar(64)  NOT NULL DEFAULT ('$' || '{bizTitle}-'),
    title_suffix    varchar(128),
    flow_desc       varchar(500),
    cc_user_ids     varchar(1000),
    status          varchar(32)  NOT NULL DEFAULT 'DISABLED',
    remark          varchar(500),
    create_by       bigint,
    create_time     timestamp(3) NOT NULL DEFAULT CURRENT_TIMESTAMP,
    update_by       bigint,
    update_time     timestamp(3),
    version         integer      NOT NULL DEFAULT 0,
    del_flag        smallint     NOT NULL DEFAULT 0,
    CONSTRAINT pk_plt_approval_flow PRIMARY KEY (id)
);

COMMENT ON TABLE plt_approval_flow IS '审批流模板：同一模块同一业务类型仅允许一条启用中的模板';
COMMENT ON COLUMN plt_approval_flow.id IS '主键，雪花 ID';
COMMENT ON COLUMN plt_approval_flow.module_code IS '所属模块编码，数据按模块隔离';
COMMENT ON COLUMN plt_approval_flow.flow_code IS '审批流编号，后端生成，前端不展示';
COMMENT ON COLUMN plt_approval_flow.flow_name IS '审批流名称';
COMMENT ON COLUMN plt_approval_flow.biz_type IS '业务类型，与模块组合唯一确定启用模板';
COMMENT ON COLUMN plt_approval_flow.title_prefix IS '标题模板固定前缀，由业务侧替换 bizTitle 占位符后拼接';
COMMENT ON COLUMN plt_approval_flow.title_suffix IS '标题模板自定义后缀';
COMMENT ON COLUMN plt_approval_flow.flow_desc IS '流程说明';
COMMENT ON COLUMN plt_approval_flow.cc_user_ids IS '抄送人 userId 列表，英文逗号分隔，可空';
COMMENT ON COLUMN plt_approval_flow.status IS '状态：ENABLED-启用 / DISABLED-停用';
COMMENT ON COLUMN plt_approval_flow.remark IS '备注';
COMMENT ON COLUMN plt_approval_flow.create_by IS '创建人 userId';
COMMENT ON COLUMN plt_approval_flow.create_time IS '创建时间';
COMMENT ON COLUMN plt_approval_flow.update_by IS '更新人 userId';
COMMENT ON COLUMN plt_approval_flow.update_time IS '更新时间';
COMMENT ON COLUMN plt_approval_flow.version IS '乐观锁版本号';
COMMENT ON COLUMN plt_approval_flow.del_flag IS '逻辑删除标记：0-未删除 / 1-已删除';

CREATE UNIQUE INDEX uk_plt_approval_flow_code ON plt_approval_flow (flow_code) WHERE del_flag = 0;
CREATE UNIQUE INDEX uk_plt_approval_flow_biz_active
    ON plt_approval_flow (module_code, biz_type) WHERE status = 'ENABLED' AND del_flag = 0;
CREATE INDEX idx_plt_approval_flow_module ON plt_approval_flow (module_code, biz_type, status);

-- ---------------------------------------------------------------------
-- 2. 审批节点
-- ---------------------------------------------------------------------
CREATE TABLE plt_approval_node (
    id                bigint       NOT NULL,
    module_code       varchar(32)  NOT NULL,
    flow_id           bigint       NOT NULL,
    node_code         varchar(64)  NOT NULL,
    node_name         varchar(128) NOT NULL,
    node_seq          integer      NOT NULL,
    resolver_type     varchar(32)  NOT NULL,
    org_id            bigint,
    dept_id           bigint,
    position_id       bigint,
    approver_id       bigint,
    delegate_user_id  bigint,
    back_strategy     varchar(32)  NOT NULL DEFAULT 'PREV_NODE',
    opinion_required  smallint     NOT NULL DEFAULT 0,
    timeout_strategy  varchar(32)  NOT NULL DEFAULT 'REMIND_BACK',
    timeout_workdays  integer,
    status            varchar(32)  NOT NULL DEFAULT 'ENABLED',
    remark            varchar(500),
    create_by         bigint,
    create_time       timestamp(3) NOT NULL DEFAULT CURRENT_TIMESTAMP,
    update_by         bigint,
    update_time       timestamp(3),
    version           integer      NOT NULL DEFAULT 0,
    del_flag          smallint     NOT NULL DEFAULT 0,
    CONSTRAINT pk_plt_approval_node PRIMARY KEY (id)
);

COMMENT ON TABLE plt_approval_node IS '审批节点：归属审批流模板，提交时快照到实例';
COMMENT ON COLUMN plt_approval_node.id IS '主键，雪花 ID';
COMMENT ON COLUMN plt_approval_node.module_code IS '所属模块编码，数据按模块隔离';
COMMENT ON COLUMN plt_approval_node.flow_id IS '所属审批流模板 ID';
COMMENT ON COLUMN plt_approval_node.node_code IS '节点编号，后端生成';
COMMENT ON COLUMN plt_approval_node.node_name IS '节点名称，固定三节点为初审/复审/终审';
COMMENT ON COLUMN plt_approval_node.node_seq IS '节点顺序，从 1 开始，至少保留一个节点';
COMMENT ON COLUMN plt_approval_node.resolver_type IS '审批人解析方式：POSITION-按岗位解析 / SPECIFIED-指定人';
COMMENT ON COLUMN plt_approval_node.org_id IS '审批人机构 ID，按岗位解析时使用';
COMMENT ON COLUMN plt_approval_node.dept_id IS '审批人部门 ID，按岗位解析时使用';
COMMENT ON COLUMN plt_approval_node.position_id IS '审批人岗位 ID，按岗位解析时使用';
COMMENT ON COLUMN plt_approval_node.approver_id IS '指定审批人 userId，指定人方式使用';
COMMENT ON COLUMN plt_approval_node.delegate_user_id IS '指定审批人的代理人 userId，指定人方式必须配置';
COMMENT ON COLUMN plt_approval_node.back_strategy IS '退回策略：PREV_NODE-退回上一节点 / SPECIFIED_NODE-退回指定节点 / TERMINATE-终止流程';
COMMENT ON COLUMN plt_approval_node.opinion_required IS '审批意见是否必填：1-必填 / 0-非必填';
COMMENT ON COLUMN plt_approval_node.timeout_strategy IS '超时策略：REMIND-提醒 / ESCALATE-上升上级 / BACK_SUBMITTER-退回提交人 / TERMINATE-终止流程';
COMMENT ON COLUMN plt_approval_node.timeout_workdays IS '单节点时限（工作日），为空时按紧急程度默认值计算';
COMMENT ON COLUMN plt_approval_node.status IS '状态：ENABLED-启用 / DISABLED-停用';
COMMENT ON COLUMN plt_approval_node.remark IS '备注';
COMMENT ON COLUMN plt_approval_node.create_by IS '创建人 userId';
COMMENT ON COLUMN plt_approval_node.create_time IS '创建时间';
COMMENT ON COLUMN plt_approval_node.update_by IS '更新人 userId';
COMMENT ON COLUMN plt_approval_node.update_time IS '更新时间';
COMMENT ON COLUMN plt_approval_node.version IS '乐观锁版本号';
COMMENT ON COLUMN plt_approval_node.del_flag IS '逻辑删除标记：0-未删除 / 1-已删除';

CREATE UNIQUE INDEX uk_plt_approval_node_code ON plt_approval_node (flow_id, node_code) WHERE del_flag = 0;
CREATE INDEX idx_plt_approval_node_flow ON plt_approval_node (flow_id, node_seq);
CREATE INDEX idx_plt_approval_node_module ON plt_approval_node (module_code);

-- ---------------------------------------------------------------------
-- 3. 审批实例
-- ---------------------------------------------------------------------
CREATE TABLE plt_approval_instance (
    id                 bigint       NOT NULL,
    module_code        varchar(32)  NOT NULL,
    instance_no        varchar(64)  NOT NULL,
    flow_id            bigint,
    flow_name          varchar(128),
    biz_type           varchar(64)  NOT NULL,
    biz_id             varchar(64)  NOT NULL,
    biz_no             varchar(128),
    title              varchar(255) NOT NULL,
    urgency            varchar(32)  NOT NULL DEFAULT 'NORMAL',
    submit_user_id     bigint       NOT NULL,
    submit_user_name   varchar(64),
    submit_time        timestamp(3),
    current_node_id    bigint,
    current_node_name  varchar(128),
    status             varchar(32)  NOT NULL DEFAULT 'PENDING_SUBMIT',
    node_snapshot      text,
    timeout_count      integer      NOT NULL DEFAULT 0,
    deadline           timestamp(3),
    finish_time        timestamp(3),
    remark             varchar(500),
    create_by          bigint,
    create_time        timestamp(3) NOT NULL DEFAULT CURRENT_TIMESTAMP,
    update_by          bigint,
    update_time        timestamp(3),
    version            integer      NOT NULL DEFAULT 0,
    del_flag           smallint     NOT NULL DEFAULT 0,
    CONSTRAINT pk_plt_approval_instance PRIMARY KEY (id)
);

COMMENT ON TABLE plt_approval_instance IS '审批实例：创建时快照节点配置，模板变更不影响在途实例';
COMMENT ON COLUMN plt_approval_instance.id IS '主键，雪花 ID';
COMMENT ON COLUMN plt_approval_instance.module_code IS '所属模块编码，数据按模块隔离';
COMMENT ON COLUMN plt_approval_instance.instance_no IS '审批实例编号，业务唯一';
COMMENT ON COLUMN plt_approval_instance.flow_id IS '审批流模板 ID';
COMMENT ON COLUMN plt_approval_instance.flow_name IS '审批流模板名称快照';
COMMENT ON COLUMN plt_approval_instance.biz_type IS '业务类型';
COMMENT ON COLUMN plt_approval_instance.biz_id IS '业务对象 ID';
COMMENT ON COLUMN plt_approval_instance.biz_no IS '业务对象编号';
COMMENT ON COLUMN plt_approval_instance.title IS '任务标题，按模板前缀加业务标题生成';
COMMENT ON COLUMN plt_approval_instance.urgency IS '紧急程度：NORMAL-普通 / IMPORTANT-重要 / URGENT-紧急';
COMMENT ON COLUMN plt_approval_instance.submit_user_id IS '提交人 userId';
COMMENT ON COLUMN plt_approval_instance.submit_user_name IS '提交人姓名快照';
COMMENT ON COLUMN plt_approval_instance.submit_time IS '提交时间';
COMMENT ON COLUMN plt_approval_instance.current_node_id IS '当前节点 ID';
COMMENT ON COLUMN plt_approval_instance.current_node_name IS '当前节点名称快照';
COMMENT ON COLUMN plt_approval_instance.status IS '实例状态：PENDING_SUBMIT-待提交 / APPROVING-审批中 / APPROVED-通过 / REJECTED-拒绝 / TIMEOUT_RETURNED-超时退回 / TERMINATED-终止';
COMMENT ON COLUMN plt_approval_instance.node_snapshot IS '节点配置快照 JSON，提交时固化';
COMMENT ON COLUMN plt_approval_instance.timeout_count IS '累计超时次数，连续两次超时后重提自动升为紧急';
COMMENT ON COLUMN plt_approval_instance.deadline IS '最晚结束时间，按模块工作日计算';
COMMENT ON COLUMN plt_approval_instance.finish_time IS '实际结束时间';
COMMENT ON COLUMN plt_approval_instance.remark IS '备注';
COMMENT ON COLUMN plt_approval_instance.create_by IS '创建人 userId';
COMMENT ON COLUMN plt_approval_instance.create_time IS '创建时间';
COMMENT ON COLUMN plt_approval_instance.update_by IS '更新人 userId';
COMMENT ON COLUMN plt_approval_instance.update_time IS '更新时间';
COMMENT ON COLUMN plt_approval_instance.version IS '乐观锁版本号';
COMMENT ON COLUMN plt_approval_instance.del_flag IS '逻辑删除标记：0-未删除 / 1-已删除';

CREATE UNIQUE INDEX uk_plt_approval_instance_no ON plt_approval_instance (instance_no) WHERE del_flag = 0;
CREATE INDEX idx_plt_approval_instance_biz ON plt_approval_instance (module_code, biz_type, biz_id);
CREATE INDEX idx_plt_approval_instance_status ON plt_approval_instance (status, submit_time);
CREATE INDEX idx_plt_approval_instance_submitter ON plt_approval_instance (submit_user_id);
CREATE INDEX idx_plt_approval_instance_deadline ON plt_approval_instance (deadline);

-- ---------------------------------------------------------------------
-- 4. 审批任务
-- ---------------------------------------------------------------------
CREATE TABLE plt_approval_task (
    id                bigint       NOT NULL,
    module_code       varchar(32)  NOT NULL,
    instance_id       bigint       NOT NULL,
    node_id           bigint       NOT NULL,
    node_name         varchar(128) NOT NULL,
    node_seq          integer      NOT NULL,
    approver_id       bigint       NOT NULL,
    approver_name     varchar(64),
    urgency           varchar(32)  NOT NULL DEFAULT 'NORMAL',
    status            varchar(32)  NOT NULL DEFAULT 'PENDING',
    start_time        timestamp(3),
    end_time          timestamp(3),
    deadline          timestamp(3),
    stay_minutes      integer,
    opinion           varchar(1000),
    transfer_from_id  bigint,
    transfer_to_id    bigint,
    remark            varchar(500),
    create_by         bigint,
    create_time       timestamp(3) NOT NULL DEFAULT CURRENT_TIMESTAMP,
    update_by         bigint,
    update_time       timestamp(3),
    version           integer      NOT NULL DEFAULT 0,
    del_flag          smallint     NOT NULL DEFAULT 0,
    CONSTRAINT pk_plt_approval_task PRIMARY KEY (id)
);

COMMENT ON TABLE plt_approval_task IS '审批任务：待审批人处理的最小单元，状态流转使用条件更新';
COMMENT ON COLUMN plt_approval_task.id IS '主键，雪花 ID';
COMMENT ON COLUMN plt_approval_task.module_code IS '所属模块编码，数据按模块隔离';
COMMENT ON COLUMN plt_approval_task.instance_id IS '所属审批实例 ID';
COMMENT ON COLUMN plt_approval_task.node_id IS '所属节点 ID';
COMMENT ON COLUMN plt_approval_task.node_name IS '节点名称快照';
COMMENT ON COLUMN plt_approval_task.node_seq IS '节点顺序快照';
COMMENT ON COLUMN plt_approval_task.approver_id IS '审批人 userId';
COMMENT ON COLUMN plt_approval_task.approver_name IS '审批人姓名快照';
COMMENT ON COLUMN plt_approval_task.urgency IS '紧急程度：NORMAL-普通 / IMPORTANT-重要 / URGENT-紧急';
COMMENT ON COLUMN plt_approval_task.status IS '任务状态：PENDING-待审批 / APPROVED-通过 / REJECTED-拒绝 / RETURNED-退回 / TIMEOUT_RETURNED-超时退回 / TRANSFERRED-已转办';
COMMENT ON COLUMN plt_approval_task.start_time IS '任务开始时间';
COMMENT ON COLUMN plt_approval_task.end_time IS '任务实际结束时间';
COMMENT ON COLUMN plt_approval_task.deadline IS '任务最晚结束时间，按模块工作日计算';
COMMENT ON COLUMN plt_approval_task.stay_minutes IS '任务停留时长（分钟），结束时写入';
COMMENT ON COLUMN plt_approval_task.opinion IS '审批意见';
COMMENT ON COLUMN plt_approval_task.transfer_from_id IS '转办来源 userId，转办场景使用';
COMMENT ON COLUMN plt_approval_task.transfer_to_id IS '转办目标 userId，转办场景使用';
COMMENT ON COLUMN plt_approval_task.remark IS '备注';
COMMENT ON COLUMN plt_approval_task.create_by IS '创建人 userId';
COMMENT ON COLUMN plt_approval_task.create_time IS '创建时间';
COMMENT ON COLUMN plt_approval_task.update_by IS '更新人 userId';
COMMENT ON COLUMN plt_approval_task.update_time IS '更新时间';
COMMENT ON COLUMN plt_approval_task.version IS '乐观锁版本号';
COMMENT ON COLUMN plt_approval_task.del_flag IS '逻辑删除标记：0-未删除 / 1-已删除';

CREATE INDEX idx_plt_approval_task_instance ON plt_approval_task (instance_id, node_seq);
CREATE INDEX idx_plt_approval_task_approver ON plt_approval_task (approver_id, status);
CREATE INDEX idx_plt_approval_task_status ON plt_approval_task (module_code, status, deadline);

-- ---------------------------------------------------------------------
-- 5. 审批历史
-- ---------------------------------------------------------------------
CREATE TABLE plt_approval_history (
    id              bigint       NOT NULL,
    module_code     varchar(32)  NOT NULL,
    instance_id     bigint       NOT NULL,
    task_id         bigint,
    node_id         bigint,
    node_name       varchar(128),
    action          varchar(32)  NOT NULL,
    operator_id     bigint,
    operator_name   varchar(64),
    opinion         varchar(1000),
    action_time     timestamp(3) NOT NULL DEFAULT CURRENT_TIMESTAMP,
    stay_minutes    integer,
    create_by       bigint,
    create_time     timestamp(3) NOT NULL DEFAULT CURRENT_TIMESTAMP,
    update_by       bigint,
    update_time     timestamp(3),
    version         integer      NOT NULL DEFAULT 0,
    del_flag        smallint     NOT NULL DEFAULT 0,
    CONSTRAINT pk_plt_approval_history PRIMARY KEY (id)
);

COMMENT ON TABLE plt_approval_history IS '审批历史：只读留痕，超时、退回、终止、转办均须记录';
COMMENT ON COLUMN plt_approval_history.id IS '主键，雪花 ID';
COMMENT ON COLUMN plt_approval_history.module_code IS '所属模块编码，数据按模块隔离';
COMMENT ON COLUMN plt_approval_history.instance_id IS '所属审批实例 ID';
COMMENT ON COLUMN plt_approval_history.task_id IS '关联审批任务 ID';
COMMENT ON COLUMN plt_approval_history.node_id IS '节点 ID';
COMMENT ON COLUMN plt_approval_history.node_name IS '节点名称快照';
COMMENT ON COLUMN plt_approval_history.action IS '动作：SUBMIT-提交 / APPROVE-通过 / REJECT-拒绝 / RETURN-退回 / TIMEOUT_RETURN-超时退回 / TRANSFER-转办 / TERMINATE-终止';
COMMENT ON COLUMN plt_approval_history.operator_id IS '操作人 userId';
COMMENT ON COLUMN plt_approval_history.operator_name IS '操作人姓名快照';
COMMENT ON COLUMN plt_approval_history.opinion IS '审批意见';
COMMENT ON COLUMN plt_approval_history.action_time IS '动作发生时间';
COMMENT ON COLUMN plt_approval_history.stay_minutes IS '该节点停留时长（分钟）';
COMMENT ON COLUMN plt_approval_history.create_by IS '创建人 userId';
COMMENT ON COLUMN plt_approval_history.create_time IS '创建时间';
COMMENT ON COLUMN plt_approval_history.update_by IS '更新人 userId';
COMMENT ON COLUMN plt_approval_history.update_time IS '更新时间';
COMMENT ON COLUMN plt_approval_history.version IS '乐观锁版本号';
COMMENT ON COLUMN plt_approval_history.del_flag IS '逻辑删除标记：0-未删除 / 1-已删除';

CREATE INDEX idx_plt_approval_history_instance ON plt_approval_history (instance_id, action_time);
CREATE INDEX idx_plt_approval_history_operator ON plt_approval_history (operator_id, action_time);

-- ---------------------------------------------------------------------
-- 6. 审批委托
-- ---------------------------------------------------------------------
CREATE TABLE plt_approval_delegate (
    id              bigint       NOT NULL,
    module_code     varchar(32)  NOT NULL,
    delegator_id    bigint       NOT NULL,
    delegatee_id    bigint       NOT NULL,
    biz_type        varchar(64),
    start_date      date         NOT NULL,
    end_date        date         NOT NULL,
    status          varchar(32)  NOT NULL DEFAULT 'ENABLED',
    remark          varchar(500),
    create_by       bigint,
    create_time     timestamp(3) NOT NULL DEFAULT CURRENT_TIMESTAMP,
    update_by       bigint,
    update_time     timestamp(3),
    version         integer      NOT NULL DEFAULT 0,
    del_flag        smallint     NOT NULL DEFAULT 0,
    CONSTRAINT pk_plt_approval_delegate PRIMARY KEY (id)
);

COMMENT ON TABLE plt_approval_delegate IS '审批委托：委托期内任务同时可由被委托人处理，不得形成环';
COMMENT ON COLUMN plt_approval_delegate.id IS '主键，雪花 ID';
COMMENT ON COLUMN plt_approval_delegate.module_code IS '所属模块编码，数据按模块隔离';
COMMENT ON COLUMN plt_approval_delegate.delegator_id IS '委托人 userId';
COMMENT ON COLUMN plt_approval_delegate.delegatee_id IS '被委托人 userId';
COMMENT ON COLUMN plt_approval_delegate.biz_type IS '委托业务类型，为空表示全部业务类型';
COMMENT ON COLUMN plt_approval_delegate.start_date IS '委托生效开始日期';
COMMENT ON COLUMN plt_approval_delegate.end_date IS '委托生效结束日期';
COMMENT ON COLUMN plt_approval_delegate.status IS '状态：ENABLED-生效 / DISABLED-停用 / REVOKED-已撤销';
COMMENT ON COLUMN plt_approval_delegate.remark IS '备注';
COMMENT ON COLUMN plt_approval_delegate.create_by IS '创建人 userId';
COMMENT ON COLUMN plt_approval_delegate.create_time IS '创建时间';
COMMENT ON COLUMN plt_approval_delegate.update_by IS '更新人 userId';
COMMENT ON COLUMN plt_approval_delegate.update_time IS '更新时间';
COMMENT ON COLUMN plt_approval_delegate.version IS '乐观锁版本号';
COMMENT ON COLUMN plt_approval_delegate.del_flag IS '逻辑删除标记：0-未删除 / 1-已删除';

CREATE INDEX idx_plt_approval_delegate_delegator ON plt_approval_delegate (delegator_id, status);
CREATE INDEX idx_plt_approval_delegate_delegatee ON plt_approval_delegate (delegatee_id, status);
CREATE INDEX idx_plt_approval_delegate_period ON plt_approval_delegate (module_code, start_date, end_date);

-- ---------------------------------------------------------------------
-- 7. 文件
-- ---------------------------------------------------------------------
CREATE TABLE plt_file (
    id              bigint       NOT NULL,
    module_code     varchar(32)  NOT NULL,
    file_code       varchar(64)  NOT NULL,
    file_name       varchar(256) NOT NULL,
    file_type       varchar(32)  NOT NULL DEFAULT 'UPLOADED',
    file_suffix     varchar(32),
    mime_type       varchar(128),
    size_bytes      bigint       NOT NULL DEFAULT 0,
    storage_bucket  varchar(128),
    storage_path    varchar(512),
    category        varchar(64),
    current_version integer      NOT NULL DEFAULT 1,
    status          varchar(32)  NOT NULL DEFAULT 'ENABLED',
    remark          varchar(500),
    create_by       bigint,
    create_time     timestamp(3) NOT NULL DEFAULT CURRENT_TIMESTAMP,
    update_by       bigint,
    update_time     timestamp(3),
    version         integer      NOT NULL DEFAULT 0,
    del_flag        smallint     NOT NULL DEFAULT 0,
    CONSTRAINT pk_plt_file PRIMARY KEY (id)
);

COMMENT ON TABLE plt_file IS '文件：统一存储于对象存储，按模块、业务类型、业务 ID 归属';
COMMENT ON COLUMN plt_file.id IS '主键，雪花 ID';
COMMENT ON COLUMN plt_file.module_code IS '所属模块编码，数据按模块隔离';
COMMENT ON COLUMN plt_file.file_code IS '文件编号，业务唯一';
COMMENT ON COLUMN plt_file.file_name IS '文件名称';
COMMENT ON COLUMN plt_file.file_type IS '文件类型：GENERATED-生成文件 / UPLOADED-上传文件 / TEMPLATE-模板文件';
COMMENT ON COLUMN plt_file.file_suffix IS '文件扩展名';
COMMENT ON COLUMN plt_file.mime_type IS 'MIME 类型';
COMMENT ON COLUMN plt_file.size_bytes IS '文件大小（字节）';
COMMENT ON COLUMN plt_file.storage_bucket IS '对象存储桶，由模块参数配置';
COMMENT ON COLUMN plt_file.storage_path IS '对象存储路径，禁止使用服务本地磁盘';
COMMENT ON COLUMN plt_file.category IS '归类分档编码';
COMMENT ON COLUMN plt_file.current_version IS '当前版本号，同名文件生成新版本而不覆盖历史';
COMMENT ON COLUMN plt_file.status IS '状态：ENABLED-有效 / DISABLED-停用';
COMMENT ON COLUMN plt_file.remark IS '备注';
COMMENT ON COLUMN plt_file.create_by IS '创建人 userId';
COMMENT ON COLUMN plt_file.create_time IS '创建时间';
COMMENT ON COLUMN plt_file.update_by IS '更新人 userId';
COMMENT ON COLUMN plt_file.update_time IS '更新时间';
COMMENT ON COLUMN plt_file.version IS '乐观锁版本号';
COMMENT ON COLUMN plt_file.del_flag IS '逻辑删除标记：0-未删除 / 1-已删除';

CREATE UNIQUE INDEX uk_plt_file_code ON plt_file (file_code) WHERE del_flag = 0;
CREATE INDEX idx_plt_file_module_type ON plt_file (module_code, file_type);
CREATE INDEX idx_plt_file_module_category ON plt_file (module_code, category);

-- ---------------------------------------------------------------------
-- 8. 文件版本
-- ---------------------------------------------------------------------
CREATE TABLE plt_file_version (
    id              bigint       NOT NULL,
    module_code     varchar(32)  NOT NULL,
    file_id         bigint       NOT NULL,
    version_no      integer      NOT NULL,
    file_name       varchar(256) NOT NULL,
    storage_bucket  varchar(128),
    storage_path    varchar(512),
    size_bytes      bigint       NOT NULL DEFAULT 0,
    file_hash       varchar(128),
    remark          varchar(500),
    create_by       bigint,
    create_time     timestamp(3) NOT NULL DEFAULT CURRENT_TIMESTAMP,
    update_by       bigint,
    update_time     timestamp(3),
    version         integer      NOT NULL DEFAULT 0,
    del_flag        smallint     NOT NULL DEFAULT 0,
    CONSTRAINT pk_plt_file_version PRIMARY KEY (id)
);

COMMENT ON TABLE plt_file_version IS '文件版本：同名文件生成新版本，不覆盖历史版本';
COMMENT ON COLUMN plt_file_version.id IS '主键，雪花 ID';
COMMENT ON COLUMN plt_file_version.module_code IS '所属模块编码，数据按模块隔离';
COMMENT ON COLUMN plt_file_version.file_id IS '所属文件 ID';
COMMENT ON COLUMN plt_file_version.version_no IS '版本号，从 1 递增';
COMMENT ON COLUMN plt_file_version.file_name IS '该版本文件名称';
COMMENT ON COLUMN plt_file_version.storage_bucket IS '对象存储桶';
COMMENT ON COLUMN plt_file_version.storage_path IS '对象存储路径';
COMMENT ON COLUMN plt_file_version.size_bytes IS '文件大小（字节）';
COMMENT ON COLUMN plt_file_version.file_hash IS '文件摘要，用于去重与完整性校验';
COMMENT ON COLUMN plt_file_version.remark IS '版本说明';
COMMENT ON COLUMN plt_file_version.create_by IS '创建人 userId';
COMMENT ON COLUMN plt_file_version.create_time IS '创建时间';
COMMENT ON COLUMN plt_file_version.update_by IS '更新人 userId';
COMMENT ON COLUMN plt_file_version.update_time IS '更新时间';
COMMENT ON COLUMN plt_file_version.version IS '乐观锁版本号';
COMMENT ON COLUMN plt_file_version.del_flag IS '逻辑删除标记：0-未删除 / 1-已删除';

CREATE UNIQUE INDEX uk_plt_file_version_no ON plt_file_version (file_id, version_no) WHERE del_flag = 0;
CREATE INDEX idx_plt_file_version_file ON plt_file_version (file_id);

-- ---------------------------------------------------------------------
-- 9. 文件业务关联
-- ---------------------------------------------------------------------
CREATE TABLE plt_file_biz (
    id           bigint       NOT NULL,
    module_code  varchar(32)  NOT NULL,
    file_id      bigint       NOT NULL,
    biz_type     varchar(64)  NOT NULL,
    biz_id       varchar(64)  NOT NULL,
    biz_no       varchar(128),
    ref_flag     smallint     NOT NULL DEFAULT 0,
    remark       varchar(500),
    create_by    bigint,
    create_time  timestamp(3) NOT NULL DEFAULT CURRENT_TIMESTAMP,
    update_by    bigint,
    update_time  timestamp(3),
    version      integer      NOT NULL DEFAULT 0,
    del_flag     smallint     NOT NULL DEFAULT 0,
    CONSTRAINT pk_plt_file_biz PRIMARY KEY (id)
);

COMMENT ON TABLE plt_file_biz IS '文件业务关联：按 biz_type + biz_id 归属，被引用文件不可删除';
COMMENT ON COLUMN plt_file_biz.id IS '主键，雪花 ID';
COMMENT ON COLUMN plt_file_biz.module_code IS '所属模块编码，数据按模块隔离';
COMMENT ON COLUMN plt_file_biz.file_id IS '文件 ID';
COMMENT ON COLUMN plt_file_biz.biz_type IS '业务类型，如 APPROVAL / PRODUCT_ATTACHMENT';
COMMENT ON COLUMN plt_file_biz.biz_id IS '业务对象 ID';
COMMENT ON COLUMN plt_file_biz.biz_no IS '业务对象编号';
COMMENT ON COLUMN plt_file_biz.ref_flag IS '是否被审批等业务引用：1-引用中（不可删除）/ 0-未引用';
COMMENT ON COLUMN plt_file_biz.remark IS '备注';
COMMENT ON COLUMN plt_file_biz.create_by IS '创建人 userId';
COMMENT ON COLUMN plt_file_biz.create_time IS '创建时间';
COMMENT ON COLUMN plt_file_biz.update_by IS '更新人 userId';
COMMENT ON COLUMN plt_file_biz.update_time IS '更新时间';
COMMENT ON COLUMN plt_file_biz.version IS '乐观锁版本号';
COMMENT ON COLUMN plt_file_biz.del_flag IS '逻辑删除标记：0-未删除 / 1-已删除';

CREATE UNIQUE INDEX uk_plt_file_biz ON plt_file_biz (module_code, file_id, biz_type, biz_id) WHERE del_flag = 0;
CREATE INDEX idx_plt_file_biz_target ON plt_file_biz (module_code, biz_type, biz_id);

-- ---------------------------------------------------------------------
-- 10. 字典类型
-- ---------------------------------------------------------------------
CREATE TABLE plt_dict_type (
    id              bigint       NOT NULL,
    module_code     varchar(32)  NOT NULL,
    dict_type_code  varchar(64)  NOT NULL,
    dict_type_name  varchar(128) NOT NULL,
    global_flag     smallint     NOT NULL DEFAULT 0,
    status          varchar(32)  NOT NULL DEFAULT 'ENABLED',
    remark          varchar(500),
    create_by       bigint,
    create_time     timestamp(3) NOT NULL DEFAULT CURRENT_TIMESTAMP,
    update_by       bigint,
    update_time     timestamp(3),
    version         integer      NOT NULL DEFAULT 0,
    del_flag        smallint     NOT NULL DEFAULT 0,
    CONSTRAINT pk_plt_dict_type PRIMARY KEY (id)
);

COMMENT ON TABLE plt_dict_type IS '字典类型：全局字典由平台维护，模块字典仅本模块可见可改';
COMMENT ON COLUMN plt_dict_type.id IS '主键，雪花 ID';
COMMENT ON COLUMN plt_dict_type.module_code IS '所属模块编码，数据按模块隔离';
COMMENT ON COLUMN plt_dict_type.dict_type_code IS '字典类型编码，模块内唯一';
COMMENT ON COLUMN plt_dict_type.dict_type_name IS '字典类型名称';
COMMENT ON COLUMN plt_dict_type.global_flag IS '是否全局字典：1-是（业务模块只读）/ 0-否';
COMMENT ON COLUMN plt_dict_type.status IS '状态：ENABLED-启用 / DISABLED-停用';
COMMENT ON COLUMN plt_dict_type.remark IS '备注';
COMMENT ON COLUMN plt_dict_type.create_by IS '创建人 userId';
COMMENT ON COLUMN plt_dict_type.create_time IS '创建时间';
COMMENT ON COLUMN plt_dict_type.update_by IS '更新人 userId';
COMMENT ON COLUMN plt_dict_type.update_time IS '更新时间';
COMMENT ON COLUMN plt_dict_type.version IS '乐观锁版本号';
COMMENT ON COLUMN plt_dict_type.del_flag IS '逻辑删除标记：0-未删除 / 1-已删除';

CREATE UNIQUE INDEX uk_plt_dict_type_code ON plt_dict_type (module_code, dict_type_code) WHERE del_flag = 0;
CREATE INDEX idx_plt_dict_type_global ON plt_dict_type (global_flag, status);

-- ---------------------------------------------------------------------
-- 11. 字典项
-- ---------------------------------------------------------------------
CREATE TABLE plt_dict_item (
    id              bigint       NOT NULL,
    module_code     varchar(32)  NOT NULL,
    dict_type_id    bigint       NOT NULL,
    item_code       varchar(64)  NOT NULL,
    item_value      varchar(128) NOT NULL,
    item_label      varchar(128) NOT NULL,
    sort_no         integer      NOT NULL DEFAULT 0,
    enabled_flag    smallint     NOT NULL DEFAULT 1,
    remark          varchar(500),
    create_by       bigint,
    create_time     timestamp(3) NOT NULL DEFAULT CURRENT_TIMESTAMP,
    update_by       bigint,
    update_time     timestamp(3),
    version         integer      NOT NULL DEFAULT 0,
    del_flag        smallint     NOT NULL DEFAULT 0,
    CONSTRAINT pk_plt_dict_item PRIMARY KEY (id)
);

COMMENT ON TABLE plt_dict_item IS '字典项：value 创建后不可修改，字典项不可删除仅可停用';
COMMENT ON COLUMN plt_dict_item.id IS '主键，雪花 ID';
COMMENT ON COLUMN plt_dict_item.module_code IS '所属模块编码，数据按模块隔离';
COMMENT ON COLUMN plt_dict_item.dict_type_id IS '所属字典类型 ID';
COMMENT ON COLUMN plt_dict_item.item_code IS '字典项编码，类型内唯一';
COMMENT ON COLUMN plt_dict_item.item_value IS '字典项值，创建后不可修改，类型内唯一';
COMMENT ON COLUMN plt_dict_item.item_label IS '字典项显示名称';
COMMENT ON COLUMN plt_dict_item.sort_no IS '排序号，升序排列';
COMMENT ON COLUMN plt_dict_item.enabled_flag IS '是否启用：1-启用 / 0-停用';
COMMENT ON COLUMN plt_dict_item.remark IS '备注';
COMMENT ON COLUMN plt_dict_item.create_by IS '创建人 userId';
COMMENT ON COLUMN plt_dict_item.create_time IS '创建时间';
COMMENT ON COLUMN plt_dict_item.update_by IS '更新人 userId';
COMMENT ON COLUMN plt_dict_item.update_time IS '更新时间';
COMMENT ON COLUMN plt_dict_item.version IS '乐观锁版本号';
COMMENT ON COLUMN plt_dict_item.del_flag IS '逻辑删除标记：0-未删除 / 1-已删除';

CREATE UNIQUE INDEX uk_plt_dict_item_value ON plt_dict_item (dict_type_id, item_value) WHERE del_flag = 0;
CREATE INDEX idx_plt_dict_item_type ON plt_dict_item (module_code, dict_type_id, enabled_flag);

-- ---------------------------------------------------------------------
-- 12. 参数
-- ---------------------------------------------------------------------
CREATE TABLE plt_param (
    id              bigint       NOT NULL,
    module_code     varchar(32)  NOT NULL,
    param_key       varchar(128) NOT NULL,
    param_name      varchar(128) NOT NULL,
    param_value     varchar(2000),
    default_value   varchar(2000),
    param_type      varchar(32)  NOT NULL DEFAULT 'TEXT',
    value_options   varchar(1000),
    editable_flag   smallint     NOT NULL DEFAULT 1,
    sort_no         integer      NOT NULL DEFAULT 0,
    status          varchar(32)  NOT NULL DEFAULT 'ENABLED',
    remark          varchar(500),
    create_by       bigint,
    create_time     timestamp(3) NOT NULL DEFAULT CURRENT_TIMESTAMP,
    update_by       bigint,
    update_time     timestamp(3),
    version         integer      NOT NULL DEFAULT 0,
    del_flag        smallint     NOT NULL DEFAULT 0,
    CONSTRAINT pk_plt_param PRIMARY KEY (id)
);

COMMENT ON TABLE plt_param IS '参数：按 module_code + param_key 唯一，参数键不可修改，变更留审计';
COMMENT ON COLUMN plt_param.id IS '主键，雪花 ID';
COMMENT ON COLUMN plt_param.module_code IS '所属模块编码，数据按模块隔离';
COMMENT ON COLUMN plt_param.param_key IS '参数键，模块内唯一，不可修改';
COMMENT ON COLUMN plt_param.param_name IS '参数名称';
COMMENT ON COLUMN plt_param.param_value IS '参数当前值';
COMMENT ON COLUMN plt_param.default_value IS '参数默认值';
COMMENT ON COLUMN plt_param.param_type IS '参数类型：TEXT/NUMBER/BOOLEAN/SELECT/PATH';
COMMENT ON COLUMN plt_param.value_options IS 'SELECT 类型可选值，英文逗号分隔';
COMMENT ON COLUMN plt_param.editable_flag IS '是否可编辑：1-可编辑 / 0-只读';
COMMENT ON COLUMN plt_param.sort_no IS '排序号，升序排列';
COMMENT ON COLUMN plt_param.status IS '状态：ENABLED-启用 / DISABLED-停用';
COMMENT ON COLUMN plt_param.remark IS '备注';
COMMENT ON COLUMN plt_param.create_by IS '创建人 userId';
COMMENT ON COLUMN plt_param.create_time IS '创建时间';
COMMENT ON COLUMN plt_param.update_by IS '更新人 userId';
COMMENT ON COLUMN plt_param.update_time IS '更新时间';
COMMENT ON COLUMN plt_param.version IS '乐观锁版本号';
COMMENT ON COLUMN plt_param.del_flag IS '逻辑删除标记：0-未删除 / 1-已删除';

CREATE UNIQUE INDEX uk_plt_param_key ON plt_param (module_code, param_key) WHERE del_flag = 0;

-- ---------------------------------------------------------------------
-- 13. 工作日历
-- ---------------------------------------------------------------------
CREATE TABLE plt_calendar (
    id              bigint       NOT NULL,
    module_code     varchar(32)  NOT NULL,
    cal_date        date         NOT NULL,
    work_flag       smallint     NOT NULL DEFAULT 1,
    holiday_name    varchar(64),
    remark          varchar(500),
    create_by       bigint,
    create_time     timestamp(3) NOT NULL DEFAULT CURRENT_TIMESTAMP,
    update_by       bigint,
    update_time     timestamp(3),
    version         integer      NOT NULL DEFAULT 0,
    del_flag        smallint     NOT NULL DEFAULT 0,
    CONSTRAINT pk_plt_calendar PRIMARY KEY (id)
);

COMMENT ON TABLE plt_calendar IS '工作日历：各模块独立维护，module_code + 日期唯一，是工作日唯一判定依据';
COMMENT ON COLUMN plt_calendar.id IS '主键，雪花 ID';
COMMENT ON COLUMN plt_calendar.module_code IS '所属模块编码，数据按模块隔离';
COMMENT ON COLUMN plt_calendar.cal_date IS '日历日期';
COMMENT ON COLUMN plt_calendar.work_flag IS '是否工作日：1-工作日 / 0-非工作日';
COMMENT ON COLUMN plt_calendar.holiday_name IS '节假日或调休名称';
COMMENT ON COLUMN plt_calendar.remark IS '备注';
COMMENT ON COLUMN plt_calendar.create_by IS '创建人 userId';
COMMENT ON COLUMN plt_calendar.create_time IS '创建时间';
COMMENT ON COLUMN plt_calendar.update_by IS '更新人 userId';
COMMENT ON COLUMN plt_calendar.update_time IS '更新时间';
COMMENT ON COLUMN plt_calendar.version IS '乐观锁版本号';
COMMENT ON COLUMN plt_calendar.del_flag IS '逻辑删除标记：0-未删除 / 1-已删除';

CREATE UNIQUE INDEX uk_plt_calendar_date ON plt_calendar (module_code, cal_date) WHERE del_flag = 0;
CREATE INDEX idx_plt_calendar_work ON plt_calendar (module_code, work_flag, cal_date);

-- ---------------------------------------------------------------------
-- 14. 生成批次
-- ---------------------------------------------------------------------
CREATE TABLE plt_gen_batch (
    id              bigint       NOT NULL,
    module_code     varchar(32)  NOT NULL,
    batch_no        varchar(64)  NOT NULL,
    biz_type        varchar(64)  NOT NULL,
    biz_id          varchar(64),
    biz_no          varchar(128),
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
    CONSTRAINT pk_plt_gen_batch PRIMARY KEY (id)
);

COMMENT ON TABLE plt_gen_batch IS '生成批次：异步批量生成文件，支持失败重试与部分成功续生成';
COMMENT ON COLUMN plt_gen_batch.id IS '主键，雪花 ID';
COMMENT ON COLUMN plt_gen_batch.module_code IS '所属模块编码，数据按模块隔离';
COMMENT ON COLUMN plt_gen_batch.batch_no IS '批次号，业务唯一，接口返回供页面轮询进度';
COMMENT ON COLUMN plt_gen_batch.biz_type IS '生成业务类型，如 PRODUCT_ATTACHMENT / PRODUCT_DOC';
COMMENT ON COLUMN plt_gen_batch.biz_id IS '业务对象 ID';
COMMENT ON COLUMN plt_gen_batch.biz_no IS '业务对象编号';
COMMENT ON COLUMN plt_gen_batch.gen_type IS '生成类型：ATTACHMENT-附件 / DOC-文档';
COMMENT ON COLUMN plt_gen_batch.total_count IS '应生成总数';
COMMENT ON COLUMN plt_gen_batch.success_count IS '成功数';
COMMENT ON COLUMN plt_gen_batch.fail_count IS '失败数';
COMMENT ON COLUMN plt_gen_batch.status IS '批次状态：PENDING-待执行 / RUNNING-执行中 / SUCCESS-全部成功 / PARTIAL-部分成功 / FAILED-全部失败';
COMMENT ON COLUMN plt_gen_batch.start_time IS '批次开始时间';
COMMENT ON COLUMN plt_gen_batch.end_time IS '批次结束时间';
COMMENT ON COLUMN plt_gen_batch.remark IS '备注';
COMMENT ON COLUMN plt_gen_batch.create_by IS '创建人 userId';
COMMENT ON COLUMN plt_gen_batch.create_time IS '创建时间';
COMMENT ON COLUMN plt_gen_batch.update_by IS '更新人 userId';
COMMENT ON COLUMN plt_gen_batch.update_time IS '更新时间';
COMMENT ON COLUMN plt_gen_batch.version IS '乐观锁版本号';
COMMENT ON COLUMN plt_gen_batch.del_flag IS '逻辑删除标记：0-未删除 / 1-已删除';

CREATE UNIQUE INDEX uk_plt_gen_batch_no ON plt_gen_batch (batch_no) WHERE del_flag = 0;
CREATE INDEX idx_plt_gen_batch_biz ON plt_gen_batch (module_code, biz_type, biz_id);
CREATE INDEX idx_plt_gen_batch_status ON plt_gen_batch (status);

-- ---------------------------------------------------------------------
-- 15. 生成明细
-- ---------------------------------------------------------------------
CREATE TABLE plt_gen_detail (
    id            bigint       NOT NULL,
    module_code   varchar(32)  NOT NULL,
    batch_id      bigint       NOT NULL,
    biz_type      varchar(64),
    target_type   varchar(64),
    target_id     varchar(64),
    file_id       bigint,
    status        varchar(32)  NOT NULL DEFAULT 'PENDING',
    fail_reason   varchar(500),
    retry_count   integer      NOT NULL DEFAULT 0,
    start_time    timestamp(3),
    end_time      timestamp(3),
    remark        varchar(500),
    create_by     bigint,
    create_time   timestamp(3) NOT NULL DEFAULT CURRENT_TIMESTAMP,
    update_by     bigint,
    update_time   timestamp(3),
    version       integer      NOT NULL DEFAULT 0,
    del_flag      smallint     NOT NULL DEFAULT 0,
    CONSTRAINT pk_plt_gen_detail PRIMARY KEY (id)
);

COMMENT ON TABLE plt_gen_detail IS '生成明细：记录批次内每个文件的生成状态，支持失败重试';
COMMENT ON COLUMN plt_gen_detail.id IS '主键，雪花 ID';
COMMENT ON COLUMN plt_gen_detail.module_code IS '所属模块编码，数据按模块隔离';
COMMENT ON COLUMN plt_gen_detail.batch_id IS '所属生成批次 ID';
COMMENT ON COLUMN plt_gen_detail.biz_type IS '生成业务类型';
COMMENT ON COLUMN plt_gen_detail.target_type IS '生成目标类型，如附件类型编码 / 文档模板编码';
COMMENT ON COLUMN plt_gen_detail.target_id IS '生成目标 ID';
COMMENT ON COLUMN plt_gen_detail.file_id IS '生成成功后的文件 ID';
COMMENT ON COLUMN plt_gen_detail.status IS '生成状态：PENDING-待执行 / RUNNING-执行中 / SUCCESS-成功 / FAILED-失败 / SKIPPED-跳过';
COMMENT ON COLUMN plt_gen_detail.fail_reason IS '失败原因';
COMMENT ON COLUMN plt_gen_detail.retry_count IS '重试次数';
COMMENT ON COLUMN plt_gen_detail.start_time IS '开始时间';
COMMENT ON COLUMN plt_gen_detail.end_time IS '结束时间';
COMMENT ON COLUMN plt_gen_detail.remark IS '备注';
COMMENT ON COLUMN plt_gen_detail.create_by IS '创建人 userId';
COMMENT ON COLUMN plt_gen_detail.create_time IS '创建时间';
COMMENT ON COLUMN plt_gen_detail.update_by IS '更新人 userId';
COMMENT ON COLUMN plt_gen_detail.update_time IS '更新时间';
COMMENT ON COLUMN plt_gen_detail.version IS '乐观锁版本号';
COMMENT ON COLUMN plt_gen_detail.del_flag IS '逻辑删除标记：0-未删除 / 1-已删除';

CREATE INDEX idx_plt_gen_detail_batch ON plt_gen_detail (batch_id, status);
CREATE INDEX idx_plt_gen_detail_module ON plt_gen_detail (module_code);
