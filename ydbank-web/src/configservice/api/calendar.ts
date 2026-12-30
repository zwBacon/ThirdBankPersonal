/**
 * 工作日管理接口（《平台能力》9.5、R-022）。
 * 契约来源：config-service PlatformCalendarController，前缀 /config/platform/calendar。
 */
import { configApi } from './client'

/** 工作日历视图 */
export interface CalendarVO {
  id: number
  moduleCode: string
  /** 日历日期，格式 yyyy-MM-dd */
  calDate: string
  /** 1-工作日 / 0-非工作日 */
  workFlag: number
  holidayName: string | null
  remark: string | null
  version: number
}

/** 日历调整请求 */
export interface CalendarSave {
  workFlag: number
  holidayName?: string
  remark?: string
  version: number
}

export const calendarApi = {
  /** 查询某年度日历配置 */
  list: (year: number, moduleCode?: string) =>
    configApi.get<CalendarVO[]>('/platform/calendar', { year, moduleCode }),
  /** 按年生成日历，已配置日期不覆盖 */
  generate: (year: number) => configApi.post<number>('/platform/calendar/generate', undefined, { params: { year } }),
  /** 批量设置该年度周末为非工作日 */
  setWeekend: (year: number) => configApi.post<number>('/platform/calendar/weekend', undefined, { params: { year } }),
  /** 手动调整节假日与调休 */
  adjust: (calendarId: number, payload: CalendarSave) =>
    configApi.put<void>(`/platform/calendar/${calendarId}`, payload),
  /** 复制上一年度配置到目标年度 */
  copyYear: (fromYear: number, toYear: number) =>
    configApi.post<number>('/platform/calendar/copy', undefined, { params: { fromYear, toYear } }),
  /** 判定指定日期是否工作日 */
  isWorkday: (date: string) => configApi.get<boolean>('/platform/calendar/workday', { date }),
}

export type CalendarApi = typeof calendarApi
