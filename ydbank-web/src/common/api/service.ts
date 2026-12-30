/**
 * 服务基础路径配置。
 *
 * 依据《前端架构》5.2 与网关路由：所有请求统一经网关 4080，路径前缀与
 * gateway-service `spring.cloud.gateway.routes[].predicates` 保持一致。
 *
 * 开发环境由 Vite 代理把下列前缀转发到 http://localhost:4080：
 *   /iam     → http://localhost:4080/iam
 *   /config  → http://localhost:4080/config
 *   /product → http://localhost:4080/product
 */
export const SERVICE_PATH = {
  IAM: '/iam',
  CONFIG: '/config',
  PRODUCT: '/product',
  DEPOSIT: '/deposit',
  MARKETING: '/marketing',
  REPORT: '/report',
  BATCH: '/batch',
} as const

export type ServiceName = keyof typeof SERVICE_PATH

/** 网关基地址：留空表示使用同源相对路径（开发环境走 Vite 代理） */
export const GATEWAY_BASE_URL = import.meta.env.VITE_GATEWAY_BASE_URL ?? ''
