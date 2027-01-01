/**
 * 平台文件柜能力接口（《平台能力》9.6、R-031、R-032）。
 * 契约来源：config-service PlatformFileController，前缀 /config/platform/file。
 * 产品中心文件柜与附件上传复用，调用时携带业务类型与业务对象。
 */
import type { PageResult } from '@/common/api/types'
import { configApi } from '@/configservice/api/client'

/** 文件视图 */
export interface FileVO {
  id: string
  moduleCode: string
  fileCode: string
  fileName: string
  fileType: string | null
  fileSuffix: string | null
  mimeType: string | null
  /** 文件大小：后端 Long 统一字符串化，仅展示不做数值运算 */
  sizeBytes: string | null
  storageBucket: string
  storagePath: string
  category: string | null
  currentVersion: number
  /** ENABLED-有效 / DISABLED-失效 */
  status: string
  remark: string | null
  createTime: string
}

/** 文件版本 */
export interface FileVersionVO {
  id: string
  versionNo: number
  fileName: string
  storageBucket: string
  storagePath: string
  sizeBytes: string | null
  fileHash: string | null
  remark: string | null
  createTime: string
}

/** 文件查询条件 */
export interface FileQuery {
  fileName?: string
  fileCode?: string
  fileType?: string
  category?: string
  bizType?: string
  bizId?: string
  pageNum?: number
  pageSize?: number
}

/** 预签名上传参数 */
export interface FilePresignUpload {
  fileName: string
  bizType: string
  bizId: string
}

/** 预签名结果 */
export interface FilePresignVO {
  bucket: string
  objectName: string
  url: string
  expireSeconds: number
}

/** 上传元信息 */
export interface FileUploadMeta {
  fileCode?: string
  fileType?: string
  bizType: string
  bizId: string
  bizNo?: string
  category?: string
  remark?: string
}

export const platformFileApi = {
  /** 分页查询文件 */
  page: (query: FileQuery) => configApi.get<PageResult<FileVO>>('/platform/file', query),
  /** 查询文件详情 */
  detail: (fileId: string) => configApi.get<FileVO>(`/platform/file/${fileId}`),
  /** 上传文件：流式写入对象存储 */
  upload: (meta: FileUploadMeta, file: File) => {
    const form = new FormData()
    form.append('file', file)
    Object.entries(meta).forEach(([key, value]) => {
      if (value !== undefined && value !== null && value !== '') form.append(key, String(value))
    })
    return configApi.upload<FileVO>('/platform/file/upload', form)
  },
  /** 生成预签名上传地址 */
  presignUpload: (payload: FilePresignUpload) =>
    configApi.post<FilePresignVO>('/platform/file/presign-upload', payload),
  /** 生成预签名下载地址 */
  presignDownload: (fileId: string) =>
    configApi.get<string>(`/platform/file/${fileId}/presign-download`),
  /** 预览文件：返回预签名地址 */
  preview: (fileId: string) => configApi.get<FilePresignVO>(`/platform/file/${fileId}/preview`),
  /** 文件全部版本 */
  versions: (fileId: string) => configApi.get<FileVersionVO[]>(`/platform/file/${fileId}/versions`),
  /** 归类/分档 */
  classify: (fileId: string, category: string, remark?: string) =>
    configApi.put<void>(`/platform/file/${fileId}/classify`, { category, remark }),
  /** 删除文件 */
  remove: (fileId: string) => configApi.delete<void>(`/platform/file/${fileId}`),
  /** 下载地址：后端以流回传，前端按 fileId 直接请求 */
  downloadUrl: (fileId: string) => `/config/platform/file/${fileId}/download`,
}
