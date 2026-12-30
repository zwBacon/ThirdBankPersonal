/**
 * 监管报送接口客户端：基础路径 /report（网关 4080 转发至 report-service 4086）。
 */
import { createApiClient } from '@/common/api/http'
import { SERVICE_PATH } from '@/common/api/service'

export const reportApi = createApiClient(SERVICE_PATH.REPORT)
