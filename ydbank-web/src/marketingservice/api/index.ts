/**
 * 营销中心接口客户端：基础路径 /marketing（网关 4080 转发至 marketing-service 4085）。
 */
import { createApiClient } from '@/common/api/http'
import { SERVICE_PATH } from '@/common/api/service'

export const marketingApi = createApiClient(SERVICE_PATH.MARKETING)
