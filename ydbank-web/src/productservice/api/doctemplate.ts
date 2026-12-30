/**
 * 文档模板管理接口（《产品中心》11.6、R-029、R-030）。
 * 契约来源：product-service DocTemplateController，前缀 /product/doc-template。
 */
import type { PageResult } from '@/common/api/types'
import { productApi } from './client'

/** 模板占位符 */
export interface DocPlaceholderVO {
  id: number
  placeholderCode: string
  placeholderName: string | null
  /** SCRIPT-脚本字段 / FIELD-产品字段 / CONSTANT-常量 */
  sourceType: string
  fieldCode: string | null
  defaultValue: string | null
  /** 1-已完成映射 / 0-未完成 */
  mappedFlag: number
  sortNo: number
}

/** 文档模板视图 */
export interface DocTemplateVO {
  id: number
  templateCode: string
  templateName: string
  /** GENERATABLE-可生成 / FIXED-固定文件 */
  templateType: string
  prodTypeId: number | null
  fileId: number | null
  scriptCode: string | null
  scriptName: string | null
  scriptParams: string | null
  /** ENABLED-启用 / DISABLED-停用 */
  status: string
  remark: string | null
  placeholders: DocPlaceholderVO[] | null
  unmappedCount: number | null
  createTime: string
  updateTime: string
}

/** 文档模板查询条件 */
export interface DocTemplateQuery {
  keyword?: string
  templateType?: string
  prodTypeId?: number
  status?: string
  pageNum?: number
  pageSize?: number
}

/** 模板上传请求：文件已直传对象存储，此处只登记元信息 */
export interface DocTemplateUpload {
  templateCode: string
  templateName: string
  templateType: string
  prodTypeId?: number | null
  fileName: string
  storageBucket: string
  storagePath: string
  sizeBytes: number
  mimeType?: string
  content?: string
  scriptCode?: string
  scriptParams?: string
  remark?: string
}

/** 模板修改请求 */
export interface DocTemplateUpdate {
  templateName: string
  prodTypeId?: number | null
  scriptCode?: string
  scriptParams?: string
  content?: string
  remark?: string
}

/** 占位符映射请求 */
export interface DocPlaceholderMap {
  placeholderCode: string
  /** SCRIPT-脚本字段 / FIELD-产品字段 / CONSTANT-常量 */
  sourceType: string
  fieldCode?: string
  defaultValue?: string
}

/** 已注册取数脚本 */
export interface DocScriptVO {
  scriptCode: string
  scriptName: string
  description: string | null
  paramCodes: string[]
  outputFields: string[]
}

/** 模板预览 / 下载结果 */
export interface DocTemplateContentVO {
  templateId: number
  templateCode: string
  fileName: string
  content: string
  unmappedPlaceholders: string[] | null
}

export const docTemplateApi = {
  /** 模板分页查询 */
  page: (query: DocTemplateQuery) => productApi.get<PageResult<DocTemplateVO>>('/doc-template', query),
  /** 模板详情：含占位符清单 */
  detail: (templateId: number) => productApi.get<DocTemplateVO>(`/doc-template/${templateId}`),
  /** 上传模板并扫描占位符 */
  upload: (payload: DocTemplateUpload) => productApi.post<number>('/doc-template', payload),
  /** 修改模板 */
  update: (templateId: number, payload: DocTemplateUpdate) =>
    productApi.put<void>(`/doc-template/${templateId}`, payload),
  /** 占位符映射 */
  mapPlaceholders: (templateId: number, mappings: DocPlaceholderMap[]) =>
    productApi.put<void>(`/doc-template/${templateId}/placeholders`, mappings),
  /** 启用模板：占位符须全部完成映射 */
  enable: (templateId: number) => productApi.post<void>(`/doc-template/${templateId}/enable`),
  /** 停用模板 */
  disable: (templateId: number) => productApi.post<void>(`/doc-template/${templateId}/disable`),
  /** 删除模板 */
  remove: (templateId: number) => productApi.delete<void>(`/doc-template/${templateId}`),
  /** 已注册取数脚本清单 */
  scripts: () => productApi.get<DocScriptVO[]>('/doc-template/scripts'),
  /** 预览模板 */
  preview: (templateId: number, productId?: number) =>
    productApi.get<DocTemplateContentVO>(`/doc-template/${templateId}/preview`, { productId }),
  /** 下载模板：返回模板原始正文 */
  download: (templateId: number) =>
    productApi.get<DocTemplateContentVO>(`/doc-template/${templateId}/download`),
}

export type DocTemplateApi = typeof docTemplateApi
