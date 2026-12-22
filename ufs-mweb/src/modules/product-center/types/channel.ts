// ============================================================
// channel.ts · 渠道管理
// 来源：API_CONTRACT.md §3.11
// 变更 v2.2.0：主从布局 + 统计接口 + 批量发布
// ============================================================

export interface Channel {
  id: string
  channelCode: string
  channelName: string
  channelType: 'ONLINE' | 'OFFLINE'
  channelIcon: string
  sortOrder: string
  enabledFlag: 'TRUE' | 'FALSE'
  createdAt: string
}

export interface ChannelPublish {
  id: string
  productId: string
  channelCode: string
  publishFlag: 'TRUE' | 'FALSE'
  displayTag: string
  pinnedFlag: 'TRUE' | 'FALSE'
  publishAt: string
}

export interface ChannelMatrix {
  channels: Channel[]
  rows: Array<{
    productId: string
    productName: string
    cells: Record<string, ChannelPublish>
  }>
}

export interface ChannelConfig {
  channelCode: string
  recommendSlots: string
  tagRules: string
  sortBy: string
}

export interface ChannelWhitelist {
  channelCode: string
  allowedFlag: 'TRUE' | 'FALSE'
  requireVipFlag: 'TRUE' | 'FALSE'
  regionLimit: string
}

export interface ChannelPageQuery {
  pageNum?: string | number
  pageSize?: string | number
  keyword?: string
  channelType?: string
  enabledFlag?: string
}

export interface ChannelSaveReq {
  channelCode: string
  channelName: string
  channelType: 'ONLINE' | 'OFFLINE'
  channelIcon?: string
  sortOrder?: string
  enabledFlag?: 'TRUE' | 'FALSE'
  version?: number
}

export interface ChannelPublishReq {
  productId: string
  channelCode: string
  publishFlag: 'TRUE' | 'FALSE'
  displayTag?: string
  pinnedFlag?: 'TRUE' | 'FALSE'
}

export interface ChannelConfigReq {
  channelCode: string
  recommendSlots: string
  tagRules: string
  sortBy: string
}

export interface ChannelWhitelistReq {
  channelCode: string
  allowedFlag: 'TRUE' | 'FALSE'
  requireVipFlag: 'TRUE' | 'FALSE'
  regionLimit: string
}

// ============================================================
// v2.2.0 新增：主从布局所需类型
// ============================================================

/** 产品渠道发布统计（用于左侧列表的 "38/50"） */
export interface ChannelStatistic {
  productId: string
  published: number
  total: number
}

/** 批量发布/取消发布请求 */
export interface ChannelPublishBatchReq {
  productId: string
  channelCodes: string[]
  publishFlag: 'TRUE' | 'FALSE'
  displayTag?: string
  pinnedFlag?: 'TRUE' | 'FALSE'
}
