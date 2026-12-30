/**
 * 存款中心接口客户端：基础路径 /deposit（网关 4080 转发至 deposit-service 4084）。
 */
import { createApiClient } from '@/common/api/http'
import { SERVICE_PATH } from '@/common/api/service'

export const depositApi = createApiClient(SERVICE_PATH.DEPOSIT)
