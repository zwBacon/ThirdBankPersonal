// ============================================================
// disclosure.ts · 存续期信息披露台账
// 来源：specs/04_API_CONTRACT.md §15
// ============================================================

export type DisclosureType =
  | 'PERIODIC_REPORT'
  | 'MAJOR_ANNOUNCEMENT'
  | 'NAV_ANNOUNCE'
  | 'MATURE_ANNOUNCE'

export type DisclosureCompletionStatus = 'PENDING' | 'DONE' | 'LATE' | 'MISSED'

export interface Disclosure {
  id: string
  productId: string
  productName?: string
  disclosureType: DisclosureType
  disclosureTitle: string
  disclosurePeriod: string
  planDiscloseDate: string
  actualDiscloseDate?: string
  fileUrl?: string
  fileName?: string
  discloseChannel: string
  completionStatus: DisclosureCompletionStatus
  completionNote?: string
  version?: number
}

export interface DisclosurePageQuery {
  pageNum?: string | number
  pageSize?: string | number
  productId?: string
  disclosureType?: string
  completionStatus?: string
  planDateStart?: string
  planDateEnd?: string
}

export interface DisclosureSaveReq {
  productId: string
  disclosureType: string
  disclosureTitle: string
  disclosurePeriod?: string
  planDiscloseDate: string
  discloseChannel: string
}
