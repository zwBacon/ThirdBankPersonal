-- =====================================================================
-- 产品中心 · 初始化数据（数据库：ydbank_product）
-- 版本：V3
-- 依据：docs/spec/13-appendix-init.md 附录 D-8、docs/spec/10-product.md 11.2
-- 说明：
--   1. 附录 D 第 8 项数据属产品库，禁止由配置中心跨库写入，故在本服务初始化；
--   2. 第一阶段产品类型为活期存款、整存整取定期存款，理财类保留结构暂不启用；
--   3. 字段定义按申报（DECLARE）与发行（ISSUE）两阶段配置，产品创建时快照版本。
-- =====================================================================

-- ---------------------------------------------------------------------
-- 1. 产品类型
-- ---------------------------------------------------------------------
INSERT INTO prd_type (id, prod_type_code, prod_type_name, category, field_version, sort_no, status, remark) VALUES
(7101, 'CURRENT_DEPOSIT',   '活期存款',           'DEPOSIT', 1, 10, 'ENABLED', '第一阶段产品类型'),
(7102, 'FIXED_TERM_DEPOSIT', '整存整取定期存款',   'DEPOSIT', 1, 20, 'ENABLED', '第一阶段产品类型');

-- ---------------------------------------------------------------------
-- 2. 字段定义（两个产品类型共用一套申报/发行字段，版本 1）
-- ---------------------------------------------------------------------
INSERT INTO prd_field_def (id, prod_type_id, def_version, field_code, field_name, data_type, stage,
                           group_name, required_flag, dict_type_code, sort_no, status)
SELECT 710000 + t.t_idx * 1000 + f.f_idx,
       pt.id,
       1,
       f.field_code,
       f.field_name,
       f.data_type,
       f.stage,
       f.group_name,
       f.required_flag,
       f.dict_type_code,
       f.f_idx * 10,
       'ENABLED'
FROM (VALUES ('CURRENT_DEPOSIT', 1), ('FIXED_TERM_DEPOSIT', 2)) AS t(prod_type_code, t_idx)
JOIN prd_type pt ON pt.prod_type_code = t.prod_type_code AND pt.del_flag = 0
CROSS JOIN (VALUES
    -- 基础信息
    (1,  'prodName',             '产品名称',       'STRING', 'DECLARE', '基础信息',     1, NULL),
    (2,  'prodCode',             '产品代码',       'STRING', 'DECLARE', '基础信息',     1, NULL),
    (3,  'prodTypeCode',         '产品类型',       'STRING', 'DECLARE', '基础信息',     1, NULL),
    (4,  'catalogId',            '所属目录',       'STRING', 'DECLARE', '基础信息',     1, NULL),
    (5,  'currency',             '币种',           'STRING', 'DECLARE', '基础信息',     1, NULL),
    (6,  'prodIntro',            '产品简介',       'STRING', 'DECLARE', '基础信息',     0, NULL),
    -- 分类属性
    (7,  'raiseProperty',        '募集属性',       'STRING', 'DECLARE', '分类属性',     0, NULL),
    (8,  'prodNature',           '产品性质',       'STRING', 'DECLARE', '分类属性',     0, NULL),
    (9,  'riskLevel',            '风险等级',       'STRING', 'DECLARE', '分类属性',     0, NULL),
    (10, 'customerType',         '适用客户类型',   'STRING', 'DECLARE', '分类属性',     0, NULL),
    -- 期限与起点
    (11, 'minAmount',            '起存金额',       'AMOUNT', 'DECLARE', '期限与起点',   1, NULL),
    (12, 'termValue',            '存期',           'NUMBER', 'DECLARE', '期限与起点',   1, NULL),
    (13, 'termUnit',             '期限单位',       'STRING', 'DECLARE', '期限与起点',   1, NULL),
    (14, 'incrementAmount',      '最小递增金额',   'AMOUNT', 'DECLARE', '期限与起点',   0, NULL),
    -- 利率与计息
    (15, 'rateScheme',           '利率方案',       'STRING', 'DECLARE', '利率与计息',   1, NULL),
    (16, 'execRate',             '执行利率',       'RATE',   'DECLARE', '利率与计息',   1, NULL),
    (17, 'interestMethod',       '计息方式',       'STRING', 'DECLARE', '利率与计息',   1, NULL),
    (18, 'settleMethod',         '结息方式',       'STRING', 'DECLARE', '利率与计息',   1, NULL),
    (19, 'dayRateBase',          '日利率基准',     'STRING', 'DECLARE', '利率与计息',   0, NULL),
    -- 支取规则
    (20, 'earlyWithdrawRule',    '提前支取规则',   'STRING', 'DECLARE', '支取规则',     0, NULL),
    (21, 'partialWithdrawTimes', '部分支取次数',   'NUMBER', 'DECLARE', '支取规则',     0, NULL),
    (22, 'autoRenewFlag',        '自动转存标志',   'STRING', 'DECLARE', '支取规则',     0, NULL),
    -- 销售范围
    (23, 'saleChannel',          '可售渠道',       'STRING', 'DECLARE', '销售范围',     0, NULL),
    (24, 'saleOrg',              '可售机构',       'STRING', 'DECLARE', '销售范围',     0, NULL),
    (25, 'saleStartDate',        '发行起始日',     'DATE',   'DECLARE', '销售范围',     0, NULL),
    (26, 'saleEndDate',          '发行结束日',     'DATE',   'DECLARE', '销售范围',     0, NULL),
    -- 其他
    (27, 'remark',               '备注',           'STRING', 'DECLARE', '其他',         0, NULL),
    (28, 'attachNote',           '附件说明',       'STRING', 'DECLARE', '其他',         0, NULL),
    -- 发行日期信息
    (29, 'valueDate',            '起息日',         'DATE',   'ISSUE',   '发行日期信息', 0, NULL),
    (30, 'maturityDate',         '到期日',         'DATE',   'ISSUE',   '发行日期信息', 0, NULL),
    (31, 'raisePeriod',          '募集期',         'NUMBER', 'ISSUE',   '发行日期信息', 0, NULL),
    -- 募集信息
    (32, 'raiseLimit',           '募集规模上限',   'AMOUNT', 'ISSUE',   '募集信息',     0, NULL),
    (33, 'raiseFloor',           '募集下限',       'AMOUNT', 'ISSUE',   '募集信息',     0, NULL),
    (34, 'raiseMethod',          '募集方式',       'STRING', 'ISSUE',   '募集信息',     0, NULL),
    (35, 'raiseFailDeal',        '募集失败处理',   'STRING', 'ISSUE',   '募集信息',     0, NULL),
    -- 利率与费率
    (36, 'baseRate',             '基准利率',       'RATE',   'ISSUE',   '利率与费率',   0, NULL),
    (37, 'floatMethod',          '浮动方式',       'STRING', 'ISSUE',   '利率与费率',   0, NULL),
    (38, 'segmentRate',          '分段利率',       'STRING', 'ISSUE',   '利率与费率',   0, NULL),
    (39, 'feeItem',              '费率项',         'STRING', 'ISSUE',   '利率与费率',   0, NULL),
    (40, 'feeChargeMethod',      '费用收取方式',   'STRING', 'ISSUE',   '利率与费率',   0, NULL),
    -- 计息与结息
    (41, 'interestBase',         '计息基准',       'STRING', 'ISSUE',   '计息与结息',   0, NULL),
    (42, 'settleCycle',          '结息周期',       'STRING', 'ISSUE',   '计息与结息',   0, NULL),
    (43, 'settleDate',           '结息日',         'STRING', 'ISSUE',   '计息与结息',   0, NULL),
    (44, 'interestPostingMethod', '利息入账方式',  'STRING', 'ISSUE',   '计息与结息',   0, NULL),
    -- 申赎信息
    (45, 'purchaseMin',          '申购起点',       'AMOUNT', 'ISSUE',   '申赎信息',     0, NULL),
    (46, 'redeemRule',           '赎回规则',       'STRING', 'ISSUE',   '申赎信息',     0, NULL),
    (47, 'arrivalTime',          '到账时间',       'STRING', 'ISSUE',   '申赎信息',     0, NULL),
    (48, 'openDayRule',          '开放日规则',     'STRING', 'ISSUE',   '申赎信息',     0, NULL),
    -- 额度与准入
    (49, 'singleLimit',          '单笔限额',       'AMOUNT', 'ISSUE',   '额度与准入',   0, NULL),
    (50, 'customerLimit',        '单客户限额',     'AMOUNT', 'ISSUE',   '额度与准入',   0, NULL),
    -- 其他
    (51, 'perfBenchmark',        '业绩比较基准',   'STRING', 'ISSUE',   '其他',         0, NULL),
    (52, 'infoDisclosure',       '信息披露方式',   'STRING', 'ISSUE',   '其他',         0, NULL)
) AS f(f_idx, field_code, field_name, data_type, stage, group_name, required_flag, dict_type_code);

-- ---------------------------------------------------------------------
-- 3. 附件类型（第一阶段两个产品类型各配置四类必需附件）
-- ---------------------------------------------------------------------
INSERT INTO prd_attach_type (id, prod_type_id, attach_code, attach_name, required_flag, generable_flag, sort_no, status)
SELECT 720000 + t.t_idx * 100 + a.a_idx,
       pt.id,
       a.attach_code,
       a.attach_name,
       a.required_flag,
       a.generable_flag,
       a.a_idx * 10,
       'ENABLED'
FROM (VALUES ('CURRENT_DEPOSIT', 1), ('FIXED_TERM_DEPOSIT', 2)) AS t(prod_type_code, t_idx)
JOIN prd_type pt ON pt.prod_type_code = t.prod_type_code AND pt.del_flag = 0
CROSS JOIN (VALUES
    (1, 'ATT_PROSPECTUS',       '产品说明书',   1, 1),
    (2, 'ATT_AGREEMENT',        '产品协议',     1, 1),
    (3, 'ATT_RISK_DISCLOSURE',  '风险揭示书',   1, 1),
    (4, 'ATT_RATE_PLAN',        '利率方案',     0, 1)
) AS a(a_idx, attach_code, attach_name, required_flag, generable_flag);
