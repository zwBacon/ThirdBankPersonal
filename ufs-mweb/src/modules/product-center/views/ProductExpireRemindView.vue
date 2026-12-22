<script setup lang="ts">
// [重写] P12 到期提醒（PAGE_SPEC v1.0.2 P12 / API_CONTRACT v1.0.3 §3.16）
import { computed, onMounted, reactive, ref } from 'vue'
import { useRouter } from 'vue-router'
import { useTable } from '@/composables/useTable'
import { useDict } from '@/composables/useDict'
import { useMessage } from '@/composables/useMessage'
import { useSubmit } from '@/composables/useSubmit'
import {
  reminderApi,
  reminderLogApi,
} from '@/modules/product-center/api/product-center'
import type {
  ReminderRule,
  ReminderLog,
  ReminderRuleSaveReq,
} from '@/modules/product-center/types/reminder'
import DataTable, { type Column } from '@/components/aurum/DataTable.vue'
import Pagination from '@/components/Pagination.vue'
import Modal from '@/components/Modal.vue'
import FormItem from '@/components/FormItem.vue'
import DictSelect from '@/components/DictSelect.vue'
import StatusTag, { type StatusTheme } from '@/components/aurum/StatusTag.vue'
import Tabs from '@/components/Tabs.vue'
import { formatDateTime } from '@/utils/format'

const router = useRouter()
const { success: toastSuccess, warning: toastWarning, error: toastError } = useMessage()
const { submitting, withSubmit } = useSubmit()

const targetDict = useDict('REMINDER_TARGET')
const freqDict = useDict('REMINDER_FREQ')
const channelDict = useDict('REMINDER_CHANNEL')
const sendStatusDict = useDict('SEND_STATUS')

/* ==================== Tab ==================== */
const activeTab = ref<'rules' | 'logs'>('rules')
const tabs = [
  { key: 'rules', label: '提醒规则' },
  { key: 'logs', label: '发送记录' },
]

/* ==================== Tab 1：规则 ==================== */
const { rows: ruleRows, total: ruleTotal, pageNum: rulePage, pageSize: rulePageSize,
  loading: ruleLoading, error: ruleError, query: ruleQuery, load: ruleLoad } =
  useTable<ReminderRule, { keyword: string; targetType: string; enabledFlag: string }>({
    initialQuery: { keyword: '', targetType: '', enabledFlag: '' },
    fetcher: (q) =>
      reminderApi.page({
        pageNum: q.pageNum,
        pageSize: q.pageSize,
        keyword: q.keyword || undefined,
        targetType: q.targetType || undefined,
        enabledFlag: q.enabledFlag || undefined,
      }),
  })

const ruleColumns: Column[] = [
  { key: 'ruleName', title: '规则名称' },
  { key: 'daysBefore', title: '提前天数', width: 90 },
  { key: 'targetType', title: '对象', width: 90, slot: true },
  { key: 'channels', title: '渠道', width: 180, slot: true },
  { key: 'freqType', title: '频率', width: 80, slot: true },
  { key: 'enabledFlag', title: '状态', width: 80, slot: true },
  { key: 'lastSentAt', title: '上次发送', width: 170, slot: true },
  { key: 'actions', title: '操作', width: 240, slot: true },
]

/* ==================== Tab 2：日志 ==================== */
const { rows: logRows, total: logTotal, pageNum: logPage, pageSize: logPageSize,
  loading: logLoading, error: logError, query: logQuery, load: logLoad } =
  useTable<ReminderLog, { ruleId: string; sendStatus: string }>({
    initialQuery: { ruleId: '', sendStatus: '' },
    fetcher: (q) =>
      reminderLogApi.page({
        pageNum: q.pageNum,
        pageSize: q.pageSize,
        ruleId: q.ruleId || undefined,
        sendStatus: q.sendStatus || undefined,
      }),
  })

const logColumns: Column[] = [
  { key: 'ruleName', title: '规则名称' },
  { key: 'channelCode', title: '渠道', width: 80, slot: true },
  { key: 'sentCount', title: '发送数', width: 80 },
  { key: 'successCount', title: '成功数', width: 80 },
  { key: 'sendStatus', title: '状态', width: 90, slot: true },
  { key: 'sentAt', title: '发送时间', width: 170, slot: true },
  { key: 'failDetail', title: '失败详情' },
]

function sendStatusTheme(status: string): StatusTheme {
  if (status === 'SUCCESS') return 'success'
  if (status === 'PARTIAL') return 'warning'
  if (status === 'FAILED') return 'danger'
  return 'default'
}

/* ==================== 规则编辑弹窗 ==================== */
const showRuleModal = ref(false)
const editingRuleId = ref('')
const ruleForm = reactive<ReminderRuleSaveReq>({
  ruleName: '',
  productScope: 'ALL',
  daysBefore: '7',
  targetType: 'CUSTOMER',
  channels: 'SMS,APP_PUSH',
  freqType: 'ONCE',
  contentTemplate: '',
  enabledFlag: 'TRUE',
})

function openCreate() {
  editingRuleId.value = ''
  Object.assign(ruleForm, {
    ruleName: '',
    productScope: 'ALL',
    daysBefore: '7',
    targetType: 'CUSTOMER',
    channels: 'SMS,APP_PUSH',
    freqType: 'ONCE',
    contentTemplate: '',
    enabledFlag: 'TRUE',
  })
  showRuleModal.value = true
}

function openEdit(row: ReminderRule) {
  editingRuleId.value = row.id
  Object.assign(ruleForm, {
    ruleName: row.ruleName,
    productScope: row.productScope,
    daysBefore: row.daysBefore,
    targetType: row.targetType,
    channels: row.channels,
    freqType: row.freqType,
    contentTemplate: row.contentTemplate,
    enabledFlag: row.enabledFlag,
  })
  showRuleModal.value = true
}

async function handleSaveRule() {
  if (!ruleForm.ruleName) {
    toastWarning('请填写规则名称')
    return
  }
  await withSubmit(async () => {
    if (editingRuleId.value) {
      await reminderApi.update(editingRuleId.value, ruleForm)
      toastSuccess('更新成功')
    } else {
      await reminderApi.create(ruleForm)
      toastSuccess('创建成功')
    }
    showRuleModal.value = false
    ruleLoad()
  })
}

async function handleDeleteRule(row: ReminderRule) {
  if (!window.confirm(`确认删除规则「${row.ruleName}」？`)) return
  await withSubmit(async () => {
    await reminderApi.remove(row.id)
    toastSuccess('删除成功')
    ruleLoad()
  })
}

/* ==================== 测试发送 ==================== */
const showTestModal = ref(false)
const testRule = ref<ReminderRule | null>(null)
const testMobile = ref('13800138000')

function openTestSend(row: ReminderRule) {
  testRule.value = row
  testMobile.value = '13800138000'
  showTestModal.value = true
}

async function handleTestSend() {
  if (!testRule.value) return
  if (!testMobile.value) {
    toastWarning('请填写测试手机号')
    return
  }
  await withSubmit(async () => {
    const res = await reminderApi.testSend(testRule.value!.id, {
      channelCode: 'SMS',
      testMobile: testMobile.value,
    })
    toastSuccess(res.data.message || '测试发送成功')
    showTestModal.value = false
  })
}

/* ==================== 立即执行 ==================== */
async function handleExecute(row: ReminderRule) {
  if (!window.confirm(`确认执行规则「${row.ruleName}」的真实发送？`)) return
  await withSubmit(async () => {
    const res = await reminderApi.execute(row.id, { channelCode: 'SMS' })
    const d = res.data
    toastSuccess(`发送完成：${d.sentCount} 条，成功 ${d.successCount} 条`)
    ruleLoad()
    logLoad()
  })
}

/* ==================== 初始化 ==================== */
onMounted(() => {
  // useTable 自动 load
})
</script>

<template>
  <div class="au-page remind-view">
    <header class="au-page-header">
      <nav class="au-breadcrumb">
        <a class="au-breadcrumb-link" @click="router.push({ name: 'product-board' })">产品中心</a>
        <span class="au-breadcrumb-sep">›</span>
        <span class="au-breadcrumb-current">到期提醒</span>
      </nav>
      <div class="au-actions">
        <button v-if="activeTab === 'rules'" class="au-btn-primary" type="button" @click="openCreate">
          新建规则
        </button>
      </div>
    </header>

    <Tabs :model-value="activeTab" :tabs="tabs" @change="(v) => (activeTab = v as typeof activeTab)" />

    <!-- Tab 1：规则 -->
    <div v-if="activeTab === 'rules'" class="tab-content">
      <form class="filter-bar" @submit.prevent="ruleLoad">
        <input v-model="ruleQuery.keyword" class="filter-input" placeholder="规则名称" />
        <DictSelect v-model="ruleQuery.targetType" dict-code="REMINDER_TARGET" placeholder="全部对象" clearable />
        <select v-model="ruleQuery.enabledFlag" class="filter-input">
          <option value="">全部状态</option>
          <option value="TRUE">启用</option>
          <option value="FALSE">禁用</option>
        </select>
        <button class="au-btn-primary" type="submit">查询</button>
      </form>

      <DataTable :loading="ruleLoading" :error="ruleError" :columns="ruleColumns" :data="ruleRows" empty-text="暂无提醒规则"
        @retry="ruleLoad">
        <template #cell-targetType="{ row }">{{ targetDict.labelOf(row.targetType) || row.targetType }}</template>
        <template #cell-channels="{ row }">
          <span class="cell-channels">
            {{(row.channels || '').split(',').filter(Boolean).map((c: string) => channelDict.labelOf(c.trim()) ||
              c).join('、') || '-'}}
          </span>
        </template>
        <template #cell-freqType="{ row }">{{ freqDict.labelOf(row.freqType) || row.freqType }}</template>
        <template #cell-enabledFlag="{ row }">
          <StatusTag :theme="row.enabledFlag === 'TRUE' ? 'success' : 'default'">
            {{ row.enabledFlag === 'TRUE' ? '启用' : '禁用' }}
          </StatusTag>
        </template>
        <template #cell-lastSentAt="{ row }">
          <span class="cell-mono">{{ row.lastSentAt ? formatDateTime(row.lastSentAt) : '从未发送' }}</span>
        </template>
        <template #cell-actions="{ row }">
          <div class="row-actions">
            <button class="link-btn" type="button" @click="openEdit(row)">编辑</button>
            <button class="link-btn" type="button" @click="openTestSend(row)">测试发送</button>
            <button class="link-btn" type="button" @click="handleExecute(row)">立即执行</button>
            <button class="link-btn danger" type="button" @click="handleDeleteRule(row)">删除</button>
          </div>
        </template>
      </DataTable>
      <div class="pager-wrap">
        <Pagination v-model:page="rulePage" v-model:page-size="rulePageSize" :total="ruleTotal" @change="ruleLoad" />
      </div>
    </div>

    <!-- Tab 2：发送记录 -->
    <div v-else class="tab-content">
      <form class="filter-bar" @submit.prevent="logLoad">
        <DictSelect v-model="logQuery.sendStatus" dict-code="SEND_STATUS" placeholder="全部状态" clearable />
        <button class="au-btn-primary" type="submit">查询</button>
      </form>

      <DataTable :loading="logLoading" :error="logError" :columns="logColumns" :data="logRows" empty-text="暂无发送记录"
        @retry="logLoad">
        <template #cell-channelCode="{ row }">{{ channelDict.labelOf(row.channelCode) || row.channelCode }}</template>
        <template #cell-sendStatus="{ row }">
          <StatusTag :theme="sendStatusTheme(row.sendStatus)">
            {{ sendStatusDict.labelOf(row.sendStatus) || row.sendStatus }}
          </StatusTag>
        </template>
        <template #cell-sentAt="{ row }">
          <span class="cell-mono">{{ formatDateTime(row.sentAt) }}</span>
        </template>
      </DataTable>
      <div class="pager-wrap">
        <Pagination v-model:page="logPage" v-model:page-size="logPageSize" :total="logTotal" @change="logLoad" />
      </div>
    </div>

    <!-- 规则编辑弹窗 -->
    <Modal v-model:open="showRuleModal" :title="editingRuleId ? '编辑规则' : '新建规则'" width="640px">
      <div class="form-grid">
        <FormItem label="规则名称" required>
          <input v-model="ruleForm.ruleName" class="form-input" placeholder="如 到期前 7 天短信提醒" />
        </FormItem>
        <FormItem label="产品范围">
          <input v-model="ruleForm.productScope" class="form-input" placeholder="ALL 或产品ID" />
        </FormItem>
        <FormItem label="提前天数">
          <input v-model="ruleForm.daysBefore" class="form-input" type="number" min="0" />
        </FormItem>
        <FormItem label="提醒对象">
          <DictSelect v-model="ruleForm.targetType" dict-code="REMINDER_TARGET" placeholder="请选择" />
        </FormItem>
        <FormItem label="提醒渠道（逗号分隔）">
          <input v-model="ruleForm.channels" class="form-input" placeholder="SMS,APP_PUSH" />
        </FormItem>
        <FormItem label="提醒频率">
          <DictSelect v-model="ruleForm.freqType" dict-code="REMINDER_FREQ" placeholder="请选择" />
        </FormItem>
        <FormItem label="启用状态">
          <select v-model="ruleForm.enabledFlag" class="form-input">
            <option value="TRUE">启用</option>
            <option value="FALSE">禁用</option>
          </select>
        </FormItem>
        <FormItem label="内容模板" class="full">
          <textarea v-model="ruleForm.contentTemplate" class="form-input" rows="3"
            placeholder="如：尊敬的用户，您的产品将于{date}到期，请及时处理"></textarea>
        </FormItem>
      </div>
      <template #footer>
        <button class="au-btn-ghost" type="button" @click="showRuleModal = false">取消</button>
        <button class="au-btn-primary" type="button" :disabled="submitting" @click="handleSaveRule">
          {{ submitting ? '保存中…' : '保存' }}
        </button>
      </template>
    </Modal>

    <!-- 测试发送弹窗 -->
    <Modal v-model:open="showTestModal" title="测试发送" width="420px">
      <FormItem label="测试手机号" required>
        <input v-model="testMobile" class="form-input" placeholder="13800138000" />
      </FormItem>
      <template #footer>
        <button class="au-btn-ghost" type="button" @click="showTestModal = false">取消</button>
        <button class="au-btn-primary" type="button" :disabled="submitting" @click="handleTestSend">
          {{ submitting ? '发送中…' : '发送' }}
        </button>
      </template>
    </Modal>
  </div>
</template>

<style scoped>
.remind-view {
  padding: 32px 36px 40px;
  max-width: 1400px;
}



.tab-content {
  margin-top: 20px;
}

.filter-bar {
  display: flex;
  gap: 10px;
  margin-bottom: 12px;
  flex-wrap: wrap;
}

.filter-input {
  height: 34px;
  padding: 0 12px;
  border: 1px solid var(--border, rgba(124, 92, 220, 0.16));
  border-radius: 6px;
  background: var(--bg-panel, #fff);
  font-size: 13px;
  color: var(--text-primary, #23202e);
  outline: none;
  font-family: inherit;
}

.cell-channels {
  font-size: 11.5px;
  color: var(--text-secondary, #5a5a7a);
}

.cell-mono {
  font-variant-numeric: tabular-nums;
  color: var(--text-secondary, #5a5a7a);
  font-size: 11.5px;
}

.row-actions {
  display: flex;
  gap: 10px;
  flex-wrap: wrap;
}

.link-btn {
  border: 0;
  background: transparent;
  padding: 0;
  font-size: 12px;
  color: var(--primary, #6c5ce7);
  cursor: pointer;
  font-family: inherit;
}

.link-btn.danger {
  color: #dc2626;
}

.pager-wrap {
  display: flex;
  justify-content: flex-end;
  padding-top: 16px;
}

.form-grid {
  display: grid;
  grid-template-columns: 1fr 1fr;
  gap: 16px;
}

.form-grid .full {
  grid-column: 1 / -1;
}

.form-input {
  width: 100%;
  height: 36px;
  padding: 0 12px;
  border: 1px solid var(--border, rgba(124, 92, 220, 0.16));
  border-radius: 6px;
  background: var(--bg-panel, #fff);
  color: var(--text-primary, #23202e);
  font-size: 13px;
  outline: none;
  box-sizing: border-box;
  font-family: inherit;
}

textarea.form-input {
  height: auto;
  padding: 8px 12px;
  resize: vertical;
  line-height: 1.5;
}
</style>
