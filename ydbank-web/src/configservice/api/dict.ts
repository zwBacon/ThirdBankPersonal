/**
 * 字典管理接口（《平台能力》9.3、R-020、R-021）。
 * 契约来源：config-service PlatformDictController，前缀 /config/platform/dict。
 */
import { configApi } from './client'

/** 字典类型视图 */
export interface DictTypeVO {
  id: string
  moduleCode: string
  dictTypeCode: string
  dictTypeName: string
  /** 1-全局字典（业务模块只读）/ 0-模块字典 */
  globalFlag: number
  /** ENABLED-启用 / DISABLED-停用 */
  status: string
  remark: string | null
  /** 非本模块的全局字典只读 */
  readonly: boolean
  /** 乐观锁版本号：当前 VO 未返回，修改接口要求必填（见 docs/progress.md 待确认项） */
  version?: number
}

/** 字典项视图 */
export interface DictItemVO {
  id: string
  moduleCode: string
  dictTypeId: string
  itemCode: string
  /** 字典值，创建后不可修改 */
  itemValue: string
  itemLabel: string
  sortNo: number
  /** 1-启用 / 0-停用 */
  enabledFlag: number
  remark: string | null
  /** 乐观锁版本号：当前 VO 未返回，修改接口要求必填（见 docs/progress.md 待确认项） */
  version?: number
}

/** 字典类型查询条件 */
export interface DictTypeQuery {
  moduleCode?: string
  dictTypeCode?: string
  dictTypeName?: string
  status?: string
}

/** 字典类型新增 / 修改请求 */
export interface DictTypeSave {
  dictTypeCode?: string
  dictTypeName: string
  remark?: string
  version?: number
}

/** 字典项新增 / 修改请求 */
export interface DictItemSave {
  dictTypeId?: string | null
  itemCode?: string
  itemValue?: string
  itemLabel: string
  sortNo?: number | null
  remark?: string
  version?: number
}

export const dictApi = {
  /** 查询字典类型：本模块字典 + 全局字典 */
  listTypes: (query: DictTypeQuery) => configApi.get<DictTypeVO[]>('/platform/dict/types', query),
  /** 新增模块字典类型（后端 Result<Long>，JSON 为字符串） */
  addType: (payload: DictTypeSave) => configApi.post<string>('/platform/dict/types', payload),
  /** 修改字典类型名称与描述 */
  updateType: (typeId: string, payload: DictTypeSave) =>
    configApi.put<void>(`/platform/dict/types/${typeId}`, payload),
  /** 按字典类型编码查询字典项 */
  listItems: (dictTypeCode: string, moduleCode?: string) =>
    configApi.get<DictItemVO[]>('/platform/dict/items', { dictTypeCode, moduleCode }),
  /** 新增字典项：字典值创建后不可修改（后端 Result<Long>，JSON 为字符串） */
  addItem: (payload: DictItemSave) => configApi.post<string>('/platform/dict/items', payload),
  /** 修改字典项显示名、排序与备注 */
  updateItem: (itemId: string, payload: DictItemSave) =>
    configApi.put<void>(`/platform/dict/items/${itemId}`, payload),
  /** 启用或停用字典项 */
  changeItemEnabled: (itemId: string, enabledFlag: number) =>
    configApi.post<void>(`/platform/dict/items/${itemId}/enabled`, undefined, {
      params: { enabledFlag },
    }),
}

export type DictApi = typeof dictApi
