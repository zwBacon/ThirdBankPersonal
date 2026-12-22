// ============================================================
// catalog.ts · 产品目录（全行统一分类树）
// 来源：specs/04_API_CONTRACT.md §4
// v2.1：新增映射字段 + 派生字段（mappingComplete / productCount / hasChildren）
// ============================================================

export interface Catalog {
  id: string
  catalogCode: string
  catalogName: string
  parentId: string
  sortOrder: string
  level: number
  leafFlag: 'TRUE' | 'FALSE'
  businessLine: string
  enabledFlag: 'TRUE' | 'FALSE'
  version?: number

  /* ==================== 映射字段（v2.1 新增） ==================== */
  /** 映射产品类型；映射至 PRODUCT_TYPE 字典 */
  productTypeMapping?: string
  /** 映射产品大类；映射至 PRODUCT_CATEGORY 字典 */
  majorCategory?: string
  /** 映射产品子类；与 productTypeMapping 联动 */
  subCategory?: string
  /** 节点全路径（后端当前不填值，动态计算） */
  nodePath?: string

  /* ==================== 派生字段（后端计算，只读） ==================== */
  /** 映射是否完整：3 映射 + 条线均非空 */
  mappingComplete?: boolean
  /** 已挂载产品数 */
  productCount?: number
}

export interface CatalogNode extends Catalog {
  /** 是否有直接子节点（后端返回；前端过滤后会再算一次，以过滤后为准） */
  hasChildren?: boolean
  children?: CatalogNode[]
}

export interface CatalogPageQuery {
  pageNum?: string | number
  pageSize?: string | number
  parentId?: string
  keyword?: string
  businessLine?: string
  /** 按映射产品类型过滤（v2.1 新增） */
  productType?: string
}

export interface CatalogSaveReq {
  catalogCode: string
  catalogName: string
  parentId: string
  sortOrder?: string
  businessLine: string
  enabledFlag?: 'TRUE' | 'FALSE'
  /* ==================== 映射字段（v2.1 新增，可选） ==================== */
  productTypeMapping?: string
  majorCategory?: string
  subCategory?: string
}
