// ============================================================
// pricing.ts · 定价聚合
// 来源：DATABASE_SPEC.md（RateConfig + RateTier + RateStrategy + FeeItem + FeeWaiver + FeeCap）
// ============================================================

import type { RateConfig, RateTier, RateStrategy } from './rate'
import type { FeeItem, FeeWaiver, FeeCap } from './fee'

export interface ProductPricing {
  rateConfig: RateConfig | null
  tiers: RateTier[]
  strategies: RateStrategy[]
  feeItems: FeeItem[]
  feeWaivers: FeeWaiver[]
  feeCap: FeeCap | null
}

// TODO 联调时验证字段完整性
