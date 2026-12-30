/**
 * 模块常量（附录 D-1）。
 *
 * 说明书未定义模块清单查询接口，模块下拉与菜单模块筛选取本常量；
 * 若后端补充模块查询接口需改为动态加载（见 docs/progress.md 待确认项）。
 */
import type { SelectOption } from '@/common/components'

/** 模块编码 → 模块名称 */
export const MODULE_OPTIONS: SelectOption<string>[] = [
  { label: '配置中心', value: 'CONFIG' },
  { label: '统一认证', value: 'IAM' },
  { label: '产品中心', value: 'PRODUCT' },
  { label: '存款中心', value: 'DEPOSIT' },
  { label: '营销中心', value: 'MARKETING' },
  { label: '监管报送', value: 'REPORT' },
  { label: '批量调度', value: 'BATCH' },
]

/** 模块编码清单 */
export const MODULE_CODES: string[] = MODULE_OPTIONS.map((option) => String(option.value))

/** 模块名称 */
export function moduleName(code: string | null | undefined): string {
  return MODULE_OPTIONS.find((option) => option.value === code)?.label ?? code ?? '—'
}
