<script setup lang="ts">
import { computed, onMounted, reactive, ref } from 'vue'
import { calendarApi, type CalendarVO } from '@/configservice/api/calendar'
import { MODULE_OPTIONS } from '@/configservice/constant/modules'
import StandardListPage from '@/common/templates/StandardListPage.vue'
import StandardFormPage from '@/common/templates/StandardFormPage.vue'
import type { FormRules } from '@/common/templates/types'
import {
  YdCalendar,
  YdConfirmDialog,
  YdDialog,
  YdRadioGroup,
  YdSelect,
  YdTag,
  YdTextarea,
  type CalendarEvent,
  type SelectOption,
  type SelectValue,
} from '@/common/components'
import { formatDate } from '@/common/utils/format'
import { message } from '@/common/utils/message'

/**
 * 工作日管理（《平台能力》9.5、R-022）。
 * 日历表是工作日唯一判定依据；各模块日历独立维护，支持按年生成、周末批量设置、复制与手动调整。
 * 页面被业务模块（如产品中心公共底座）复用时通过 moduleCode 指定模块并隐藏模块切换。
 */
const props = withDefaults(
  defineProps<{
    /** 所属模块编码，缺省配置中心 */
    moduleCode?: string
    /** 是否展示模块切换下拉 */
    showModuleSelect?: boolean
  }>(),
  { moduleCode: 'CONFIG', showModuleSelect: true },
)

const currentYear = new Date().getFullYear()

const YEAR_OPTIONS: SelectOption[] = [currentYear - 2, currentYear - 1, currentYear, currentYear + 1, currentYear + 2].map(
  (year) => ({ label: `${year} 年`, value: year }),
)

const WORK_FLAG_OPTIONS: SelectOption[] = [
  { label: '工作日', value: 1 },
  { label: '非工作日', value: 0 },
]

const query = reactive({
  year: currentYear as SelectValue,
  moduleCode: props.moduleCode as SelectValue,
})

const loading = ref(false)
const rows = ref<CalendarVO[]>([])
const selectedDate = ref(formatDate(new Date()))

const events = computed<CalendarEvent[]>(() =>
  rows.value
    .filter((row) => row.workFlag === 0)
    .map((row) => ({ date: row.calDate, label: row.holidayName ?? '非工作日', type: 'warning' })),
)

const selected = computed<CalendarVO | null>(
  () => rows.value.find((row) => row.calDate === selectedDate.value) ?? null,
)

async function load() {
  if (query.moduleCode === null) return
  loading.value = true
  try {
    rows.value = await calendarApi.list(Number(query.year), String(query.moduleCode))
  } finally {
    loading.value = false
  }
}

/* ==================== 生成 / 周末 / 复制 ==================== */
const confirmVisible = ref(false)
const confirmTitle = ref('操作确认')
const confirmContent = ref('')
const confirmDanger = ref(false)
const confirming = ref(false)
let confirmAction: (() => Promise<void>) | null = null

function askConfirm(title: string, content: string, danger: boolean, action: () => Promise<void>) {
  confirmTitle.value = title
  confirmContent.value = content
  confirmDanger.value = danger
  confirmAction = action
  confirmVisible.value = true
}

async function handleConfirm() {
  if (!confirmAction) return
  confirming.value = true
  try {
    await confirmAction()
    confirmVisible.value = false
  } finally {
    confirming.value = false
  }
}

function generate() {
  const year = Number(query.year)
  askConfirm('生成工作日历', `确认按 ${year} 年自然日生成日历？已配置日期不覆盖。`, false, async () => {
    const count = await calendarApi.generate(year)
    message.success(`已生成 ${count} 条日历配置`)
    await load()
  })
}

function setWeekend() {
  const year = Number(query.year)
  askConfirm('周末批量设置', `确认将 ${year} 年周末批量设置为非工作日？`, true, async () => {
    const count = await calendarApi.setWeekend(year)
    message.success(`已更新 ${count} 条日历配置`)
    await load()
  })
}

function copyPreviousYear() {
  const toYear = Number(query.year)
  const fromYear = toYear - 1
  askConfirm('复制上一年度', `确认将 ${fromYear} 年日历配置复制到 ${toYear} 年？`, false, async () => {
    const count = await calendarApi.copyYear(fromYear, toYear)
    message.success(`已复制 ${count} 条日历配置`)
    await load()
  })
}

/* ==================== 手动调整 ==================== */
const dialogVisible = ref(false)
const submitting = ref(false)
const formRef = ref<InstanceType<typeof StandardFormPage> | null>(null)

const form = reactive({
  workFlag: 1 as SelectValue,
  holidayName: '',
  remark: '',
})

const formGroups = [{ key: 'base', title: '日历调整' }]

const formRules: FormRules = {
  workFlag: [{ required: true, message: '请选择是否工作日' }],
}

function openEdit() {
  if (!selected.value) {
    message.warning('请先选择已配置的日期')
    return
  }
  form.workFlag = selected.value.workFlag
  form.holidayName = selected.value.holidayName ?? ''
  form.remark = selected.value.remark ?? ''
  dialogVisible.value = true
}

async function handleSubmit() {
  const result = formRef.value?.validate({ workFlag: form.workFlag })
  if (!result?.valid || !selected.value) return

  submitting.value = true
  try {
    await calendarApi.adjust(selected.value.id, {
      workFlag: Number(form.workFlag),
      holidayName: form.holidayName || undefined,
      remark: form.remark || undefined,
      version: selected.value.version,
    })
    message.success('日历调整已保存')
    dialogVisible.value = false
    await load()
  } finally {
    submitting.value = false
  }
}

onMounted(load)
</script>

<template>
  <StandardListPage
    title="工作日管理"
    :total="rows.length"
    :loading="loading"
    :show-pagination="false"
    @search="load"
    @reset="load"
  >
    <template #query>
      <label class="yd-field">
        <span class="yd-field__label">年度</span>
        <YdSelect v-model="query.year" :options="YEAR_OPTIONS" @change="load" />
      </label>
      <label v-if="showModuleSelect" class="yd-field">
        <span class="yd-field__label">所属模块</span>
        <YdSelect v-model="query.moduleCode" :options="MODULE_OPTIONS" @change="load" />
      </label>
    </template>

    <template #actions>
      <button v-permission="'CONFIG_PLATFORM_CALENDAR_GENERATE'" type="button" class="yd-btn" @click="generate">
        按年生成
      </button>
      <button v-permission="'CONFIG_PLATFORM_CALENDAR_WEEKEND'" type="button" class="yd-btn" @click="setWeekend">
        周末批量设置
      </button>
      <button v-permission="'CONFIG_PLATFORM_CALENDAR_COPY'" type="button" class="yd-btn" @click="copyPreviousYear">
        复制上一年度
      </button>
    </template>

    <template #table>
      <div class="yd-calendar">
        <div class="yd-calendar__view">
          <YdCalendar v-model="selectedDate" :events="events" />
        </div>
        <aside class="yd-calendar__side">
          <h4 class="yd-calendar__side-title">日期详情</h4>
          <p class="yd-calendar__date">{{ selectedDate }}</p>
          <template v-if="selected">
            <p class="yd-calendar__line">
              <span>是否工作日</span>
              <YdTag
                :text="selected.workFlag === 1 ? '工作日' : '非工作日'"
                :type="selected.workFlag === 1 ? 'success' : 'warning'"
              />
            </p>
            <p class="yd-calendar__line"><span>节假日名称</span>{{ selected.holidayName ?? '—' }}</p>
            <p class="yd-calendar__line"><span>备注</span>{{ selected.remark ?? '—' }}</p>
            <button
              v-permission="'CONFIG_PLATFORM_CALENDAR_ADJUST'"
              type="button"
              class="yd-btn yd-btn--primary"
              @click="openEdit"
            >
              调整日历
            </button>
          </template>
          <p v-else class="yd-calendar__hint">该日期尚未配置日历，请先按年生成。</p>
        </aside>
      </div>
    </template>
  </StandardListPage>

  <YdDialog v-model:visible="dialogVisible" title="日历调整" :width="560" :show-footer="false">
    <StandardFormPage
      ref="formRef"
      :groups="formGroups"
      :rules="formRules"
      :submitting="submitting"
      :show-draft="false"
      :show-cancel="true"
      @submit="handleSubmit"
      @cancel="dialogVisible = false"
    >
      <template #group-base>
        <div class="yd-form-grid">
          <label class="yd-field">
            <span class="yd-field__label">日历日期</span>
            <input class="yd-control" :value="selectedDate" disabled />
          </label>
          <label class="yd-field">
            <span class="yd-field__label">是否工作日<span class="yd-field__required">*</span></span>
            <YdRadioGroup v-model="form.workFlag" :options="WORK_FLAG_OPTIONS" />
          </label>
          <label class="yd-field">
            <span class="yd-field__label">节假日 / 调休名称</span>
            <input v-model="form.holidayName" class="yd-control" placeholder="如 国庆节、调休上班" />
          </label>
          <label class="yd-field">
            <span class="yd-field__label">备注</span>
            <YdTextarea v-model="form.remark" :rows="2" :maxlength="500" placeholder="备注说明" />
          </label>
        </div>
      </template>
    </StandardFormPage>
  </YdDialog>

  <YdConfirmDialog
    v-model:visible="confirmVisible"
    :title="confirmTitle"
    :content="confirmContent"
    :type="confirmDanger ? 'danger' : 'warning'"
    :loading="confirming"
    @confirm="handleConfirm"
  />
</template>

<style scoped>
.yd-calendar {
  display: flex;
  gap: 16px;
  padding: 12px;
}

.yd-calendar__view {
  flex: 1;
  min-width: 0;
}

.yd-calendar__side {
  display: flex;
  flex-direction: column;
  gap: 10px;
  width: 260px;
  padding: 12px;
  border: 1px solid var(--yd-border-light);
  border-radius: var(--yd-radius);
}

.yd-calendar__side-title {
  font-size: 13px;
  font-weight: 600;
}

.yd-calendar__date {
  color: var(--yd-text-secondary);
  font-size: 12px;
}

.yd-calendar__line {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 8px;
  font-size: 12px;
}

.yd-calendar__line > span:first-child {
  color: var(--yd-text-tertiary);
}

.yd-calendar__hint {
  color: var(--yd-text-tertiary);
  font-size: 12px;
}
</style>
