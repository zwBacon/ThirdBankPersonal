// ============================================================
// modules/product-center/api/product-center.ts · 产品中心统一 API 出口
// 来源：API_CONTRACT v1.0.3 §3（27 模块 × 147 接口）
// 变更（v2.0.0）：
//   ① 文件从 src/api/ 迁移到 src/modules/product-center/api/
//   ② productApi 补 11 个新接口（合并自废弃的 api/product/product.ts）
//   ③ dictApi 补 usages（API_CONTRACT §4.7）
//   ④ import 路径改为 @/modules/product-center/types/* 与 @/types/api
// 变更 v2.1.0：quotaApi.adjust/occupy/release/confirm 入参变更；新增 freezeRecords
// 变更 v2.2.0：channelApi 补 3 个方法（statistics / publishedByProduct / publishBatch）
// ============================================================

import { createService } from '@/api/request'
import type { Result, PageResult, BatchResult, StatusCountResult } from '@/types/api'
import type {
  Product,
  ProductPageQuery,
  ProductFullDetail,
  ProductCreateReq,
  ProductUpdateReq,
  ProductSubmitReq,
  BatchShelfReq,
  AllowedActionsResp,
  BatchAllowedActionsResp,
  NextCodeResp,
  CheckApprovalReq,
  CheckApprovalResp,
  FeatureSets,
  FeatureSetsUpdateReq,
  ProductParams,
  ProductParam,
  ProductRateDetail,
  ProductFeeConfig,
  ProductIssue,
  IssueDetail,
  ComplianceCheckResp,
  Channel,
  ChannelPublish,
  ShelfTask,
  ShelfLog,
  ExpireRecord,
  ExpireSummary,
  ExpireCalendar,
  RenewConfig,
  RenewRecord,
  ReminderRule,
  ReminderLog,
  SalesStat,
  ProfitStat,
  CustomerHolding,
  ProductChange,
  ChangeDetail,
  ProductVersion,
  LifecycleNode,
  ApprovalFlow,
  ApprovalInstance,
  ApprovalTask,
  AuditLog,
  DashboardOverview,
  ProductTemplate,
  ProductFaq,
  ProductStatusCount,
  ParamVersion,
} from '@/modules/product-center/types'
import type {
  ChannelStatistic,
  ChannelPublishBatchReq,
} from '@/modules/product-center/types/channel'
import type {
  QuotaDetail,
  QuotaAlloc,
  QuotaAdjustReq,
  QuotaOccupyReq,
  QuotaReleaseReq,
  QuotaConfirmReq,
  QuotaBalanceResp,
  FreezeRecord,
} from '@/modules/product-center/types/quota'
import type { FeatureConfig, FieldValidation } from '@/modules/product-center/types/feature-config'
import type {
  DictItem,
  DictType,
  DictItemSaveReq,
  DictItemUsages,
} from '@/modules/product-center/types/dict'

const http = createService('/api/product-center')
const { get, post, put, deleteApi } = http

/* ==================== 3.2 产品管理（23 接口） ==================== */
export const productApi = {
  // #3~#14
  page: (params: ProductPageQuery) => get<PageResult<Product>>('/products/page', params),
  detail: (id: string) => get<Result<Product>>(`/products/${id}`),
  fullDetail: (id: string) => get<Result<ProductFullDetail>>(`/products/${id}/full-detail`),
  create: (data: ProductCreateReq) => post<Result<{ id: string }>>('/products', data),
  /** 草稿箱分页（仅 DRAFT）：新建页「选用草稿」、台账 / 看板草稿视图共用 */
  draftPage: (params: ProductPageQuery) =>
    get<PageResult<Product>>('/products/drafts/page', params),
  /** 新建草稿：只要求基础与分类信息，其余模块按已填内容校验；草稿立即占用产品编码 */
  createDraft: (data: ProductCreateReq) =>
    post<Result<{ id: string }>>('/products/drafts', data),
  /** 续编草稿（仅 DRAFT 可编辑，产品编码保持不变） */
  updateDraft: (id: string, data: ProductCreateReq) =>
    put<Result<boolean>>(`/products/drafts/${id}`, data),
  /** 删除草稿（复用产品级联删除） */
  removeDraft: (id: string) => deleteApi<Result<boolean>>(`/products/drafts/${id}`),
  update: (id: string, data: ProductUpdateReq) => put<Result<boolean>>(`/products/${id}`, data),
  remove: (id: string) => deleteApi<Result<boolean>>(`/products/${id}`),
  copy: (id: string, data: { productCode: string; productName: string; copyScope: string }) =>
    post<Result<{ id: string }>>(`/products/${id}/copy`, data),
  saveAsTemplate: (
    id: string,
    data: { templateCode: string; templateName: string; description?: string; tags?: string },
  ) => post<Result<{ id: string }>>(`/products/${id}/save-as-template`, data),
  batchShelf: (data: BatchShelfReq) => post<Result<BatchResult>>('/products/batch-shelf', data),
  batchDelete: (data: { productIds: string[] }) =>
    post<Result<BatchResult>>('/products/batch-delete', data),
  export: (data: Record<string, string | number | undefined>) =>
    post<Result<{ fileUrl: string; fileName: string; fileSize: string }>>('/products/export', data),
  statusCount: (params?: Partial<ProductPageQuery>) =>
    get<Result<ProductStatusCount>>('/products/status-count', params),

  // #15 feature-config
  featureConfig: (productType: string) =>
    get<Result<FeatureConfig>>('/products/feature-config', { productType }),
  // #16 submit
  submit: (id: string, data: ProductSubmitReq) =>
    post<Result<{ instanceId: string; instanceCode: string }>>(`/products/${id}/submit`, data),
  /** 保存并按正式提交口径全量校验后发起审批（新建产品页「提交审批」） */
  submitApproval: (id: string, data: { flowId?: string; product: ProductCreateReq }) =>
    post<Result<{ instanceId: string; instanceCode: string }>>(
      `/products/${id}/submit-approval`,
      data,
    ),
  // #17 getFeatureSets
  getFeatureSets: (id: string) => get<Result<FeatureSets>>(`/products/${id}/feature-sets`),
  // #18 updateFeatureSets
  updateFeatureSets: (id: string, data: FeatureSetsUpdateReq) =>
    put<Result<boolean>>(`/products/${id}/feature-sets`, data),
  // 产品信息补充页（M1~M7）
  getInfo: (id: string) => get<Result<Record<string, unknown>>>(`/products/${id}/info`),
  saveInfo: (id: string, data: Record<string, unknown>) =>
    put<Result<void>>(`/products/${id}/info`, data),
  // #19 activate
  activate: (id: string, data: { activeFlag: 'TRUE' | 'FALSE' }) =>
    post<Result<boolean>>(`/products/${id}/activate`, data),
  // #20 field-validations
  fieldValidations: (productType: string) =>
    get<Result<FieldValidation[]>>('/products/field-validations', { productType }),
  // #21 check-approval
  checkApproval: (id: string, data: CheckApprovalReq) =>
    post<Result<CheckApprovalResp>>(`/products/${id}/check-approval`, data),
  // #22 allowed-actions
  allowedActions: (id: string) =>
    get<Result<AllowedActionsResp>>(`/products/${id}/allowed-actions`),
  // #23 batch-allowed-actions
  batchAllowedActions: (ids: string[]) =>
    post<Result<BatchAllowedActionsResp[]>>('/products/batch-allowed-actions', { ids }),
  // #24 next-code
  nextCode: (productType: string, reserve: boolean = false) =>
    get<Result<NextCodeResp>>('/products/next-code', { productType, reserve }),
  // #25 export-template
  exportTemplate: (productType: string) =>
    get<Result<{ columns: Array<{ fieldCode: string; fieldLabel: string; order: number }> }>>(
      '/products/export-template',
      { productType },
    ),
}

/* ==================== 3.3 产品看板 ==================== */
export const dashboardApi = {
  overview: (params?: {
    trendMonths?: string
    expireTopN?: string
    activityTopN?: string
    salesTopN?: string
  }) => get<Result<DashboardOverview>>('/dashboard/overview', params),
  /** 可售产品视图/货架（v2.0.0） */
  shelfView: (params: import('@/modules/product-center/types/dashboard').AvailableProductQuery) =>
    get<
      import('@/types/api').PageResult<
        import('@/modules/product-center/types/dashboard').AvailableProduct
      >
    >('/dashboard/shelf-view', params),
}

/* ==================== 3.4 产品模板 ==================== */
export const templateApi = {
  page: (params: {
    pageNum?: number | string
    pageSize?: number | string
    keyword?: string
    productType?: string
    status?: string
    deleteFlag?: string
  }) => get<PageResult<ProductTemplate>>('/templates/page', params),
  detail: (id: string) => get<Result<ProductTemplate>>(`/templates/${id}`),
  create: (data: Partial<ProductTemplate>) => post<Result<{ id: string }>>('/templates', data),
  update: (id: string, data: Partial<ProductTemplate>) =>
    put<Result<boolean>>(`/templates/${id}`, data),
  remove: (id: string) => deleteApi<Result<boolean>>(`/templates/${id}`),
  instantiate: (id: string, data: { productCode: string; productName: string }) =>
    post<Result<{ id: string }>>(`/templates/${id}/instantiate`, data),
}

/* ==================== 3.5 字典管理（7 接口） ==================== */
export const dictApi = {
  // #33
  getByType: (typeCode: string, parentCode?: string) =>
    get<Result<DictItem[]>>(`/dicts/${typeCode}`, parentCode ? { parentCode } : undefined),
  // #34
  typesPage: (params: {
    pageNum?: string | number
    pageSize?: string | number
    keyword?: string
  }) => get<PageResult<DictType>>('/dicts/types/page', params),
  // #35
  itemsPage: (
    typeCode: string,
    params: { pageNum?: string | number; pageSize?: string | number; keyword?: string },
  ) => get<PageResult<DictItem>>(`/dicts/${typeCode}/items/page`, params),
  // #36
  createItem: (data: DictItemSaveReq) => post<Result<{ id: string }>>('/dicts/items', data),
  // #37
  updateItem: (id: string, data: DictItemSaveReq) =>
    put<Result<boolean>>(`/dicts/items/${id}`, data),
  // #38
  deleteItem: (id: string) => deleteApi<Result<boolean>>(`/dicts/items/${id}`),
  // #39 usages
  usages: (id: string) => get<Result<DictItemUsages>>(`/dicts/items/${id}/usages`),
}

/* ==================== 3.6 产品参数 ==================== */
export const paramApi = {
  getByProduct: (productId: string) => get<Result<ProductParams>>(`/product-params/${productId}`),
  save: (data: { productId: string; params: ProductParam[] }) =>
    post<Result<boolean>>('/product-params', data),
  // v2.0.0 版本快照
  versions: (productId: string) =>
    get<Result<ParamVersion[]>>(`/product-params/${productId}/versions`),
  versionDetail: (versionId: string) =>
    get<Result<ProductParams>>(`/product-params/versions/${versionId}`),
  publishVersion: (productId: string) =>
    post<Result<{ versionId: string }>>(`/product-params/${productId}/publish`),
  rollback: (productId: string, data: { targetVersionId: string }) =>
    post<Result<{ newVersionId: string }>>(`/product-params/${productId}/rollback`, data),
}

/* ==================== 3.6 产品 FAQ ==================== */
export const faqApi = {
  getByProduct: (productId: string) => get<Result<ProductFaq[]>>(`/product-faqs/${productId}`),
  create: (data: { productId: string; question: string; answer: string; sortOrder: string }) =>
    post<Result<{ id: string }>>('/product-faqs', data),
  update: (id: string, data: Partial<ProductFaq>) =>
    put<Result<boolean>>(`/product-faqs/${id}`, data),
  remove: (id: string) => deleteApi<Result<boolean>>(`/product-faqs/${id}`),
}

/* ==================== 3.7 利率定价 ==================== */
export const rateApi = {
  getByProduct: (productId: string) =>
    get<Result<ProductRateDetail>>(`/product-rates/${productId}`),
  save: (data: {
    productId: string
    rateType: string
    baseRate: string
    floatBase?: string
    floatValue?: string
    interestCalcMode: string
    interestBaseDays: string
    assetYieldRate?: string
    tiers?: unknown[]
    strategies?: unknown[]
  }) => post<Result<boolean>>('/product-rates', data),
  simulate: (
    productId: string,
    data: {
      amount: string
      termKey: string
      amountKey: string
      customerType: string
      channelCode: string
    },
  ) => post<Result<Record<string, string>>>(`/product-rates/${productId}/simulate`, data),
  changeLogs: (productId: string) =>
    get<Result<RateChangeLog[]>>(`/rate-change-logs/product/${productId}`),
}

export interface RateChangeLog {
  id: string
  productId: string
  changeType: string
  changeField: string
  changeDesc: string
  oldValue: string
  newValue: string
  approvalStatus: string
  createdBy: string
  createdAt: string
}

/* ==================== 3.8 费用配置 ==================== */
export const feeApi = {
  getByProduct: (productId: string) => get<Result<ProductFeeConfig>>(`/product-fees/${productId}`),
  save: (data: {
    productId: string
    items: unknown[]
    waivers: unknown[]
    cap: Record<string, string> | null
  }) => post<Result<boolean>>('/product-fees', data),
  removeByProduct: (productId: string) => deleteApi<Result<boolean>>(`/product-fees/${productId}`),
  simulate: (
    productId: string,
    data: { scene: string; amount: string; isVip: string; isNewCustomer: string },
  ) => post<Result<Record<string, unknown>>>(`/product-fees/${productId}/simulate`, data),
  changeLogs: (productId: string) =>
    get<Result<RateChangeLog[]>>(`/fee-change-logs/product/${productId}`),
}

/* ==================== 3.9 发行管理 ==================== */
export const issueApi = {
  page: (params: {
    pageNum?: string | number
    pageSize?: string | number
    issueName?: string
    productId?: string
    issueStatus?: string
  }) => get<PageResult<ProductIssue>>('/product-issues/page', params),
  detail: (id: string) => get<Result<IssueDetail>>(`/product-issues/${id}`),
  create: (data: Partial<ProductIssue> & { channelCodes?: string[] }) =>
    post<Result<{ id: string }>>('/product-issues', data),
  update: (id: string, data: Partial<ProductIssue> & { channelCodes?: string[] }) =>
    put<Result<boolean>>(`/product-issues/${id}`, data),
  remove: (id: string) => deleteApi<Result<boolean>>(`/product-issues/${id}`),
  start: (id: string) => post<Result<boolean>>(`/product-issues/${id}/start`),
  cancel: (id: string, data: { cancelReason: string }) =>
    post<Result<boolean>>(`/product-issues/${id}/cancel`, data),
  complianceCheck: (id: string) =>
    post<Result<ComplianceCheckResp>>(`/product-issues/${id}/compliance-check`),
  statusCount: (params?: { issueStatus?: string }) =>
    get<Result<StatusCountResult>>('/product-issues/status-count', params),
}

/* ==================== 3.10 额度管理 ==================== */
export const quotaApi = {
  detail: (id: string) => get<Result<QuotaDetail>>(`/product-quotas/${id}`),
  listByIssue: (issueId: string) => get<Result<QuotaDetail[]>>(`/product-quotas/issue/${issueId}`),
  create: (data: {
    issueId: string
    productId: string
    totalAmount: string
    warnThreshold: string
    allocs: QuotaAlloc[]
  }) => post<Result<{ id: string }>>('/product-quotas', data),
  update: (id: string, data: Partial<{ totalAmount: string; warnThreshold: string }>) =>
    put<Result<boolean>>(`/product-quotas/${id}`, data),
  updateAllocs: (id: string, data: { allocs: QuotaAlloc[] }) =>
    put<Result<boolean>>(`/product-quotas/${id}/allocs`, data),
  // v2.1.0 四个操作统一返回最新余额
  adjust: (id: string, data: QuotaAdjustReq) =>
    post<Result<QuotaBalanceResp>>(`/product-quotas/${id}/adjust`, data),
  occupy: (id: string, data: QuotaOccupyReq) =>
    post<Result<QuotaBalanceResp>>(`/product-quotas/${id}/occupy`, data),
  release: (id: string, data: QuotaReleaseReq) =>
    post<Result<QuotaBalanceResp>>(`/product-quotas/${id}/release`, data),
  confirm: (id: string, data: QuotaConfirmReq) =>
    post<Result<QuotaBalanceResp>>(`/product-quotas/${id}/confirm`, data),
  // v2.1.0 新增：冻结记录列表（仅返回 status != CLOSED）
  freezeRecords: (quotaId: string) =>
    get<Result<FreezeRecord[]>>(`/product-quotas/${quotaId}/freeze-records`),
  changeLogsByQuota: (quotaId: string) =>
    get<Result<QuotaChangeLog[]>>(`/quota-change-logs/quota/${quotaId}`),
  changeLogsByIssue: (issueId: string) =>
    get<Result<QuotaChangeLog[]>>(`/quota-change-logs/issue/${issueId}`),
}

export interface QuotaChangeLog {
  id: string
  issueId: string
  quotaId: string
  allocId: string
  changeDesc: string
  oldTotal: string
  newTotal: string
  changeAmount: string
  approvalStatus: string
  createdBy: string
  createdAt: string
}

/* ==================== 3.11 渠道管理 ==================== */
export const channelApi = {
  page: (params: {
    pageNum?: string | number
    pageSize?: string | number
    keyword?: string
    channelType?: string
    enabledFlag?: string
  }) => get<PageResult<Channel>>('/channels/page', params),
  create: (data: Partial<Channel>) => post<Result<{ id: string }>>('/channels', data),
  update: (id: string, data: Partial<Channel>) => put<Result<boolean>>(`/channels/${id}`, data),
  remove: (id: string) => deleteApi<Result<boolean>>(`/channels/${id}`),
  publish: (data: {
    productId: string
    channelCode: string
    publishFlag: string
    displayTag: string
    pinnedFlag: string
  }) => post<Result<boolean>>('/channels/publish', data),
  publishedList: (channelCode: string) =>
    get<Result<ChannelPublish[]>>(`/channels/publish/${channelCode}`),
  publishMatrix: (params: { productIds: string }) =>
    get<
      Result<{
        channels: Channel[]
        rows: Array<{
          productId: string
          productName: string
          cells: Record<string, ChannelPublish>
        }>
      }>
    >('/channels/publish/matrix', params),
  publishOverview: (params?: { productIds?: string }) =>
    get<Result<Record<string, string>>>(`/channels/publish/overview`, params),
  saveConfig: (data: {
    channelCode: string
    recommendSlots: string
    tagRules: string
    sortBy: string
  }) => post<Result<boolean>>('/channels/config', data),
  getConfig: (channelCode: string) =>
    get<
      Result<{
        channelCode: string
        recommendSlots: string
        tagRules: string
        sortBy: string
      }>
    >(`/channels/config/${channelCode}`),
  saveWhitelist: (data: {
    channelCode: string
    allowedFlag: string
    requireVipFlag: string
    regionLimit: string
  }) => post<Result<boolean>>('/channels/whitelist', data),
  getWhitelist: (channelCode: string) =>
    get<
      Result<{
        channelCode: string
        allowedFlag: string
        requireVipFlag: string
        regionLimit: string
      }>
    >(`/channels/whitelist/${channelCode}`),

  // ============ v2.2.0 主从布局新增 ============
  /**
   * 批量查询产品的渠道发布统计（左侧列表的 "38/50"）
   * GET /channels/statistics?productIds=p1,p2,p3
   */
  statistics: (productIds: string[]) =>
    get<Result<ChannelStatistic[]>>('/channels/statistics', {
      productIds: productIds.join(','),
    }),

  /**
   * 单个产品的发布详情（右侧面板用，比 publishMatrix 更轻量）
   * GET /channels/publish/product/{productId}
   */
  publishedByProduct: (productId: string) =>
    get<Result<ChannelPublish[]>>(`/channels/publish/product/${productId}`),

  /**
   * 批量发布/取消发布（对应右侧组的"全选/清空"）
   * POST /channels/publish/batch
   */
  publishBatch: (data: ChannelPublishBatchReq) =>
    post<Result<boolean>>('/channels/publish/batch', data),
}

/* ==================== 3.12 上下架管理 ==================== */
export const shelfApi = {
  page: (params: {
    pageNum?: string | number
    pageSize?: string | number
    productId?: string
    actionType?: string
    executeStatus?: string
  }) => get<PageResult<ShelfTask>>('/product-shelves/page', params),
  create: (data: {
    productId: string
    actionType: string
    unshelfReason?: string
    channels: string
    effectiveDate: string
    needApproval: string
  }) => post<Result<{ id: string }>>('/product-shelves', data),
  execute: (id: string, data?: { ipAddress?: string }) =>
    post<Result<boolean>>(`/product-shelves/${id}/execute`, data),
  remove: (id: string) => deleteApi<Result<boolean>>(`/product-shelves/${id}`),
  batchExecute: (data: { ids: string[]; ipAddress?: string }) =>
    post<Result<BatchResult>>('/product-shelves/batch-execute', data),
  statusCount: (params?: { executeStatus?: string }) =>
    get<Result<StatusCountResult>>('/product-shelves/status-count', params),
}

/* ==================== 3.13 生命周期（只读时间线） ==================== */
export const lifecycleApi = {
  getByProduct: (productId: string) =>
    get<Result<LifecycleNode[]>>(`/product-lifecycles/${productId}`),
  create: (data: Partial<LifecycleNode>) => post<Result<boolean>>('/product-lifecycles', data),
}

/* ==================== 3.14 到期管理 ==================== */
export const expireApi = {
  page: (params: {
    pageNum?: string | number
    pageSize?: string | number
    productId?: string
    expireLevel?: string
    handledFlag?: string
    expireDateStart?: string
    expireDateEnd?: string
    keyword?: string
  }) => get<PageResult<ExpireRecord>>('/product-expire-records/page', params),
  summary: (params?: { productId?: string }) =>
    get<Result<ExpireSummary>>('/product-expire-records/summary', params),
  calendar: (params: { year: string; month: string; productId?: string }) =>
    get<Result<ExpireCalendar>>('/product-expire-records/calendar', params),
  generate: (data: { daysAhead: string }) =>
    post<Result<{ count: string }>>('/product-expire-records/generate', data),
  handle: (id: string) => post<Result<boolean>>(`/product-expire-records/${id}/handle`),
  remove: (id: string) => deleteApi<Result<boolean>>(`/product-expire-records/${id}`),
  remind: (id: string, data: { channels: string; contentTemplate?: string }) =>
    post<Result<{ sentCount: string; successCount: string }>>(
      `/product-expire-records/${id}/remind`,
      data,
    ),
  renew: (id: string, data: { renewType: string; renewAmount: string; renewRate?: string }) =>
    post<Result<{ id: string }>>(`/product-expire-records/${id}/renew`, data),
}

/* ==================== 3.15 自动转存 ==================== */
export const renewConfigApi = {
  getByProduct: (productId: string) =>
    get<Result<RenewConfig>>(`/product-renew-configs/product/${productId}`),
  save: (data: {
    productId: string
    autoRenewFlag: string
    renewTermValue: string
    renewTermUnit: string
    renewRateType: string
    renewCustomRate?: string
    notifyBeforeDays: string
    enabledFlag: string
  }) => post<Result<boolean>>('/product-renew-configs', data),
  removeByProduct: (productId: string) =>
    deleteApi<Result<boolean>>(`/product-renew-configs/product/${productId}`),
}

/* ==================== 3.15 续作记录 ==================== */
export const renewRecordApi = {
  page: (params: {
    pageNum?: string | number
    pageSize?: string | number
    productId?: string
    renewStatus?: string
    renewType?: string
    renewDate?: string
  }) => get<PageResult<RenewRecord>>('/product-renew-records/page', params),
  execute: (data: {
    holdingId: string
    renewAmount: string
    renewRate: string
    renewType: string
    renewDate: string
  }) => post<Result<{ id: string }>>('/product-renew-records/execute', data),
  cancel: (id: string) => post<Result<boolean>>(`/product-renew-records/${id}/cancel`),
}

/* ==================== 3.16 提醒规则 ==================== */
export const reminderApi = {
  page: (params: {
    pageNum?: string | number
    pageSize?: string | number
    keyword?: string
    targetType?: string
    enabledFlag?: string
  }) => get<PageResult<ReminderRule>>('/product-reminder-rules/page', params),
  create: (data: Partial<ReminderRule>) =>
    post<Result<{ id: string }>>('/product-reminder-rules', data),
  update: (id: string, data: Partial<ReminderRule>) =>
    put<Result<boolean>>(`/product-reminder-rules/${id}`, data),
  remove: (id: string) => deleteApi<Result<boolean>>(`/product-reminder-rules/${id}`),
  testSend: (id: string, data: { channelCode: string; testMobile: string }) =>
    post<Result<{ message: string }>>(`/product-reminder-rules/${id}/test-send`, data),
  execute: (id: string, data: { channelCode: string }) =>
    post<
      Result<{
        logId: string
        sentCount: string
        successCount: string
        sendStatus: string
      }>
    >(`/product-reminder-rules/${id}/execute`, data),
}

/* ==================== 3.16 提醒记录 ==================== */
export const reminderLogApi = {
  page: (params: {
    pageNum?: string | number
    pageSize?: string | number
    ruleId?: string
    sendStatus?: string
  }) => get<PageResult<ReminderLog>>('/product-reminder-logs/page', params),
}

/* ==================== 3.17 销售统计 ==================== */
export const salesApi = {
  page: (params: {
    pageNum?: string | number
    pageSize?: string | number
    statDate?: string
    productId?: string
    channelCode?: string
  }) => get<PageResult<SalesStat>>('/sales-stats/page', params),
  summary: (params?: { timeRange?: string }) =>
    get<Result<Record<string, string>>>('/sales-stats/summary', params),
  dashboard: (params?: { timeRange?: string }) =>
    get<Result<Record<string, unknown>>>('/sales-stats/dashboard', params),
}

/* ==================== 3.17 收益统计 ==================== */
export const profitApi = {
  page: (params: {
    pageNum?: string | number
    pageSize?: string | number
    statDate?: string
    productId?: string
  }) => get<PageResult<ProfitStat>>('/profit-stats/page', params),
  dashboard: (params?: { timeRange?: string }) =>
    get<Result<Record<string, unknown>>>('/profit-stats/dashboard', params),
}

/* ==================== 3.17 客户持有 ==================== */
export const holdingApi = {
  page: (params: {
    pageNum?: string | number
    pageSize?: string | number
    customerId?: string
    productId?: string
    holdingStatus?: string
    expireDateStart?: string
    expireDateEnd?: string
  }) => get<PageResult<CustomerHolding>>('/customer-holdings/page', params),
  dashboard: (params?: { productId?: string }) =>
    get<Result<Record<string, unknown>>>('/customer-holdings/dashboard', params),
}

/* ==================== 3.18 产品变更 ==================== */
export const changeApi = {
  page: (params: {
    pageNum?: string | number
    pageSize?: string | number
    status?: string
    changeType?: string
  }) => get<PageResult<ProductChange>>('/product-changes/page', params),
  detail: (id: string) => get<Result<ChangeDetail>>(`/product-changes/${id}`),
  create: (data: Partial<ProductChange>) => post<Result<{ id: string }>>('/product-changes', data),
  update: (id: string, data: Partial<ProductChange>) =>
    put<Result<boolean>>(`/product-changes/${id}`, data),
  remove: (id: string) => deleteApi<Result<boolean>>(`/product-changes/${id}`),
  submit: (id: string, data: { flowId: string }) =>
    post<Result<{ instanceId: string; instanceCode: string }>>(
      `/product-changes/${id}/submit`,
      data,
    ),
  apply: (id: string) => post<Result<{ id: string }>>(`/product-changes/${id}/apply`),
  statusCount: (params?: { status?: string }) =>
    get<Result<StatusCountResult>>('/product-changes/status-count', params),
}

/* ==================== 3.18 产品版本 ==================== */
export const versionApi = {
  listByProduct: (productId: string) =>
    get<Result<ProductVersion[]>>(`/product-versions/product/${productId}`),
  compare: (id: string, params?: { baseVersionId?: string }) =>
    get<Result<Record<string, unknown>>>(`/product-versions/${id}/compare`, params),
}

/* ==================== 3.19 审批流模板 ==================== */
export const approvalFlowApi = {
  page: (params: {
    pageNum?: string | number
    pageSize?: string | number
    keyword?: string
    bizType?: string
    status?: string
  }) => get<PageResult<ApprovalFlow>>('/approval-flows/page', params),  detail: (id: string) => get<Result<ApprovalFlow>>(`/approval-flows/${id}`),
  enabled: (bizType: string) =>
    get<Result<ApprovalFlow | null>>('/approval-flows/enabled', { bizType }),
  create: (data: Partial<ApprovalFlow>) => post<Result<{ id: string }>>('/approval-flows', data),
  update: (id: string, data: Partial<ApprovalFlow>) =>
    put<Result<boolean>>(`/approval-flows/${id}`, data),
  toggle: (id: string, status: 'ACTIVE' | 'DISABLED') =>
    put<Result<boolean>>(`/approval-flows/${id}/status?status=${status}`),
  remove: (id: string) => deleteApi<Result<boolean>>(`/approval-flows/${id}`),
}

/* ==================== 3.19 审批管理 ==================== */
export const approvalApi = {
  instancesPage: (params: {
    pageNum?: string | number
    pageSize?: string | number
    status?: string
    bizType?: string
  }) => get<PageResult<ApprovalInstance>>('/approvals/instances/page', params),
  instanceDetail: (id: string) =>
    get<Result<{ instance: ApprovalInstance; tasks: ApprovalTask[] }>>(
      `/approvals/instances/${id}`,
    ),
  withdraw: (id: string) => post<Result<boolean>>(`/approvals/instances/${id}/withdraw`),
  todoTasks: (params: {
    pageNum?: string | number
    pageSize?: string | number
    bizType?: string
    lifecycleStage?: string
    productCatalogId?: string
    urgency?: string
  }) => get<PageResult<ApprovalTask>>('/approvals/tasks/todo', params),
  /** 已办 / 审批历史（v2.0.0） */
  history: (params: {
    pageNum?: string | number
    pageSize?: string | number
    bizType?: string
    result?: string
    startDate?: string
    endDate?: string
  }) => get<PageResult<ApprovalTask>>('/approvals/history/page', params),
  handleTask: (data: {
    taskId: string
    action: string
    approverId?: string
    approverName?: string
    approverRole?: string
    commentText?: string
  }) => post<Result<boolean>>('/approvals/tasks/handle', data),
  submit: (data: {
    bizType: string
    bizId: string
    flowId: string
    extraData?: Record<string, string>
  }) => post<Result<{ instanceId: string; instanceCode: string }>>('/approvals/submit', data),
}

/* ==================== 3.20 审计日志 ==================== */
export const auditApi = {
  page: (params: {
    pageNum?: string | number
    pageSize?: string | number
    operationType?: string
    resultFlag?: string
    keyword?: string
  }) => get<PageResult<AuditLog>>('/audit-logs/page', params),
  detail: (id: string) => get<Result<AuditLog>>(`/audit-logs/${id}`),
  typeCount: (params?: { operationType?: string }) =>
    get<Result<StatusCountResult>>('/audit-logs/type-count', params),
}
