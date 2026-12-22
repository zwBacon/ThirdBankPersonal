// ============================================================
// types/feature-full.ts · 产品参数全字段元数据（12 组 / 126 字段）
// 来源：DATABASE_SPEC v1.0.2（biz 45 + compliance 33 + deposit 48 + issuer 9）
// 说明：本文件供 P22 产品参数页 & P21 产品模板配置页共用
// ============================================================

import type { FieldType } from './feature-config'

/** 12 个分组 key */
export type FullGroupKey =
  | 'sale'
  | 'term'
  | 'rate'
  | 'fee'
  | 'liquidity'
  | 'transfer'
  | 'operation'
  | 'compliance'
  | 'accounting'
  | 'investment'
  | 'structured'
  | 'fx'
  | 'issuer'

/** 底层表来源 */
export type FullFieldSource = 'biz' | 'compliance' | 'deposit' | 'issuer'

export interface FullFieldMeta {
  key: string
  label: string
  type: FieldType
  dictCode?: string
  required?: boolean
  placeholder?: string
  help?: string
  /** 只在指定产品类型下展示（空=全类型展示） */
  productTypes?: string[]
  maxLength?: number
  precision?: number
  /** 底层表来源，用于保存时按 setCode 分组 */
  source: FullFieldSource
}

export interface FullGroupMeta {
  key: FullGroupKey
  label: string
  description?: string
  fields: FullFieldMeta[]
}

/* ============================================================
 * 12 组字段定义
 * ============================================================ */

export const FULL_FIELD_GROUPS: FullGroupMeta[] = [
  // ========== 组 1：销售信息 ==========
  {
    key: 'sale',
    label: '销售信息',
    description: '销售渠道、区域、客群准入',
    fields: [
      {
        key: 'saleChannels',
        label: '销售渠道',
        type: 'multiSelect',
        dictCode: 'SALE_CHANNEL',
        source: 'biz',
      },
      {
        key: 'serviceChannels',
        label: '服务渠道',
        type: 'multiSelect',
        dictCode: 'SALE_CHANNEL',
        source: 'biz',
      },
      {
        key: 'serviceRegion',
        label: '服务地域',
        type: 'select',
        dictCode: 'SALE_REGION',
        source: 'biz',
      },
      { key: 'saleTimeRule', label: '销售时间规则', type: 'text', source: 'biz', maxLength: 200 },
      { key: 'onlineSignSupported', label: '支持线上签约', type: 'switch', source: 'biz' },
      { key: 'isAgencySale', label: '支持代销', type: 'switch', source: 'biz' },
      {
        key: 'salesRegionExtended',
        label: '销售区域（含境外）',
        type: 'text',
        source: 'biz',
        maxLength: 200,
      },
      {
        key: 'raiseMode',
        label: '募集方式',
        type: 'select',
        dictCode: 'ISSUE_MODE',
        source: 'biz',
      },
      {
        key: 'qualifiedInvestorScope',
        label: '合格投资者范围',
        type: 'select',
        dictCode: 'QUALIFIED_INVESTOR',
        source: 'compliance',
      },
      { key: 'isPrivateBankOnly', label: '面向私行客户', type: 'switch', source: 'compliance' },
    ],
  },

  // ========== 组 2：期限与募集 ==========
  {
    key: 'term',
    label: '期限与募集',
    description: '持有期、募集期、到期处理',
    fields: [
      { key: 'minHoldingPeriod', label: '最短持有期', type: 'text', source: 'biz', maxLength: 20 },
      { key: 'raiseStartDate', label: '募集期起始日', type: 'date', source: 'biz' },
      { key: 'raiseEndDate', label: '募集期结束日', type: 'date', source: 'biz' },
      { key: 'statusEffectiveDate', label: '状态生效日', type: 'date', source: 'biz' },
      {
        key: 'earlyTerminationParty',
        label: '提前终止权归属',
        type: 'select',
        dictCode: 'EARLY_TERM_PARTY',
        source: 'biz',
      },
      { key: 'maturityLimit', label: '到期时限', type: 'text', source: 'biz', maxLength: 30 },
    ],
  },

  // ========== 组 3：利率信息 ==========
  {
    key: 'rate',
    label: '利率信息',
    description: '利率类型、执行利率、计息规则',
    fields: [
      {
        key: 'baseRateType',
        label: '基准利率类型',
        type: 'select',
        dictCode: 'RATE_TYPE',
        source: 'biz',
      },
      {
        key: 'rateType',
        label: '产品利率类型',
        type: 'select',
        dictCode: 'RATE_TYPE',
        source: 'deposit',
        required: true,
      },
      {
        key: 'execRate',
        label: '执行利率（%）',
        type: 'rate',
        precision: 4,
        source: 'deposit',
        required: true,
      },
      {
        key: 'rateFloatRatio',
        label: '利率上浮比例（%）',
        type: 'percent',
        precision: 2,
        source: 'deposit',
      },
      {
        key: 'interestCalcMode',
        label: '计息方式',
        type: 'select',
        dictCode: 'INTEREST_CALC_MODE',
        source: 'deposit',
      },
      {
        key: 'interestCalcFreq',
        label: '计息频率',
        type: 'select',
        dictCode: 'INTEREST_CALC_FREQ',
        source: 'deposit',
      },
      {
        key: 'interestPayMode',
        label: '付息方式',
        type: 'select',
        dictCode: 'INTEREST_PAY_MODE',
        source: 'deposit',
      },
      {
        key: 'interestPayCycle',
        label: '付息周期',
        type: 'select',
        dictCode: 'INTEREST_PAY_FREQ',
        source: 'deposit',
      },
    ],
  },

  // ========== 组 4：费率信息 ==========
  {
    key: 'fee',
    label: '费率信息',
    description: '各项费用率、计提方式',
    fields: [
      {
        key: 'pricingMode',
        label: '定价方式',
        type: 'select',
        dictCode: 'PRICING_MODE',
        source: 'biz',
      },
      {
        key: 'managementFeeRate',
        label: '管理费率（%）',
        type: 'percent',
        precision: 4,
        source: 'biz',
      },
      {
        key: 'custodyFeeRate',
        label: '托管费率（%）',
        type: 'percent',
        precision: 4,
        source: 'biz',
      },
      {
        key: 'salesServiceFeeRate',
        label: '销售服务费率（%）',
        type: 'percent',
        precision: 4,
        source: 'biz',
      },
      {
        key: 'subscriptionFeeRate',
        label: '认购/申购费率（%）',
        type: 'percent',
        precision: 4,
        source: 'biz',
      },
      {
        key: 'redemptionFeeRate',
        label: '赎回费率（%）',
        type: 'percent',
        precision: 4,
        source: 'biz',
      },
      {
        key: 'excessPerformanceFee',
        label: '超额业绩报酬计提方式',
        type: 'text',
        source: 'biz',
        maxLength: 200,
      },
      { key: 'feeCalcBase', label: '费用计算基数', type: 'text', source: 'biz', maxLength: 100 },
      {
        key: 'feeChargeTiming',
        label: '费用收取时点',
        type: 'select',
        dictCode: 'FEE_CHARGE_TIMING',
        source: 'biz',
      },
      { key: 'hasEarlyTerminationFee', label: '收取提前终止费', type: 'switch', source: 'biz' },
      {
        key: 'otherOneTimeFee',
        label: '其他一次性费用',
        type: 'text',
        source: 'biz',
        maxLength: 200,
      },
    ],
  },

  // ========== 组 5：申赎与流动性 ==========
  {
    key: 'liquidity',
    label: '申赎与流动性',
    description: '开放频率、确认时效、提前支取',
    fields: [
      { key: 'openFrequency', label: '开放频率', type: 'text', source: 'biz', maxLength: 100 },
      {
        key: 'subscriptionConfirmTtl',
        label: '申购确认时效',
        type: 'text',
        source: 'biz',
        maxLength: 50,
      },
      {
        key: 'redemptionArrivalTtl',
        label: '赎回到账时效',
        type: 'text',
        source: 'biz',
        maxLength: 50,
      },
      {
        key: 'largeRedemptionRule',
        label: '巨额赎回处理规则',
        type: 'text',
        source: 'biz',
        maxLength: 200,
      },
      { key: 'supportSip', label: '支持定投', type: 'switch', source: 'biz' },
      { key: 'isEarlyWithdraw', label: '支持提前支取', type: 'switch', source: 'deposit' },
      {
        key: 'earlyWithdrawRule',
        label: '提前支取规则',
        type: 'select',
        dictCode: 'EARLY_WITHDRAW_RULE',
        source: 'deposit',
      },
      {
        key: 'earlyWithdrawPenalty',
        label: '提前支取罚息',
        type: 'select',
        dictCode: 'EARLY_WITHDRAW_PENALTY',
        source: 'deposit',
      },
      {
        key: 'earlyWithdrawPenaltyRatio',
        label: '提前支取违约金比例（%）',
        type: 'percent',
        precision: 2,
        source: 'deposit',
      },
      { key: 'isPartialWithdraw', label: '支持部分支取', type: 'switch', source: 'deposit' },
      {
        key: 'minRemainingAmount',
        label: '最低留存金额（元）',
        type: 'amount',
        precision: 2,
        source: 'deposit',
      },
      { key: 'noticePeriodDays', label: '通知期天数', type: 'integer', source: 'deposit' },
    ],
  },

  // ========== 组 6：转让与质押 ==========
  {
    key: 'transfer',
    label: '转让与质押',
    description: '转让规则、质押、自动转存',
    fields: [
      { key: 'isTransferable', label: '可转让', type: 'switch', source: 'deposit' },
      { key: 'isPledgeable', label: '可质押', type: 'switch', source: 'deposit' },
      {
        key: 'largeCertTransferRule',
        label: '大额存单转让规则',
        type: 'select',
        dictCode: 'LARGE_CERT_TRANSFER_RULE',
        source: 'deposit',
      },
      { key: 'isAutoRenew', label: '自动转存', type: 'switch', source: 'deposit' },
      { key: 'renewTerm', label: '转存期限', type: 'text', source: 'deposit', maxLength: 30 },
      {
        key: 'renewRateType',
        label: '转存利率类型',
        type: 'select',
        dictCode: 'RENEW_RATE_TYPE',
        source: 'deposit',
      },
    ],
  },

  // ========== 组 7：运营与凭证 ==========
  {
    key: 'operation',
    label: '运营与凭证',
    description: '存款类型、凭证、睡眠账户、模板',
    fields: [
      {
        key: 'depositType',
        label: '存款类型',
        type: 'select',
        dictCode: 'DEPOSIT_TYPE',
        source: 'deposit',
      },
      {
        key: 'depositTermVariety',
        label: '存款期限品种',
        type: 'select',
        dictCode: 'DEPOSIT_TERM_VARIETY',
        source: 'deposit',
      },
      {
        key: 'certificateType',
        label: '存款凭证类型',
        type: 'select',
        dictCode: 'CERTIFICATE_TYPE',
        source: 'deposit',
      },
      { key: 'canIssueCertificate', label: '可开立存款证明', type: 'switch', source: 'deposit' },
      {
        key: 'cashWithdrawScope',
        label: '通兑范围',
        type: 'text',
        source: 'deposit',
        maxLength: 100,
      },
      { key: 'isRegistered', label: '记名', type: 'switch', source: 'deposit' },
      { key: 'isReportable', label: '可挂失', type: 'switch', source: 'deposit' },
      {
        key: 'dormantAccountRule',
        label: '睡眠账户判定规则',
        type: 'text',
        source: 'deposit',
        maxLength: 200,
      },
      { key: 'isLargeCertificate', label: '大额存单标识', type: 'switch', source: 'deposit' },
      { key: 'statementGenerationFlag', label: '对账单生成标志', type: 'switch', source: 'biz' },
      {
        key: 'notificationTemplateId',
        label: '通知模板标识',
        type: 'text',
        source: 'biz',
        maxLength: 64,
      },
      {
        key: 'contractTemplateId',
        label: '合同模板标识',
        type: 'text',
        source: 'biz',
        maxLength: 64,
      },
      { key: 'prospectusVersion', label: '说明书版本', type: 'text', source: 'biz', maxLength: 32 },
      {
        key: 'trailReferralRule',
        label: '尾随/转介规则',
        type: 'text',
        source: 'biz',
        maxLength: 200,
      },
    ],
  },

  // ========== 组 8：合规与风险 ==========
  {
    key: 'compliance',
    label: '合规与风险',
    description: '风险等级、反洗钱、投资者适当性',
    fields: [
      { key: 'isCashManagement', label: '现金管理类', type: 'switch', source: 'compliance' },
      { key: 'isNavBased', label: '净值型', type: 'switch', source: 'compliance' },
      { key: 'riskAssessDate', label: '风险评定日期', type: 'date', source: 'compliance' },
      {
        key: 'principalLossDesc',
        label: '本金损失描述',
        type: 'textarea',
        source: 'compliance',
        maxLength: 500,
      },
      {
        key: 'amlRiskLevel',
        label: '反洗钱风险等级',
        type: 'select',
        dictCode: 'AML_RISK_LEVEL',
        source: 'compliance',
      },
      { key: 'isDepositInsurance', label: '纳入存款保险', type: 'switch', source: 'compliance' },
      { key: 'isWealthRegistration', label: '纳入理财登记', type: 'switch', source: 'compliance' },
      { key: 'productActiveFlag', label: '产品业务有效', type: 'switch', source: 'compliance' },
      {
        key: 'needSuitabilityAssessment',
        label: '需适当性评估',
        type: 'switch',
        source: 'compliance',
      },
      {
        key: 'riskStatement',
        label: '风险揭示',
        type: 'textarea',
        source: 'compliance',
        maxLength: 1000,
      },
      {
        key: 'specialNote',
        label: '特别说明',
        type: 'textarea',
        source: 'compliance',
        maxLength: 1000,
      },
      {
        key: 'complianceOfficerId',
        label: '合规负责人 ID',
        type: 'text',
        source: 'compliance',
        maxLength: 64,
      },
      {
        key: 'complianceOfficerName',
        label: '合规负责人姓名',
        type: 'text',
        source: 'compliance',
        maxLength: 64,
      },
      {
        key: 'riskLevelBiz',
        label: '业务风险等级',
        type: 'select',
        dictCode: 'RISK_LEVEL_BIZ',
        source: 'compliance',
      },
      { key: 'requireDoubleReview', label: '需双人复核', type: 'switch', source: 'compliance' },
      {
        key: 'riskRatingModelVersion',
        label: '风险评级模型版本',
        type: 'text',
        source: 'compliance',
        maxLength: 32,
      },
    ],
  },

  // ========== 组 9：会计与报送 ==========
  {
    key: 'accounting',
    label: '会计与报送',
    description: '核算类别、报送类型、披露频率',
    fields: [
      {
        key: 'accountingCategoryCode',
        label: '会计核算类别',
        type: 'select',
        dictCode: 'ACCOUNTING_CATEGORY',
        source: 'compliance',
      },
      {
        key: 'glSlMappingRule',
        label: '总账子账映射规则',
        type: 'text',
        source: 'compliance',
        maxLength: 200,
      },
      { key: 'isOnBalanceSheet', label: '表内核算', type: 'switch', source: 'compliance' },
      {
        key: 'currencyAccountingMode',
        label: '币种记账方式',
        type: 'text',
        source: 'compliance',
        maxLength: 50,
      },
      {
        key: 'disclosureFrequency',
        label: '信息披露频率',
        type: 'select',
        dictCode: 'DISCLOSURE_FREQUENCY',
        source: 'compliance',
      },
      {
        key: 'regulatoryReportType',
        label: '监管报送类型',
        type: 'select',
        dictCode: 'REPORT_TYPE',
        source: 'compliance',
      },
    ],
  },

  // ========== 组 10：投资信息 ==========
  {
    key: 'investment',
    label: '投资信息',
    description: '投资方向、杠杆、结构复杂性',
    fields: [
      {
        key: 'investmentDirection',
        label: '投资方向',
        type: 'select',
        dictCode: 'INVESTMENT_DIRECTION',
        source: 'compliance',
      },
      {
        key: 'investmentScope',
        label: '投资范围',
        type: 'textarea',
        source: 'compliance',
        maxLength: 1000,
      },
      {
        key: 'investmentRatioLimit',
        label: '投资比例限制',
        type: 'text',
        source: 'compliance',
        maxLength: 200,
      },
      {
        key: 'assetLiquidity',
        label: '资产流动性',
        type: 'text',
        source: 'compliance',
        maxLength: 100,
      },
      {
        key: 'leverageInfo',
        label: '杠杆情况',
        type: 'select',
        dictCode: 'LEVERAGE_TYPE',
        source: 'compliance',
      },
      {
        key: 'structureComplexity',
        label: '结构复杂性',
        type: 'select',
        dictCode: 'STRUCTURE_COMPLEXITY',
        source: 'compliance',
      },
      {
        key: 'issuerCreditStatus',
        label: '发行人信用状况',
        type: 'text',
        source: 'compliance',
        maxLength: 200,
      },
      {
        key: 'peerPerformance',
        label: '同类产品过往业绩',
        type: 'textarea',
        source: 'compliance',
        maxLength: 1000,
      },
      {
        key: 'historicalVolatility',
        label: '历史波动程度',
        type: 'text',
        source: 'compliance',
        maxLength: 100,
      },
    ],
  },

  // ========== 组 11：结构性存款（仅 STRUCTURED_DEPOSIT）==========
  {
    key: 'structured',
    label: '结构性存款',
    description: '挂钩标的、期权结构、收益测算',
    fields: [
      {
        key: 'isStructured',
        label: '是否结构化',
        type: 'switch',
        source: 'deposit',
        productTypes: ['STRUCTURED_DEPOSIT'],
      },
      {
        key: 'structuredGuaranteeType',
        label: '保本属性',
        type: 'text',
        source: 'deposit',
        maxLength: 50,
        productTypes: ['STRUCTURED_DEPOSIT'],
      },
      {
        key: 'underlyingType',
        label: '挂钩标的类型',
        type: 'select',
        dictCode: 'UNDERLY_TYPE',
        source: 'deposit',
        productTypes: ['STRUCTURED_DEPOSIT'],
      },
      {
        key: 'underlyingCode',
        label: '挂钩标的代码',
        type: 'select',
        dictCode: 'UNDERLY_CODE',
        source: 'deposit',
        productTypes: ['STRUCTURED_DEPOSIT'],
      },
      {
        key: 'derivativeType',
        label: '衍生工具类型',
        type: 'select',
        dictCode: 'DERIVATIVE_TYPE',
        source: 'deposit',
        productTypes: ['STRUCTURED_DEPOSIT'],
      },
      {
        key: 'optionStructure',
        label: '期权结构',
        type: 'select',
        dictCode: 'OPTION_STRUCTURE',
        source: 'deposit',
        productTypes: ['STRUCTURED_DEPOSIT'],
      },
      {
        key: 'strikePrice',
        label: '行权价/触发价',
        type: 'text',
        source: 'deposit',
        maxLength: 32,
        productTypes: ['STRUCTURED_DEPOSIT'],
      },
      {
        key: 'profitStructureDesc',
        label: '收益结构描述',
        type: 'textarea',
        source: 'deposit',
        maxLength: 1000,
        productTypes: ['STRUCTURED_DEPOSIT'],
      },
      {
        key: 'guaranteedReturnRate',
        label: '保底收益率（%）',
        type: 'percent',
        precision: 4,
        source: 'deposit',
        productTypes: ['STRUCTURED_DEPOSIT'],
      },
      {
        key: 'maxReturnRate',
        label: '最高收益率（%）',
        type: 'percent',
        precision: 4,
        source: 'deposit',
        productTypes: ['STRUCTURED_DEPOSIT'],
      },
      {
        key: 'observationPeriod',
        label: '收益计算观察期',
        type: 'text',
        source: 'deposit',
        maxLength: 100,
        productTypes: ['STRUCTURED_DEPOSIT'],
      },
      {
        key: 'hasNonExecutableCondition',
        label: '设不可执行行权条件',
        type: 'switch',
        source: 'deposit',
        productTypes: ['STRUCTURED_DEPOSIT'],
      },
      {
        key: 'derivativeNotional',
        label: '衍生品名义本金（元）',
        type: 'amount',
        precision: 2,
        source: 'deposit',
        productTypes: ['STRUCTURED_DEPOSIT'],
      },
      {
        key: 'derivativeCounterparty',
        label: '交易对手方',
        type: 'text',
        source: 'deposit',
        maxLength: 200,
        productTypes: ['STRUCTURED_DEPOSIT'],
      },
      {
        key: 'hasKnockInOut',
        label: '含敲入敲出条款',
        type: 'switch',
        source: 'deposit',
        productTypes: ['STRUCTURED_DEPOSIT'],
      },
      {
        key: 'knockInOutConfig',
        label: '敲入敲出配置',
        type: 'textarea',
        source: 'deposit',
        maxLength: 1000,
        productTypes: ['STRUCTURED_DEPOSIT'],
      },
      {
        key: 'derivativeTradePurpose',
        label: '对客衍生品交易目的',
        type: 'text',
        source: 'deposit',
        maxLength: 100,
        productTypes: ['STRUCTURED_DEPOSIT'],
      },
    ],
  },

  // ========== 组 12：外汇（仅 currency != CNY）==========
  {
    key: 'fx',
    label: '外汇',
    description: '外汇存款账户类型',
    fields: [
      {
        key: 'fxAccountType',
        label: '账户类型',
        type: 'select',
        dictCode: 'FX_ACCOUNT_TYPE',
        source: 'deposit',
      },
    ],
  },

  // ========== 组 13：发行机构 ==========
  {
    key: 'issuer',
    label: '发行机构',
    description: '发行机构主体信息',
    fields: [
      {
        key: 'issuerCreditCode',
        label: '统一社会信用代码',
        type: 'text',
        source: 'issuer',
        maxLength: 32,
      },
      {
        key: 'issuerFinCode',
        label: '金融机构代码',
        type: 'text',
        source: 'issuer',
        maxLength: 32,
      },
      {
        key: 'issuerNameCn',
        label: '发行机构中文全称',
        type: 'text',
        source: 'issuer',
        maxLength: 200,
      },
      {
        key: 'issuerNameEn',
        label: '发行机构英文全称',
        type: 'text',
        source: 'issuer',
        maxLength: 200,
      },
      { key: 'issuerLeiCode', label: 'LEI 编码', type: 'text', source: 'issuer', maxLength: 32 },
      {
        key: 'issuerContactPhone',
        label: '联系电话',
        type: 'text',
        source: 'issuer',
        maxLength: 32,
      },
      { key: 'issuerWebUrl', label: '网页地址', type: 'text', source: 'issuer', maxLength: 200 },
      {
        key: 'issuerContactEmail',
        label: '联系邮箱',
        type: 'text',
        source: 'issuer',
        maxLength: 100,
      },
    ],
  },
]

/** 分组 key → 组元数据映射 */
export const GROUP_MAP: Record<FullGroupKey, FullGroupMeta> = FULL_FIELD_GROUPS.reduce(
  (acc, g) => {
    acc[g.key] = g
    return acc
  },
  {} as Record<FullGroupKey, FullGroupMeta>,
)

/** 全量扁平字段列表（用于搜索 / 模板配置） */
export const ALL_FIELDS: (FullFieldMeta & { group: FullGroupKey; groupLabel: string })[] =
  FULL_FIELD_GROUPS.flatMap((g) =>
    g.fields.map((f) => ({ ...f, group: g.key, groupLabel: g.label })),
  )

/** 按产品类型过滤字段（隐藏不适合当前类型的组/字段） */
export function filterFieldsByProductType(
  groups: FullGroupMeta[],
  productType: string,
  currencyCode?: string,
): FullGroupMeta[] {
  return groups
    .map((g) => {
      // fx 组仅非人民币显示
      if (g.key === 'fx' && (!currencyCode || currencyCode === 'CNY')) {
        return { ...g, fields: [] }
      }
      const filtered = g.fields.filter((f) => {
        if (!f.productTypes || f.productTypes.length === 0) return true
        return f.productTypes.includes(productType)
      })
      return { ...g, fields: filtered }
    })
    .filter((g) => g.fields.length > 0)
}

/** 按 source 分组字段 key（保存时按 setCode 拆分） */
export function groupKeysBySource(fieldKeys: string[]): Record<FullFieldSource, string[]> {
  const out: Record<FullFieldSource, string[]> = {
    biz: [],
    compliance: [],
    deposit: [],
    issuer: [],
  }
  const keyMap = new Map<string, FullFieldSource>()
  for (const f of ALL_FIELDS) keyMap.set(f.key, f.source)
  for (const k of fieldKeys) {
    const src = keyMap.get(k)
    if (src) out[src].push(k)
  }
  return out
}
