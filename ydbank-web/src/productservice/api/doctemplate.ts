/**
 * 文档模板管理接口（《产品中心》11.6、R-029、R-030）。
 * 契约来源：product-service DocTemplateController，前缀 /product/doc-template。
 *
 * 业务流：上传模板 → 自动识别占位符 → 配置取数逻辑与必需入参 → 解析结果字段 →
 * 建立「结果字段 → 占位符」映射 → 启用。
 */
import type { PageResult } from '@/common/api/types'
import { productApi } from './client'

/** 模板占位符：占位符与取数逻辑结果字段的映射关系 */
export interface DocPlaceholderVO {
  id: string
  placeholderCode: string
  placeholderName: string | null
  /** 映射的取数逻辑结果字段编码 */
  fieldCode: string | null
  /** 1-已完成映射 / 0-未完成 */
  mappedFlag: number
  sortNo: number
}

/** 取数逻辑必需入参绑定 */
export interface DocTemplateParamVO {
  /** 取数逻辑声明的入参编码，如 prod_id */
  paramCode: string
  /** PRODUCT_FIELD-产品字段 / CONSTANT-固定值 */
  valueSource: string
  /** 取值方式为产品字段时的字段编码 */
  fieldCode: string | null
  /** 取值方式为固定值时的常量值 */
  constValue: string | null
}

/** 文档模板视图 */
export interface DocTemplateVO {
  id: string
  templateCode: string
  templateName: string
  /** GENERATABLE-可生成 / FIXED-固定文件 */
  templateType: string
  prodTypeId: string | null
  fileId: string | null
  /** 页面配置的默认取数逻辑 */
  scriptCode: string | null
  /** 生效取数逻辑名称 */
  scriptName: string | null
  /** 取数逻辑是否已被代码覆盖 */
  logicOverridden: boolean | null
  requiredParams: DocTemplateParamVO[] | null
  /** 取数逻辑可提供的结果字段 */
  resultFields: string[] | null
  /** ENABLED-启用 / DISABLED-停用 */
  status: string
  remark: string | null
  placeholders: DocPlaceholderVO[] | null
  placeholderCount: number | null
  unmappedCount: number | null
  createTime: string
  updateTime: string
}

/** 文档模板查询条件 */
export interface DocTemplateQuery {
  keyword?: string
  templateType?: string
  prodTypeId?: string
  status?: string
  pageNum?: number
  pageSize?: number
}

/** 模板上传请求：文件已直传对象存储，此处只登记元信息与解析出的正文 */
export interface DocTemplateUpload {
  templateCode: string
  templateName: string
  templateType: string
  prodTypeId?: string | null
  fileName: string
  storageBucket: string
  storagePath: string
  /** 文件大小：后端 Long，按字符串提交 */
  sizeBytes: string
  mimeType?: string
  /** 模板正文：由页面从模板文件解析，供系统自动识别占位符 */
  content?: string
  remark?: string
}

/** 模板修改请求：传入文件字段即替换模板文件并重新识别占位符 */
export interface DocTemplateUpdate {
  templateName: string
  prodTypeId?: string | null
  fileName?: string
  storageBucket?: string
  storagePath?: string
  sizeBytes?: string
  mimeType?: string
  content?: string
  remark?: string
}

/** 取数逻辑入参绑定请求 */
export interface DocTemplateParamSave {
  paramCode: string
  /** PRODUCT_FIELD-产品字段 / CONSTANT-固定值 */
  valueSource: string
  fieldCode?: string
  constValue?: string
}

/** 取数逻辑配置请求 */
export interface DocTemplateLogicSave {
  scriptCode: string
  params: DocTemplateParamSave[]
}

/** 占位符映射请求 */
export interface DocPlaceholderMap {
  placeholderCode: string
  /** 取数逻辑结果字段编码 */
  fieldCode: string
}

/** 已注册取数脚本 */
export interface DocScriptVO {
  scriptCode: string
  scriptName: string
  description: string | null
  paramCodes: string[]
  /** 结果字段：按产品类型解析，动态取数脚本随字段定义变化 */
  outputFields: string[]
}

/** 模板预览 / 下载结果 */
export interface DocTemplateContentVO {
  templateId: string
  templateCode: string
  fileName: string
  content: string
  /** 未能取数的占位符编码 */
  unresolvedPlaceholders: string[] | null
}

export const docTemplateApi = {
  /** 模板分页查询 */
  page: (query: DocTemplateQuery) => productApi.get<PageResult<DocTemplateVO>>('/doc-template', query),
  /** 模板详情：含取数逻辑、必需入参、结果字段与占位符映射 */
  detail: (templateId: string) => productApi.get<DocTemplateVO>(`/doc-template/${templateId}`),
  /** 上传模板并自动识别占位符 */
  upload: (payload: DocTemplateUpload) => productApi.post<string>('/doc-template', payload),
  /** 修改模板：可替换模板文件 */
  update: (templateId: string, payload: DocTemplateUpdate) =>
    productApi.put<void>(`/doc-template/${templateId}`, payload),
  /** 配置取数逻辑与必需入参 */
  saveLogic: (templateId: string, payload: DocTemplateLogicSave) =>
    productApi.put<void>(`/doc-template/${templateId}/logic`, payload),
  /** 建立「结果字段 → 占位符」映射 */
  mapPlaceholders: (templateId: string, mappings: DocPlaceholderMap[]) =>
    productApi.put<void>(`/doc-template/${templateId}/placeholders`, mappings),
  /** 启用模板：必需入参与占位符映射须完整 */
  enable: (templateId: string) => productApi.post<void>(`/doc-template/${templateId}/enable`),
  /** 停用模板 */
  disable: (templateId: string) => productApi.post<void>(`/doc-template/${templateId}/disable`),
  /** 删除模板 */
  remove: (templateId: string) => productApi.delete<void>(`/doc-template/${templateId}`),
  /** 已注册取数脚本清单及其结果字段 */
  scripts: (prodTypeId?: string | null) =>
    productApi.get<DocScriptVO[]>('/doc-template/scripts', { prodTypeId }),
  /** 预览模板：按产品取数渲染正文 */
  preview: (templateId: string, productId?: string) =>
    productApi.get<DocTemplateContentVO>(`/doc-template/${templateId}/preview`, { productId }),
  /** 下载模板：返回模板原始正文 */
  download: (templateId: string) =>
    productApi.get<DocTemplateContentVO>(`/doc-template/${templateId}/download`),
}

export type DocTemplateApi = typeof docTemplateApi
