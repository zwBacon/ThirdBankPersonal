// ============================================================
// reminder.ts · 到期提醒
// 来源：API_CONTRACT.md §3.16
// ============================================================

export interface ReminderRule {
  id: string
  ruleName: string
  productScope: string
  daysBefore: string
  targetType: string
  channels: string
  freqType: 'ONCE' | 'DAILY' | 'WEEKLY' | 'MONTHLY'
  contentTemplate: string
  enabledFlag: 'TRUE' | 'FALSE'
  lastSentAt: string | null
}

export interface ReminderLog {
  id: string
  ruleId: string
  ruleName: string
  channelCode: string
  sentCount: string
  successCount: string
  sendStatus: 'SUCCESS' | 'PARTIAL' | 'FAILED'
  sentAt: string
  failDetail: string
}

export interface ReminderRulePageQuery {
  pageNum?: string | number
  pageSize?: string | number
  keyword?: string
  targetType?: string
  enabledFlag?: string
}

export interface ReminderRuleSaveReq {
  ruleName: string
  productScope: string
  daysBefore: string
  targetType: string
  channels: string
  freqType: 'ONCE' | 'DAILY' | 'WEEKLY' | 'MONTHLY'
  contentTemplate: string
  enabledFlag: 'TRUE' | 'FALSE'
  version?: number
}

export interface ReminderLogPageQuery {
  pageNum?: string | number
  pageSize?: string | number
  ruleId?: string
  sendStatus?: string
}

export interface ReminderExecuteResp {
  logId: string
  sentCount: string
  successCount: string
  sendStatus: string
}

// TODO 联调时验证字段完整性
