/**
 * 产品中心接口客户端：基础路径 /product（网关 4080 转发至 product-service 4083）。
 */
import { createApiClient } from '@/common/api/http'
import { SERVICE_PATH } from '@/common/api/service'

export const productApi = createApiClient(SERVICE_PATH.PRODUCT)
