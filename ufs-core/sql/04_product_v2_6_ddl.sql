-- =====================================================================
-- 产品中心 · 产品字段 v2.6 DDL（在 pdc 库执行）
-- 依据：产品字段.md（仅新建产品页 + 产品信息补充页）
-- 说明：
--   1. 新建产品页新增/调整字段 → ALTER aurum_product
--   2. 产品信息补充页 M1~M7 → 新建 aurum_product_info（product_id 唯一）
--   3. 不含审计、状态流转、生命周期类附加字段
--   4. 脚本幂等，可重复执行
-- =====================================================================

-- ---------------------------------------------------------------------
-- 一、新建产品页字段（Step1 ~ Step5，含类型专属）
-- ---------------------------------------------------------------------
ALTER TABLE aurum_product
    ADD COLUMN IF NOT EXISTS product_sub_type             varchar(32),
    ADD COLUMN IF NOT EXISTS sales_channels               varchar(200),
    ADD COLUMN IF NOT EXISTS for_individual               varchar(8)   DEFAULT 'TRUE',
    ADD COLUMN IF NOT EXISTS for_institution              varchar(8)   DEFAULT 'FALSE',
    ADD COLUMN IF NOT EXISTS raise_start_date             varchar(10),
    ADD COLUMN IF NOT EXISTS raise_end_date               varchar(10),
    ADD COLUMN IF NOT EXISTS is_open_ended                varchar(8),
    ADD COLUMN IF NOT EXISTS open_frequency               varchar(32),
    ADD COLUMN IF NOT EXISTS individual_single_limit      numeric(18,2),
    ADD COLUMN IF NOT EXISTS institution_single_limit     numeric(18,2),
    ADD COLUMN IF NOT EXISTS daily_limit                  numeric(18,2),
    ADD COLUMN IF NOT EXISTS single_customer_limit        numeric(18,2),
    ADD COLUMN IF NOT EXISTS rate_type                    varchar(32),
    ADD COLUMN IF NOT EXISTS annual_rate                  numeric(8,4),
    ADD COLUMN IF NOT EXISTS benchmark_rate               numeric(8,4),
    ADD COLUMN IF NOT EXISTS float_method                 varchar(32),
    ADD COLUMN IF NOT EXISTS float_value                  integer,
    ADD COLUMN IF NOT EXISTS interest_method              varchar(32),
    ADD COLUMN IF NOT EXISTS payment_method               varchar(32),
    ADD COLUMN IF NOT EXISTS day_count_basis              varchar(32),
    ADD COLUMN IF NOT EXISTS early_withdraw               varchar(8),
    ADD COLUMN IF NOT EXISTS early_withdraw_interest_method varchar(32),
    ADD COLUMN IF NOT EXISTS agreed_early_rate            numeric(8,4),
    ADD COLUMN IF NOT EXISTS can_pledge                   varchar(8),
    ADD COLUMN IF NOT EXISTS can_transfer                 varchar(8),
    ADD COLUMN IF NOT EXISTS auto_renew                   varchar(8),
    ADD COLUMN IF NOT EXISTS auto_renew_times             integer,
    ADD COLUMN IF NOT EXISTS issue_target                 varchar(200),
    ADD COLUMN IF NOT EXISTS certificate_form             varchar(32),
    ADD COLUMN IF NOT EXISTS individual_start_amount      numeric(18,2),
    ADD COLUMN IF NOT EXISTS institution_start_amount     numeric(18,2),
    ADD COLUMN IF NOT EXISTS transfer_platform            varchar(32),
    ADD COLUMN IF NOT EXISTS linked_target_type           varchar(32),
    ADD COLUMN IF NOT EXISTS target_detail                varchar(100),
    ADD COLUMN IF NOT EXISTS return_type                  varchar(32),
    ADD COLUMN IF NOT EXISTS min_expected_rate            numeric(8,4),
    ADD COLUMN IF NOT EXISTS max_expected_rate            numeric(8,4),
    ADD COLUMN IF NOT EXISTS has_knock_out                varchar(8),
    ADD COLUMN IF NOT EXISTS knock_out_price              integer,
    ADD COLUMN IF NOT EXISTS rate_float_ratio             numeric(8,4),
    ADD COLUMN IF NOT EXISTS tiered_interest              varchar(8),
    ADD COLUMN IF NOT EXISTS interest_cycle               varchar(32),
    ADD COLUMN IF NOT EXISTS account_type                 varchar(32),
    ADD COLUMN IF NOT EXISTS allow_overdraft              varchar(8),
    ADD COLUMN IF NOT EXISTS overdraft_limit              numeric(18,2),
    ADD COLUMN IF NOT EXISTS min_retain_amount            numeric(18,2),
    ADD COLUMN IF NOT EXISTS notice_period                varchar(32),
    ADD COLUMN IF NOT EXISTS min_withdraw_amount          numeric(18,2),
    ADD COLUMN IF NOT EXISTS notice_channels              varchar(200),
    ADD COLUMN IF NOT EXISTS auto_transfer_notice         varchar(8),
    ADD COLUMN IF NOT EXISTS agreement_no                 varchar(30),
    ADD COLUMN IF NOT EXISTS agreement_type               varchar(32),
    ADD COLUMN IF NOT EXISTS agreement_sign_date          varchar(10),
    ADD COLUMN IF NOT EXISTS counterparty_name            varchar(100),
    ADD COLUMN IF NOT EXISTS settlement_method            varchar(32),
    ADD COLUMN IF NOT EXISTS early_withdraw_clause        varchar(500);

COMMENT ON COLUMN aurum_product.product_sub_type IS '产品子类型（PRODUCT_SUB_TYPE）';
COMMENT ON COLUMN aurum_product.sales_channels IS '销售渠道（多选，逗号分隔）';
COMMENT ON COLUMN aurum_product.for_individual IS '是否面向个人客户';
COMMENT ON COLUMN aurum_product.for_institution IS '是否面向机构客户';
COMMENT ON COLUMN aurum_product.raise_start_date IS '募集起始日';
COMMENT ON COLUMN aurum_product.raise_end_date IS '募集结束日';
COMMENT ON COLUMN aurum_product.is_open_ended IS '是否开放式产品';
COMMENT ON COLUMN aurum_product.open_frequency IS '开放频率';
COMMENT ON COLUMN aurum_product.individual_single_limit IS '个人客户单笔上限';
COMMENT ON COLUMN aurum_product.institution_single_limit IS '机构客户单笔上限';
COMMENT ON COLUMN aurum_product.daily_limit IS '单日累计限额';
COMMENT ON COLUMN aurum_product.single_customer_limit IS '单客户累计上限';
COMMENT ON COLUMN aurum_product.rate_type IS '利率类型（RATE_TYPE）';
COMMENT ON COLUMN aurum_product.annual_rate IS '年化利率（%）';
COMMENT ON COLUMN aurum_product.benchmark_rate IS '基准利率（%）';
COMMENT ON COLUMN aurum_product.float_method IS '浮动方式（FLOAT_METHOD）';
COMMENT ON COLUMN aurum_product.float_value IS '浮动值（BP/倍数）';
COMMENT ON COLUMN aurum_product.interest_method IS '计息方式';
COMMENT ON COLUMN aurum_product.payment_method IS '付息方式';
COMMENT ON COLUMN aurum_product.day_count_basis IS '计息基准';
COMMENT ON COLUMN aurum_product.early_withdraw IS '是否可提前支取';
COMMENT ON COLUMN aurum_product.early_withdraw_interest_method IS '提前支取计息方式';
COMMENT ON COLUMN aurum_product.agreed_early_rate IS '约定提前支取利率（%）';
COMMENT ON COLUMN aurum_product.can_pledge IS '是否可质押';
COMMENT ON COLUMN aurum_product.can_transfer IS '是否可转让';
COMMENT ON COLUMN aurum_product.auto_renew IS '是否自动续存';
COMMENT ON COLUMN aurum_product.auto_renew_times IS '自动续存次数';
COMMENT ON COLUMN aurum_product.issue_target IS '发行对象（多选）';
COMMENT ON COLUMN aurum_product.certificate_form IS '存单凭证形式';
COMMENT ON COLUMN aurum_product.individual_start_amount IS '个人认购起点金额';
COMMENT ON COLUMN aurum_product.institution_start_amount IS '机构认购起点金额';
COMMENT ON COLUMN aurum_product.transfer_platform IS '转让平台';
COMMENT ON COLUMN aurum_product.linked_target_type IS '挂钩标的类型';
COMMENT ON COLUMN aurum_product.target_detail IS '标的明细';
COMMENT ON COLUMN aurum_product.return_type IS '收益类型';
COMMENT ON COLUMN aurum_product.min_expected_rate IS '预期最低年化收益率（%）';
COMMENT ON COLUMN aurum_product.max_expected_rate IS '预期最高年化收益率（%）';
COMMENT ON COLUMN aurum_product.has_knock_out IS '是否设置敲出条件';
COMMENT ON COLUMN aurum_product.knock_out_price IS '敲出价格/阈值';
COMMENT ON COLUMN aurum_product.rate_float_ratio IS '利率上浮比例（%）';
COMMENT ON COLUMN aurum_product.tiered_interest IS '是否靠档计息';
COMMENT ON COLUMN aurum_product.interest_cycle IS '结息周期';
COMMENT ON COLUMN aurum_product.account_type IS '账户类型';
COMMENT ON COLUMN aurum_product.allow_overdraft IS '是否允许透支';
COMMENT ON COLUMN aurum_product.overdraft_limit IS '透支额度';
COMMENT ON COLUMN aurum_product.min_retain_amount IS '最低留存金额';
COMMENT ON COLUMN aurum_product.notice_period IS '通知期限';
COMMENT ON COLUMN aurum_product.min_withdraw_amount IS '最低支取金额';
COMMENT ON COLUMN aurum_product.notice_channels IS '通知渠道（多选）';
COMMENT ON COLUMN aurum_product.auto_transfer_notice IS '是否自动转存通知存款';
COMMENT ON COLUMN aurum_product.agreement_no IS '协议编号';
COMMENT ON COLUMN aurum_product.agreement_type IS '协议类型';
COMMENT ON COLUMN aurum_product.agreement_sign_date IS '协议签订日期';
COMMENT ON COLUMN aurum_product.counterparty_name IS '协议对手方名称';
COMMENT ON COLUMN aurum_product.settlement_method IS '结息方式';
COMMENT ON COLUMN aurum_product.early_withdraw_clause IS '提前支取条款';

-- ---------------------------------------------------------------------
-- 二、产品信息补充页（M1 ~ M7）
-- ---------------------------------------------------------------------
CREATE TABLE IF NOT EXISTS aurum_product_info (
    id                          bigserial PRIMARY KEY,
    product_id                  bigint NOT NULL,
    CONSTRAINT uk_aurum_product_info_product UNIQUE (product_id),

    -- M1 发行与募集（20）
    issue_mode                  varchar(32),
    issue_scale_limit           numeric(18,2),
    single_cust_purchase_limit  numeric(18,2),
    cancel_deadline             varchar(8),
    subscribe_confirm_date      varchar(10),
    subscribe_confirm_ttl       integer,
    fund_arrival_ttl            integer,
    allow_reserve               varchar(8),
    reserve_start_date          varchar(10),
    reserve_end_date            varchar(10),
    holiday_postpone            varchar(8),
    holiday_handle              varchar(32),
    min_establish_amount        numeric(18,2),
    establish_condition         varchar(500),
    terminate_condition         varchar(500),
    issue_cycle_type            varchar(32),
    cycle_period                integer,
    allow_over_raise            varchar(8),
    raise_account               varchar(50),
    quota_control_mode          varchar(32),

    -- M2 利率、计息与支取（17）
    rate_adjust_mode            varchar(32),
    repricing_cycle             varchar(32),
    rate_effective_date         varchar(10),
    overdue_rate                numeric(8,4),
    interest_formula            varchar(200),
    min_interest_unit           numeric(18,2),
    interest_tax                varchar(32),
    rate_public_channels        varchar(200),
    float_floor                 numeric(8,4),
    float_ceil                  numeric(8,4),
    partial_withdraw            varchar(8),
    partial_min_amount          numeric(18,2),
    partial_max_times           integer,
    withdraw_channels           varchar(200),
    settle_day                  varchar(32),
    compound_rule               varchar(32),
    value_rule                  varchar(32),

    -- M3 费用与客户适当性（19）
    mgmt_fee                    varchar(8),
    mgmt_fee_rate               numeric(8,4),
    mgmt_fee_mode               varchar(32),
    sales_fee                   varchar(8),
    sales_fee_rate              numeric(8,4),
    early_fee                   varchar(8),
    early_fee_amount            numeric(18,2),
    fee_base                    varchar(32),
    other_fee_desc              varchar(500),
    age_min                     integer,
    age_max                     integer,
    need_risk_eval              varchar(8),
    risk_eval_level             varchar(32),
    new_customer_only           varchar(8),
    cust_level_req              varchar(200),
    need_face_sign              varchar(8),
    support_agency              varchar(8),
    agency_orgs                 varchar(200),
    target_cust_desc            varchar(500),

    -- M4 文档、合规与报备（24）
    product_version             varchar(20),
    product_effective_date      varchar(10),
    prospectus_no               varchar(50),
    prospectus_version          varchar(20),
    prospectus_effective_date   varchar(10),
    risk_disclosure_no          varchar(50),
    support_esign               varchar(8),
    esign_platform              varchar(32),
    disc_freq                   varchar(32),
    disc_channels               varchar(200),
    need_reg_report             varchar(8),
    report_no                   varchar(50),
    report_date                 varchar(10),
    report_org                  varchar(32),
    risk_review_result          varchar(32),
    risk_review_basis           varchar(500),
    stress_test_result          varchar(500),
    involve_derivative          varchar(8),
    approval_no                 varchar(50),
    compliance_opinion          varchar(500),
    aml_req                     varchar(32),
    deposit_insurance           varchar(8),
    limit_control_rule          varchar(32),
    warn_threshold              numeric(8,4),

    -- M5 会计、估值与清算（12）
    account_subject_code        varchar(50),
    accounting_entity           varchar(100),
    fund_collect_account        varchar(50),
    bank_of_deposit             varchar(100),
    separate_book               varchar(8),
    valuation_method            varchar(32),
    valuation_freq              varchar(32),
    share_based                 varchar(8),
    init_nav                    numeric(18,4),
    nav_precision               integer,
    income_carry_mode           varchar(32),
    liquidation_cycle           integer,

    -- M6 运营展示与联系人（24）
    display_order               integer,
    recommend                   varchar(8),
    recommend_tags              varchar(200),
    product_icon                varchar(32),
    highlights                  varchar(500),
    sales_script                varchar(500),
    faq                         varchar(500),
    display_start               varchar(10),
    display_end                 varchar(10),
    support_combo               varchar(8),
    combo_codes                 varchar(200),
    owner                       varchar(30),
    owner_mobile                varchar(20),
    owner_email                 varchar(50),
    ops_contact                 varchar(30),
    service_phone               varchar(20),
    service_time                varchar(100),
    internal_remark             varchar(500),
    manager                     varchar(30),
    manager_phone               varchar(20),
    risk_template               varchar(32),
    sales_agreement_template    varchar(32),
    product_desc_info           varchar(500),
    remark                      varchar(500),

    -- M7 大额存单专属（7）
    big_transfer_rule           varchar(500),
    big_transfer_min_unit       numeric(18,2),
    big_transfer_fee_rate       numeric(8,4),
    big_cross_bank_transfer     varchar(8),
    big_redemption_mode         varchar(32),
    big_pledge_rate             numeric(8,4),
    big_issue_batch_no          varchar(30),

    -- M7 结构性存款专属（9）
    struct_contract_code        varchar(50),
    struct_init_price_date      varchar(10),
    struct_init_price           numeric(18,4),
    struct_observe_dates        varchar(500),
    struct_knock_in             varchar(500),
    struct_knock_out            varchar(500),
    struct_return_example       varchar(500),
    struct_derivative_counterparty varchar(100),
    struct_scenario             varchar(500),

    -- M7 定期存款专属（5）
    time_cert_rule              varchar(200),
    time_tier_table             varchar(500),
    time_cross_region           varchar(8),
    time_auto_transfer_rule     varchar(32),
    time_early_rule             varchar(500),

    -- M7 活期存款专属（4）
    curr_overdraft_rate         numeric(8,4),
    curr_auto_wealth            varchar(8),
    curr_settle_rule            varchar(500),
    curr_min_retain_handle      varchar(32),

    -- M7 通知存款专属（7）
    notice_ways                 varchar(200),
    notice_min_hours            integer,
    notice_miss_handle          varchar(32),
    notice_multi_times          varchar(8),
    notice_cancel_rule          varchar(500),
    notice_arrival_time         varchar(32),
    notice_auto_transfer_rule   varchar(32),

    -- M7 协议存款专属（9）
    agreement_sign_mode         varchar(32),
    agreement_effective_date    varchar(10),
    agreement_renewable         varchar(8),
    agreement_renew_term        integer,
    agreement_rate_mode         varchar(500),
    agreement_penalty_rule      varchar(500),
    agreement_guarantee_mode    varchar(32),
    agreement_margin_ratio      numeric(8,4),
    agreement_reg_account       varchar(50)
);

COMMENT ON TABLE aurum_product_info IS '产品信息补充（M1~M7，产品字段.md）';
COMMENT ON COLUMN aurum_product_info.product_id IS '产品主表 aurum_product.id';
COMMENT ON COLUMN aurum_product_info.combo_codes IS '组合产品代码（多选，逗号分隔）';
