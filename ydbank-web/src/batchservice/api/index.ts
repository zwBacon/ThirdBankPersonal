/**
 * 批量调度接口客户端：基础路径 /batch（网关 4080 转发至 batch-service 4087）。
 */
import { createApiClient } from '@/common/api/http'
import { SERVICE_PATH } from '@/common/api/service'

export const batchApi = createApiClient(SERVICE_PATH.BATCH)
