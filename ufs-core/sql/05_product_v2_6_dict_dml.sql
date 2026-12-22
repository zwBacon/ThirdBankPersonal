-- =====================================================================
-- 产品中心 · 产品字段 v2.6 字典 DML（在 pdc 库执行）
-- 依据：产品字段.md（新建产品页 + 产品信息补充页枚举/说明）
-- 说明：仅补充本次新增的字典类型与字典项；PRODUCT_STATUS / PRODUCT_CURRENCY /
--       PRODUCT_RISK_LEVEL / PRODUCT_TYPE 沿用既有字典。脚本幂等，可重复执行。
-- =====================================================================

-- ---------------------------------------------------------------------
-- 一、字典类型
-- ---------------------------------------------------------------------
INSERT INTO aurum_dict_type (type_code, type_name, description, category, is_system, enabled_flag, sort_order)
SELECT v.type_code, v.type_name, v.description, 'BUSINESS', 'FALSE', 'TRUE', v.sort_order
FROM (VALUES
    ('YES_NO',                        '是否',             '通用是/否',                   '100'),
    ('PRODUCT_SUB_TYPE',              '产品子类型',       '标准/定制/专属',              '110'),
    ('SALE_CHANNEL',                  '销售渠道',         '产品可销售渠道',              '120'),
    ('SALE_REGION',                   '销售区域',         '产品可销售区域',              '130'),
    ('TERM_UNIT',                     '期限单位',         '天/月/年',                    '140'),
    ('OPEN_FREQUENCY',                '开放频率',         '开放式产品开放频率',          '150'),
    ('RATE_TYPE',                     '利率类型',         '固定/浮动',                   '160'),
    ('FLOAT_METHOD',                  '浮动方式',         '加点/乘数/区间',              '170'),
    ('INTEREST_METHOD',               '计息方式',         '单利/复利',                   '180'),
    ('PAYMENT_METHOD',                '付息方式',         '付息安排',                    '190'),
    ('DAY_COUNT_BASIS',               '计息基准',         '计息天数基准',                '200'),
    ('EARLY_WITHDRAW_INTEREST_METHOD','提前支取计息方式', '提前支取计息规则',            '210'),
    ('ISSUE_TARGET',                  '发行对象',         '个人/机构/单位',              '220'),
    ('CERTIFICATE_FORM',              '存单凭证形式',     '电子式/纸质',                 '230'),
    ('TRANSFER_PLATFORM',             '转让平台',         '大额存单转让平台',            '240'),
    ('LINKED_TARGET_TYPE',            '挂钩标的类型',     '结构性存款挂钩标的',          '250'),
    ('RETURN_TYPE',                   '收益类型',         '结构性存款收益类型',          '260'),
    ('INTEREST_CYCLE',                '结息周期',         '活期存款结息周期',            '270'),
    ('ACCOUNT_TYPE',                  '账户类型',         '活期存款账户类型',            '280'),
    ('NOTICE_PERIOD',                 '通知期限',         '通知存款期限',                '290'),
    ('NOTICE_CHANNEL',                '通知渠道',         '通知存款通知渠道',            '300'),
    ('AGREEMENT_TYPE',                '协议类型',         '协议存款协议类型',            '310'),
    ('SETTLEMENT_METHOD',             '结息方式',         '协议存款结息方式',            '320'),
    ('ISSUE_MODE',                    '发行方式',         '公开/定向/私募',              '330'),
    ('ISSUE_CYCLE_TYPE',              '发行周期类型',     '一次性/循环/滚动',            '340'),
    ('QUOTA_CONTROL_MODE',            '额度控制方式',     '总额度/单日/单客户/组合',     '350'),
    ('RATE_ADJUST_MODE',              '利率调整方式',     '固定/随基准/重定价',          '360'),
    ('REPRICING_CYCLE',               '重定价周期',       '利率重定价周期',              '370'),
    ('INTEREST_TAX',                  '利息税费处理',     '税前/税后/代扣',              '380'),
    ('RATE_PUBLIC_CHANNEL',           '利率公示渠道',     '利率公示渠道',                '390'),
    ('WITHDRAW_CHANNEL',              '支取渠道',         '产品支取渠道',                '400'),
    ('SETTLE_DAY',                    '结息日',           '结息日规则',                  '410'),
    ('COMPOUND_RULE',                 '复利规则',         '复利计算规则',                '420'),
    ('VALUE_RULE',                    '起息规则',         '起息时点规则',                '430'),
    ('FEE_MODE',                      '费用收取方式',     '一次性/按日/按季/到期',       '440'),
    ('FEE_BASE',                      '费用计提基数',     '本金/本息/日均余额',          '450'),
    ('RISK_EVAL_LEVEL',               '风险测评等级要求', '客户风险测评等级',            '460'),
    ('CUSTOMER_LEVEL',                '客户等级要求',     '客户等级',                    '470'),
    ('AGENCY_ORG',                    '代销机构',         '可代销机构',                  '480'),
    ('ESIGN_PLATFORM',                '电子签约平台',     '电子签约平台',                '490'),
    ('DISC_FREQ',                     '信息披露频率',     '信息披露频率',                '500'),
    ('DISC_CHANNEL',                  '信息披露渠道',     '信息披露渠道',                '510'),
    ('REPORT_ORG',                    '报备机构',         '监管报备机构',                '520'),
    ('RISK_REVIEW_RESULT',            '风险等级复核结果', '风险等级复核结果',            '530'),
    ('AML_REQ',                       '反洗钱要求',       '反洗钱管控要求',              '540'),
    ('LIMIT_CONTROL_RULE',            '限额管控规则',     '限额管控规则',                '550'),
    ('VALUATION_METHOD',              '估值方式',         '摊余成本/市值/不估值',        '560'),
    ('VALUATION_FREQ',                '估值频率',         '估值频率',                    '570'),
    ('INCOME_CARRY_MODE',             '收益结转方式',     '现金分红/红利再投/到期结转',  '580'),
    ('RECOMMEND_TAG',                 '推荐标签',         '产品推荐标签',                '590'),
    ('PRODUCT_ICON',                  '产品图标',         '产品展示图标',                '600'),
    ('RISK_TEMPLATE',                 '风险揭示书模板',   '风险揭示书模板',              '610'),
    ('SALES_AGREEMENT_TEMPLATE',      '销售协议模板',     '销售协议模板',                '620'),
    ('HOLIDAY_HANDLE',                '节假日处理方式',   '募集遇节假日处理',            '630'),
    ('COMBO_PRODUCT',                 '组合产品代码',     '可组合购买产品',              '640'),
    ('BIG_REDEMPTION_MODE',           '兑付方式',         '大额存单兑付方式',            '650'),
    ('AUTO_TRANSFER_RULE',            '自动转存规则',     '本息/本金/不转存',            '660'),
    ('MIN_RETAIN_HANDLE',             '最低留存处理方式', '活期最低留存处理',            '670'),
    ('NOTICE_WAY',                    '通知方式',         '通知存款通知方式',            '680'),
    ('NOTICE_MISS_HANDLE',            '未按通知支取处理', '未按通知支取处理方式',        '690'),
    ('NOTICE_ARRIVAL_TIME',           '支取到账时效',     '通知存款支取到账时效',        '700'),
    ('AGREEMENT_SIGN_MODE',           '协议签署方式',     '协议存款签署方式',            '710'),
    ('AGREEMENT_GUARANTEE_MODE',      '担保方式',         '协议存款担保方式',            '720')
) AS v(type_code, type_name, description, sort_order)
WHERE NOT EXISTS (SELECT 1 FROM aurum_dict_type t WHERE t.type_code = v.type_code AND t.deleted_flag = '0');

-- ---------------------------------------------------------------------
-- 二、字典项
-- ---------------------------------------------------------------------
INSERT INTO aurum_dict_item (type_code, item_code, item_label, item_value, sort_order, enabled_flag)
SELECT v.type_code, v.item_code, v.item_label, v.item_value, v.sort_order, 'TRUE'
FROM (VALUES
    -- 通用是否
    ('YES_NO','TRUE','是','TRUE','10'),
    ('YES_NO','FALSE','否','FALSE','20'),

    ('PRODUCT_SUB_TYPE','STD','标准产品','STD','10'),
    ('PRODUCT_SUB_TYPE','CUSTOM','定制产品','CUSTOM','20'),
    ('PRODUCT_SUB_TYPE','EXCLUSIVE','专属产品','EXCLUSIVE','30'),

    ('SALE_CHANNEL','COUNTER','柜面','COUNTER','10'),
    ('SALE_CHANNEL','MOBILE','手机银行','MOBILE','20'),
    ('SALE_CHANNEL','ONLINE','网上银行','ONLINE','30'),
    ('SALE_CHANNEL','WECHAT','微信银行','WECHAT','40'),
    ('SALE_CHANNEL','THIRD_PARTY','第三方代销','THIRD_PARTY','50'),
    ('SALE_CHANNEL','OPEN_API','开放API','OPEN_API','60'),

    ('SALE_REGION','NATIONAL','全国','NATIONAL','10'),
    ('SALE_REGION','NORTH','华北','NORTH','20'),
    ('SALE_REGION','EAST','华东','EAST','30'),
    ('SALE_REGION','SOUTH','华南','SOUTH','40'),
    ('SALE_REGION','CENTRAL','华中','CENTRAL','50'),
    ('SALE_REGION','SOUTHWEST','西南','SOUTHWEST','60'),
    ('SALE_REGION','NORTHWEST','西北','NORTHWEST','70'),
    ('SALE_REGION','NORTHEAST','东北','NORTHEAST','80'),

    ('TERM_UNIT','DAY','天','DAY','10'),
    ('TERM_UNIT','MONTH','月','MONTH','20'),
    ('TERM_UNIT','YEAR','年','YEAR','30'),

    ('OPEN_FREQUENCY','DAILY','每日开放','DAILY','10'),
    ('OPEN_FREQUENCY','WEEKLY','每周开放','WEEKLY','20'),
    ('OPEN_FREQUENCY','MONTHLY','每月开放','MONTHLY','30'),
    ('OPEN_FREQUENCY','QUARTERLY','每季开放','QUARTERLY','40'),

    ('RATE_TYPE','FIXED','固定利率','FIXED','10'),
    ('RATE_TYPE','FLOAT','浮动利率','FLOAT','20'),

    ('FLOAT_METHOD','ADD','加点','ADD','10'),
    ('FLOAT_METHOD','MULTIPLY','乘数','MULTIPLY','20'),
    ('FLOAT_METHOD','RANGE','区间','RANGE','30'),

    ('INTEREST_METHOD','SIMPLE','单利','SIMPLE','10'),
    ('INTEREST_METHOD','COMPOUND','复利','COMPOUND','20'),

    ('PAYMENT_METHOD','MATURITY','到期一次还本付息','MATURITY','10'),
    ('PAYMENT_METHOD','MONTHLY','按月付息','MONTHLY','20'),
    ('PAYMENT_METHOD','QUARTERLY','按季付息','QUARTERLY','30'),
    ('PAYMENT_METHOD','YEARLY','按年付息','YEARLY','40'),
    ('PAYMENT_METHOD','ON_DEMAND','随取随结','ON_DEMAND','50'),

    ('DAY_COUNT_BASIS','ACT_360','实际/360','ACT_360','10'),
    ('DAY_COUNT_BASIS','ACT_365','实际/365','ACT_365','20'),
    ('DAY_COUNT_BASIS','D30_360','30/360','D30_360','30'),

    ('EARLY_WITHDRAW_INTEREST_METHOD','DEMAND_RATE','按活期利率','DEMAND_RATE','10'),
    ('EARLY_WITHDRAW_INTEREST_METHOD','TIERED','靠档计息','TIERED','20'),
    ('EARLY_WITHDRAW_INTEREST_METHOD','AGREED','按约定利率','AGREED','30'),

    ('ISSUE_TARGET','INDIVIDUAL','个人','INDIVIDUAL','10'),
    ('ISSUE_TARGET','INSTITUTION','机构','INSTITUTION','20'),
    ('ISSUE_TARGET','UNIT','单位','UNIT','30'),

    ('CERTIFICATE_FORM','ELECTRONIC','电子式','ELECTRONIC','10'),
    ('CERTIFICATE_FORM','PAPER','纸质','PAPER','20'),

    ('TRANSFER_PLATFORM','OWN','本行自有平台','OWN','10'),
    ('TRANSFER_PLATFORM','THIRD','第三方转让平台','THIRD','20'),
    ('TRANSFER_PLATFORM','NONE','不支持转让','NONE','30'),

    ('LINKED_TARGET_TYPE','FX','汇率','FX','10'),
    ('LINKED_TARGET_TYPE','RATE','利率','RATE','20'),
    ('LINKED_TARGET_TYPE','GOLD','黄金','GOLD','30'),
    ('LINKED_TARGET_TYPE','COMMODITY','商品','COMMODITY','40'),
    ('LINKED_TARGET_TYPE','STOCK_INDEX','股票指数','STOCK_INDEX','50'),
    ('LINKED_TARGET_TYPE','CREDIT','信用','CREDIT','60'),

    ('RETURN_TYPE','GUARANTEED','保本浮动收益','GUARANTEED','10'),
    ('RETURN_TYPE','NON_GUARANTEED','非保本浮动收益','NON_GUARANTEED','20'),

    ('INTEREST_CYCLE','MONTHLY','按月结息','MONTHLY','10'),
    ('INTEREST_CYCLE','QUARTERLY','按季结息','QUARTERLY','20'),
    ('INTEREST_CYCLE','YEARLY','按年结息','YEARLY','30'),

    ('ACCOUNT_TYPE','PERSONAL_SETTLE','个人结算账户','PERSONAL_SETTLE','10'),
    ('ACCOUNT_TYPE','UNIT_SETTLE','单位结算账户','UNIT_SETTLE','20'),
    ('ACCOUNT_TYPE','CORPORATE','对公账户','CORPORATE','30'),

    ('NOTICE_PERIOD','D1','1天通知存款','D1','10'),
    ('NOTICE_PERIOD','D7','7天通知存款','D7','20'),

    ('NOTICE_CHANNEL','COUNTER','柜面','COUNTER','10'),
    ('NOTICE_CHANNEL','MOBILE','手机银行','MOBILE','20'),
    ('NOTICE_CHANNEL','ONLINE','网上银行','ONLINE','30'),
    ('NOTICE_CHANNEL','HOTLINE','客服电话','HOTLINE','40'),

    ('AGREEMENT_TYPE','INTERBANK','同业协议存款','INTERBANK','10'),
    ('AGREEMENT_TYPE','INSURANCE','保险公司协议存款','INSURANCE','20'),
    ('AGREEMENT_TYPE','SOCIAL_SECURITY','社保基金协议存款','SOCIAL_SECURITY','30'),
    ('AGREEMENT_TYPE','OTHER','其他','OTHER','40'),

    ('SETTLEMENT_METHOD','MONTHLY','按月结息','MONTHLY','10'),
    ('SETTLEMENT_METHOD','QUARTERLY','按季结息','QUARTERLY','20'),
    ('SETTLEMENT_METHOD','YEARLY','按年结息','YEARLY','30'),
    ('SETTLEMENT_METHOD','MATURITY','到期一次结息','MATURITY','40'),

    ('ISSUE_MODE','PUBLIC','公开发行','PUBLIC','10'),
    ('ISSUE_MODE','DIRECTED','定向发行','DIRECTED','20'),
    ('ISSUE_MODE','PRIVATE','私募发行','PRIVATE','30'),

    ('ISSUE_CYCLE_TYPE','ONCE','一次性发行','ONCE','10'),
    ('ISSUE_CYCLE_TYPE','CYCLE','循环发行','CYCLE','20'),
    ('ISSUE_CYCLE_TYPE','ROLLING','滚动发行','ROLLING','30'),

    ('QUOTA_CONTROL_MODE','TOTAL','总额度控制','TOTAL','10'),
    ('QUOTA_CONTROL_MODE','DAILY','单日额度控制','DAILY','20'),
    ('QUOTA_CONTROL_MODE','CUSTOMER','单客户额度控制','CUSTOMER','30'),
    ('QUOTA_CONTROL_MODE','COMBINED','组合控制','COMBINED','40'),

    ('RATE_ADJUST_MODE','FIXED','固定不变','FIXED','10'),
    ('RATE_ADJUST_MODE','FOLLOW_BENCHMARK','随基准利率调整','FOLLOW_BENCHMARK','20'),
    ('RATE_ADJUST_MODE','REPRICING','定期重定价','REPRICING','30'),

    ('REPRICING_CYCLE','M1','1个月','M1','10'),
    ('REPRICING_CYCLE','M3','3个月','M3','20'),
    ('REPRICING_CYCLE','M6','6个月','M6','30'),
    ('REPRICING_CYCLE','Y1','1年','Y1','40'),

    ('INTEREST_TAX','PRE_TAX','税前','PRE_TAX','10'),
    ('INTEREST_TAX','POST_TAX','税后','POST_TAX','20'),
    ('INTEREST_TAX','WITHHOLDING','代扣代缴','WITHHOLDING','30'),

    ('RATE_PUBLIC_CHANNEL','WEBSITE','官网','WEBSITE','10'),
    ('RATE_PUBLIC_CHANNEL','MOBILE','手机银行','MOBILE','20'),
    ('RATE_PUBLIC_CHANNEL','BRANCH','网点公示','BRANCH','30'),
    ('RATE_PUBLIC_CHANNEL','SMS','短信通知','SMS','40'),

    ('WITHDRAW_CHANNEL','COUNTER','柜面','COUNTER','10'),
    ('WITHDRAW_CHANNEL','MOBILE','手机银行','MOBILE','20'),
    ('WITHDRAW_CHANNEL','ONLINE','网上银行','ONLINE','30'),
    ('WITHDRAW_CHANNEL','SMART_COUNTER','智能柜台','SMART_COUNTER','40'),

    ('SETTLE_DAY','DAY20','每月20日','DAY20','10'),
    ('SETTLE_DAY','QUARTER_END20','每季末月20日','QUARTER_END20','20'),
    ('SETTLE_DAY','YEAR_1220','每年12月20日','YEAR_1220','30'),
    ('SETTLE_DAY','MATURITY','到期日','MATURITY','40'),

    ('COMPOUND_RULE','NONE','不计复利','NONE','10'),
    ('COMPOUND_RULE','YEARLY','按年复利','YEARLY','20'),
    ('COMPOUND_RULE','QUARTERLY','按季复利','QUARTERLY','30'),

    ('VALUE_RULE','T0','T+0','T0','10'),
    ('VALUE_RULE','T1','T+1','T1','20'),
    ('VALUE_RULE','T2','T+2','T2','30'),

    ('FEE_MODE','ONE_TIME','一次性收取','ONE_TIME','10'),
    ('FEE_MODE','DAILY','按日计提','DAILY','20'),
    ('FEE_MODE','QUARTERLY','按季计提','QUARTERLY','30'),
    ('FEE_MODE','MATURITY','到期收取','MATURITY','40'),

    ('FEE_BASE','PRINCIPAL','本金','PRINCIPAL','10'),
    ('FEE_BASE','PRINCIPAL_INTEREST','本息合计','PRINCIPAL_INTEREST','20'),
    ('FEE_BASE','AVG_BALANCE','日均余额','AVG_BALANCE','30'),

    ('RISK_EVAL_LEVEL','R1_PLUS','R1及以上','R1_PLUS','10'),
    ('RISK_EVAL_LEVEL','R2_PLUS','R2及以上','R2_PLUS','20'),
    ('RISK_EVAL_LEVEL','R3_PLUS','R3及以上','R3_PLUS','30'),
    ('RISK_EVAL_LEVEL','R4_PLUS','R4及以上','R4_PLUS','40'),

    ('CUSTOMER_LEVEL','NORMAL','普通客户','NORMAL','10'),
    ('CUSTOMER_LEVEL','GOLD','金卡客户','GOLD','20'),
    ('CUSTOMER_LEVEL','PLATINUM','白金卡客户','PLATINUM','30'),
    ('CUSTOMER_LEVEL','DIAMOND','钻石卡客户','DIAMOND','40'),
    ('CUSTOMER_LEVEL','PRIVATE_BANK','私人银行客户','PRIVATE_BANK','50'),

    ('AGENCY_ORG','BANK_A','A银行','BANK_A','10'),
    ('AGENCY_ORG','SEC_B','B证券','SEC_B','20'),
    ('AGENCY_ORG','FUND_C','C基金销售','FUND_C','30'),
    ('AGENCY_ORG','INS_D','D保险','INS_D','40'),

    ('ESIGN_PLATFORM','CFCA','CFCA','CFCA','10'),
    ('ESIGN_PLATFORM','INNER','行内电子签章平台','INNER','20'),
    ('ESIGN_PLATFORM','THIRD','第三方平台','THIRD','30'),

    ('DISC_FREQ','DAILY','每日','DAILY','10'),
    ('DISC_FREQ','WEEKLY','每周','WEEKLY','20'),
    ('DISC_FREQ','MONTHLY','每月','MONTHLY','30'),
    ('DISC_FREQ','QUARTERLY','每季','QUARTERLY','40'),
    ('DISC_FREQ','NONE','不披露','NONE','50'),

    ('DISC_CHANNEL','WEBSITE','官网','WEBSITE','10'),
    ('DISC_CHANNEL','MOBILE','手机银行','MOBILE','20'),
    ('DISC_CHANNEL','BRANCH','网点','BRANCH','30'),
    ('DISC_CHANNEL','SMS','短信','SMS','40'),
    ('DISC_CHANNEL','EMAIL','邮件','EMAIL','50'),

    ('REPORT_ORG','PBOC','人民银行','PBOC','10'),
    ('REPORT_ORG','NFRA','金融监管总局','NFRA','20'),
    ('REPORT_ORG','LOCAL','地方金融监管局','LOCAL','30'),
    ('REPORT_ORG','OTHER','其他','OTHER','40'),

    ('RISK_REVIEW_RESULT','SAME','与初次评级一致','SAME','10'),
    ('RISK_REVIEW_RESULT','UP','上调一级','UP','20'),
    ('RISK_REVIEW_RESULT','DOWN','下调一级','DOWN','30'),

    ('AML_REQ','STANDARD','标准','STANDARD','10'),
    ('AML_REQ','ENHANCED','加强','ENHANCED','20'),
    ('AML_REQ','SIMPLIFIED','简化','SIMPLIFIED','30'),

    ('LIMIT_CONTROL_RULE','SINGLE','单笔限额','SINGLE','10'),
    ('LIMIT_CONTROL_RULE','DAILY','单日累计限额','DAILY','20'),
    ('LIMIT_CONTROL_RULE','CUSTOMER','单客户限额','CUSTOMER','30'),
    ('LIMIT_CONTROL_RULE','NONE','无限制','NONE','40'),

    ('VALUATION_METHOD','AMORTIZED','摊余成本法','AMORTIZED','10'),
    ('VALUATION_METHOD','MARKET','市值法','MARKET','20'),
    ('VALUATION_METHOD','NONE','不估值','NONE','30'),

    ('VALUATION_FREQ','DAILY','每日','DAILY','10'),
    ('VALUATION_FREQ','WEEKLY','每周','WEEKLY','20'),
    ('VALUATION_FREQ','MONTHLY','每月','MONTHLY','30'),

    ('INCOME_CARRY_MODE','CASH','现金分红','CASH','10'),
    ('INCOME_CARRY_MODE','REINVEST','红利再投','REINVEST','20'),
    ('INCOME_CARRY_MODE','MATURITY','到期一次性结转','MATURITY','30'),

    ('RECOMMEND_TAG','HOT','热销','HOT','10'),
    ('RECOMMEND_TAG','NEW','新品','NEW','20'),
    ('RECOMMEND_TAG','HIGH_YIELD','高收益','HIGH_YIELD','30'),
    ('RECOMMEND_TAG','STABLE','稳健','STABLE','40'),
    ('RECOMMEND_TAG','LIMITED','限时','LIMITED','50'),

    ('PRODUCT_ICON','DEPOSIT','存款类图标','DEPOSIT','10'),
    ('PRODUCT_ICON','STRUCTURED','结构性存款图标','STRUCTURED','20'),
    ('PRODUCT_ICON','CD','大额存单图标','CD','30'),
    ('PRODUCT_ICON','CUSTOM','自定义','CUSTOM','40'),

    ('RISK_TEMPLATE','STD_V1','标准模板V1','STD_V1','10'),
    ('RISK_TEMPLATE','STD_V2','标准模板V2','STD_V2','20'),
    ('RISK_TEMPLATE','STRUCTURED','结构性存款专用','STRUCTURED','30'),
    ('RISK_TEMPLATE','CD','大额存单专用','CD','40'),

    ('SALES_AGREEMENT_TEMPLATE','PERSONAL','个人客户协议','PERSONAL','10'),
    ('SALES_AGREEMENT_TEMPLATE','INSTITUTION','机构客户协议','INSTITUTION','20'),
    ('SALES_AGREEMENT_TEMPLATE','GENERAL','通用协议','GENERAL','30'),

    ('HOLIDAY_HANDLE','POSTPONE','顺延至下一工作日','POSTPONE','10'),
    ('HOLIDAY_HANDLE','EARLY_STOP','提前截止','EARLY_STOP','20'),
    ('HOLIDAY_HANDLE','NORMAL','照常受理','NORMAL','30'),

    ('COMBO_PRODUCT','STD_COMBO','标准组合','STD_COMBO','10'),
    ('COMBO_PRODUCT','CUSTOM_COMBO','自定义组合','CUSTOM_COMBO','20'),

    ('BIG_REDEMPTION_MODE','AUTO','到期自动兑付至绑定账户','AUTO','10'),
    ('BIG_REDEMPTION_MODE','COUNTER','柜面支取','COUNTER','20'),
    ('BIG_REDEMPTION_MODE','TRANSFER','转账兑付','TRANSFER','30'),

    ('AUTO_TRANSFER_RULE','P_I','本息转存','P_I','10'),
    ('AUTO_TRANSFER_RULE','P','本金转存','P','20'),
    ('AUTO_TRANSFER_RULE','NONE','不转存','NONE','30'),

    ('MIN_RETAIN_HANDLE','TO_DEMAND','不足则转入活期','TO_DEMAND','10'),
    ('MIN_RETAIN_HANDLE','AUTO_FILL','自动补足','AUTO_FILL','20'),
    ('MIN_RETAIN_HANDLE','NONE','不处理','NONE','30'),

    ('NOTICE_WAY','COUNTER','柜面预约','COUNTER','10'),
    ('NOTICE_WAY','MOBILE','手机银行预约','MOBILE','20'),
    ('NOTICE_WAY','ONLINE','网银预约','ONLINE','30'),
    ('NOTICE_WAY','HOTLINE','电话客服预约','HOTLINE','40'),

    ('NOTICE_MISS_HANDLE','DEMAND_RATE','按活期计息','DEMAND_RATE','10'),
    ('NOTICE_MISS_HANDLE','NO_INTEREST','不计息','NO_INTEREST','20'),
    ('NOTICE_MISS_HANDLE','NOTICE_RATE','按通知利率计息','NOTICE_RATE','30'),

    ('NOTICE_ARRIVAL_TIME','REALTIME','实时到账','REALTIME','10'),
    ('NOTICE_ARRIVAL_TIME','T0_END','T+0日终到账','T0_END','20'),
    ('NOTICE_ARRIVAL_TIME','T1','T+1到账','T1','30'),

    ('AGREEMENT_SIGN_MODE','PAPER','纸质签署','PAPER','10'),
    ('AGREEMENT_SIGN_MODE','ELECTRONIC','电子签署','ELECTRONIC','20'),
    ('AGREEMENT_SIGN_MODE','OFFLINE_ELECTRONIC','线下+电子','OFFLINE_ELECTRONIC','30'),

    ('AGREEMENT_GUARANTEE_MODE','NONE','无担保','NONE','10'),
    ('AGREEMENT_GUARANTEE_MODE','MARGIN','保证金','MARGIN','20'),
    ('AGREEMENT_GUARANTEE_MODE','MORTGAGE','抵押','MORTGAGE','30'),
    ('AGREEMENT_GUARANTEE_MODE','THIRD_PARTY','第三方担保','THIRD_PARTY','40')
) AS v(type_code, item_code, item_label, item_value, sort_order)
WHERE NOT EXISTS (
    SELECT 1 FROM aurum_dict_item i
    WHERE i.type_code = v.type_code AND i.item_code = v.item_code AND i.deleted_flag = '0'
);
