/**
 * 配置中心接口客户端：基础路径 /config（网关 4080 转发至 config-service 4082）。
 */
import { createApiClient } from '@/common/api/http'
import { SERVICE_PATH } from '@/common/api/service'

export const configApi = createApiClient(SERVICE_PATH.CONFIG)
