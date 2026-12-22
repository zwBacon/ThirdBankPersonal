// ============================================================
// dict.ts · 字典类型
// 来源：DATABASE_SPEC.md §7 + API_CONTRACT.md §3.5
// ============================================================

/**
 * 字典项
 * - extra 为自动 JSON.parse 后的对象；解析失败为 null
 * - 级联通过 parentCode 字段（不使用 extra.cascadeParentCode）
 */
export interface DictItem {
  code: string
  label: string
  value: string
  extra: Record<string, unknown> | null
  parentCode?: string
  groupCode?: string
  /** 分组标题：由 /v2/dicts/batch 下发，替代前端 GROUP_LABEL 映射 */
  groupLabel?: string
  /** 颜色主题：来自 item_extra.theme，缺省 'default' */
  theme?: string
  sortOrder?: string
  enabledFlag?: 'TRUE' | 'FALSE'
}

/**
 * 字典类型（分类管理）
 */
export interface DictType {
  id: string
  typeCode: string
  typeName: string
  description: string
  category: 'SYSTEM' | 'BUSINESS'
  isSystem: 'TRUE' | 'FALSE'
  enabledFlag: 'TRUE' | 'FALSE'
  sortOrder: string
  itemCount?: string
  createdAt: string
}

/**
 * 字典项保存请求（新增/修改）
 */
export interface DictItemSaveReq {
  id?: string
  typeCode: string
  itemCode: string
  itemLabel: string
  itemValue: string
  itemExtra?: string
  parentCode?: string
  groupCode?: string
  sortOrder?: string
  enabledFlag?: 'TRUE' | 'FALSE'
  version?: number
}

/**
 * 字典项使用情况（删除前提示）
 */
export interface DictItemUsages {
  count: string
  samples: Array<{ productCode: string; productName: string }>
}

// item_extra 6 个 key 契约：
// color / icon / unit / precision / maxLength / tooltip

// TODO 联调时验证字段完整性
