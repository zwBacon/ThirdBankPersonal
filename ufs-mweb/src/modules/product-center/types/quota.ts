// ============================================================
// quota.ts · 额度管理
// 来源：API_CONTRACT.md §3.10
// 变更 v2.1.0：冻结改为"逐笔冻结记录"；四操作统一返回最新余额；新增 freeze-records 接口
// ============================================================

export interface Quota {
  id: string
  issueId: string
  productId: string
  totalAmount: string
  soldAmount: string
  frozenAmount: string
  warnThreshold: string
}

// ============================================================
// v2.1.0 新增：冻结记录
// ============================================================
export type FreezeRecordStatus = 'FROZEN' | 'PARTIAL' | 'CLOSED'

export interface FreezeRecord {
  id: string
  /** 业务单号（幂等键，前端由后端返回，不可修改） */
  bizNo: string
  /** 冻结金额（string） */
  freezeAmount: string
  /** 已确认金额（string） */
  confirmedAmount: string
  /** 已释放金额（string） */
  releasedAmount: string
  /** 剩余可操作金额 = freezeAmount - confirmedAmount - releasedAmount（string，前端直接展示） */
  remainingAmount: string
  status: FreezeRecordStatus
  /** 冻结原因（可选，可能为空字符串） */
  reason: string
  createdAt: string
}

// ============================================================
// v2.1.0 新增：四个操作的请求体
// ============================================================
export type AdjustReasonType = 'MARKETING' | 'RISK' | 'REGULATORY' | 'OTHER'

export interface QuotaAdjustReq {
  /** 调整金额，正数=上调，负数=下调（string） */
  adjustAmount: string
  /** 原因类型 */
  reasonType: AdjustReasonType
  /** 原因（5~200 字，必填） */
  reason: string
  /** 前端生成的幂等号（UUID） */
  requestNo: string
}

export interface QuotaOccupyReq {
  /** 冻结金额（string，正数） */
  amount: string
  /** 业务单号，前端生成或由调用方传入（幂等键，必填） */
  bizNo: string
  /** 分配 ID（可选） */
  allocId?: string
  /** 冻结原因（可选） */
  reason?: string
}

export interface QuotaReleaseReq {
  /** 释放金额（string，必须 ≤ 该冻结记录的 remainingAmount） */
  amount: string
  /** 业务单号（必填，指向某条冻结记录） */
  bizNo: string
  /** 分配 ID（可选） */
  allocId?: string
  /** 释放原因（必填） */
  reason: string
}

export interface QuotaConfirmReq {
  /** 确认占用金额（string，必须 ≤ 该冻结记录的 remainingAmount） */
  amount: string
  /** 业务单号（必填） */
  bizNo: string
  /** 销售单号（可选） */
  saleOrderNo?: string
  /** 备注（可选） */
  reason?: string
}

// ============================================================
// v2.1.0 新增：四个操作的统一响应（最新余额）
// ============================================================
export interface QuotaBalanceResp {
  quotaId: string
  /** 最新总额度（string） */
  totalAmount: string
  /** 最新已售金额（string） */
  soldAmount: string
  /** 最新冻结总额（string，即所有未关闭冻结记录的 remainingAmount 之和） */
  frozenAmount: string
  /** 最新剩余可用（string） */
  remainingAmount: string
}
export interface QuotaAlloc {
  id: string
  issueId: string
  quotaId: string
  allocType: 'CHANNEL' | 'BRANCH'
  allocTargetCode: string
  allocTargetName: string
  totalAmount: string
  soldAmount: string
  frozenAmount: string
}

export interface QuotaDetail {
  quota: Quota
  allocs: QuotaAlloc[]
  remainingAmount: string
  warning: 'TRUE' | 'FALSE'
}

export interface QuotaSaveReq {
  issueId: string
  productId: string
  totalAmount: string
  warnThreshold: string
  allocs: QuotaAlloc[]
  version?: number
}

export interface QuotaUpdateReq {
  totalAmount?: string
  warnThreshold?: string
  version: number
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

// TODO 联调时验证字段完整性
