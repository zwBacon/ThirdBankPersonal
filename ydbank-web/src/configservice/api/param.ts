/**
 * 参数管理接口（《平台能力》9.4）。
 * 契约来源：config-service PlatformParamController，前缀 /config/platform/param。
 */
import { configApi } from './client'

/** 参数视图 */
export interface ParamVO {
  id: number
  moduleCode: string
  /** 参数键，不可修改 */
  paramKey: string
  paramName: string
  paramValue: string
  defaultValue: string | null
  paramType: string | null
  /** 可选值清单 */
  valueOptions: string | null
  /** 1-可修改 / 0-只读 */
  editableFlag: number
  sortNo: number
  /** ENABLED-启用 / DISABLED-停用 */
  status: string
  remark: string | null
  version: number
}

export const paramApi = {
  /** 查询参数清单 */
  list: (moduleCode?: string) => configApi.get<ParamVO[]>('/platform/param', { moduleCode }),
  /** 修改参数值：参数键不可改 */
  update: (paramId: number, paramValue: string, version: number) =>
    configApi.put<ParamVO>(`/platform/param/${paramId}`, { paramValue, version }),
}

export type ParamApi = typeof paramApi
