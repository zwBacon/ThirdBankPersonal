// ============================================================
// modules/product-center/api/index.ts · 产品中心模块 API 出口
// v2.0.0：新增 catalog / docTemplate / saleFile / file / disclosure / evaluation
//         删除 shelfLog（操作记录并入 audit）
// ============================================================

export {
  productApi,
  dashboardApi,
  templateApi,
  dictApi,
  paramApi,
  faqApi,
  rateApi,
  feeApi,
  issueApi,
  quotaApi,
  channelApi,
  shelfApi,
  lifecycleApi,
  expireApi,
  renewConfigApi,
  renewRecordApi,
  reminderApi,
  reminderLogApi,
  salesApi,
  profitApi,
  holdingApi,
  changeApi,
  versionApi,
  approvalFlowApi,
  approvalApi,
  auditApi,
} from './product-center'

export { catalogApi } from './catalog'
export { docTemplateApi } from './doc-template'
export { saleFileApi, fileApi } from './sale-file'
export { disclosureApi } from './disclosure'
export { evaluationApi } from './evaluation'

export type { RateChangeLog, QuotaChangeLog } from './product-center'
