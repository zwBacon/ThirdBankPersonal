<script setup lang="ts">
import { computed, onMounted, reactive, ref } from 'vue'
import { orgApi, type SysOrgReference, type SysOrgVO } from '@/configservice/api/org'
import StandardListPage from '@/common/templates/StandardListPage.vue'
import StandardFormPage from '@/common/templates/StandardFormPage.vue'
import type { FormRules } from '@/common/templates/types'
import {
  YdAddButton,
  YdConfirmDialog,
  YdDialog,
  YdNumberInput,
  YdRadioGroup,
  YdSelect,
  YdTag,
  YdTextarea,
  YdTreeSelect,
  type SelectOption,
  type SelectValue,
  type TreeNode,
} from '@/common/components'
import { formatDateTime, isEnabled, statusText } from '@/common/utils/format'
import { message } from '@/common/utils/message'

/**
 * 机构管理（《配置中心 · 组织结构》8.1）。
 * 内部机构按树形展示，外部机构按平铺分页展示；被引用机构仅可停用。
 */
interface OrgRow extends SysOrgVO {
  depth: number
}

const ORG_TYPE_OPTIONS: SelectOption[] = [
  { label: '内部机构', value: 'INTERNAL' },
  { label: '外部机构', value: 'EXTERNAL' },
]

const STATUS_OPTIONS: SelectOption[] = [
  { label: '启用', value: 'ENABLED' },
  { label: '停用', value: 'DISABLED' },
]

const query = reactive({
  orgType: 'INTERNAL' as SelectValue,
  orgCode: '',
  orgName: '',
  status: null as SelectValue | null,
  pageNum: 1,
  pageSize: 10,
})

const loading = ref(false)
const tree = ref<SysOrgVO[]>([])
const externalRows = ref<SysOrgVO[]>([])
const total = ref(0)

/** 内部机构树扁平化，depth 用于表格缩进 */
const rows = computed<OrgRow[]>(() => {
  if (query.orgType === 'EXTERNAL') {
    return externalRows.value.map((item) => ({ ...item, depth: 0 }))
  }
  const list: OrgRow[] = []
  const walk = (nodes: SysOrgVO[], depth: number) => {
    nodes.forEach((node) => {
      list.push({ ...node, depth })
      walk(node.children ?? [], depth + 1)
    })
  }
  walk(tree.value, 0)
  return list
})

const isExternal = computed(() => query.orgType === 'EXTERNAL')

async function load() {
  loading.value = true
  try {
    if (isExternal.value) {
      const page = await orgApi.external({
        orgCode: query.orgCode || undefined,
        orgName: query.orgName || undefined,
        status: query.status === null ? undefined : String(query.status),
        pageNum: query.pageNum,
        pageSize: query.pageSize,
      })
      externalRows.value = page.records
      total.value = page.total
    } else {
      tree.value = await orgApi.tree({
        orgCode: query.orgCode || undefined,
        orgName: query.orgName || undefined,
        status: query.status === null ? undefined : String(query.status),
      })
      total.value = rows.value.length
    }
  } finally {
    loading.value = false
  }
}

function handleSearch() {
  query.pageNum = 1
  load()
}

function handleReset() {
  query.orgCode = ''
  query.orgName = ''
  query.status = null
  query.pageNum = 1
  load()
}

function handlePageChange(pageNum: number, pageSize: number) {
  query.pageNum = pageNum
  query.pageSize = pageSize
  load()
}

/* ==================== 新增 / 修改 ==================== */
const dialogVisible = ref(false)
const editingId = ref<number | null>(null)
const submitting = ref(false)
const formRef = ref<InstanceType<typeof StandardFormPage> | null>(null)

const form = reactive({
  orgCode: '',
  orgName: '',
  orgType: 'INTERNAL' as SelectValue,
  parentId: null as SelectValue | null,
  sortNo: null as number | null,
  contactName: '',
  contactPhone: '',
  remark: '',
  version: undefined as number | undefined,
})

const formGroups = [{ key: 'base', title: '机构信息' }]

const formRules: FormRules = {
  orgCode: [{ required: true, message: '请输入机构代码' }],
  orgName: [{ required: true, message: '请输入机构名称' }],
  orgType: [{ required: true, message: '请选择机构类型' }],
}

function toTreeNodes(nodes: SysOrgVO[], excludeId: number | null): TreeNode[] {
  return nodes
    .filter((node) => node.id !== excludeId)
    .map((node) => ({
      label: node.orgName,
      value: node.id,
      children: toTreeNodes(node.children ?? [], excludeId),
    }))
}

const parentOptions = computed<TreeNode[]>(() => toTreeNodes(tree.value, editingId.value))

function resetForm() {
  form.orgCode = ''
  form.orgName = ''
  form.orgType = query.orgType
  form.parentId = null
  form.sortNo = null
  form.contactName = ''
  form.contactPhone = ''
  form.remark = ''
  form.version = undefined
}

function openCreate() {
  editingId.value = null
  resetForm()
  dialogVisible.value = true
}

function openEdit(row: OrgRow) {
  editingId.value = row.id
  form.orgCode = row.orgCode
  form.orgName = row.orgName
  form.orgType = row.orgType
  form.parentId = row.parentId
  form.sortNo = row.sortNo
  form.contactName = row.contactName ?? ''
  form.contactPhone = row.contactPhone ?? ''
  form.remark = row.remark ?? ''
  form.version = row.version
  dialogVisible.value = true
}

async function handleSubmit() {
  const result = formRef.value?.validate({
    orgCode: form.orgCode,
    orgName: form.orgName,
    orgType: form.orgType,
  })
  if (!result?.valid) return

  submitting.value = true
  try {
    const payload = {
      orgCode: form.orgCode,
      orgName: form.orgName,
      orgType: String(form.orgType),
      parentId: form.parentId === null ? null : Number(form.parentId),
      sortNo: form.sortNo,
      contactName: form.contactName || undefined,
      contactPhone: form.contactPhone || undefined,
      remark: form.remark || undefined,
      version: form.version,
    }
    if (editingId.value === null) {
      await orgApi.add(payload)
      message.success('机构新增成功')
    } else {
      await orgApi.update(editingId.value, payload)
      message.success('机构修改成功')
    }
    dialogVisible.value = false
    await load()
  } finally {
    submitting.value = false
  }
}

/* ==================== 启停 / 删除 / 引用 ==================== */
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

function toggleStatus(row: OrgRow) {
  if (isEnabled(row.status)) {
    askConfirm('停用机构', `确认停用机构「${row.orgName}」？其下部门与岗位须先停用。`, true, async () => {
      await orgApi.disable(row.id)
      message.success('机构已停用')
      await load()
    })
    return
  }
  askConfirm('启用机构', `确认启用机构「${row.orgName}」？`, false, async () => {
    await orgApi.enable(row.id)
    message.success('机构已启用')
    await load()
  })
}

function removeOrg(row: OrgRow) {
  askConfirm('删除机构', `确认删除机构「${row.orgName}」？被部门、用户或产品引用时不可删除。`, true, async () => {
    await orgApi.remove(row.id)
    message.success('机构已删除')
    await load()
  })
}

const referenceVisible = ref(false)
const referenceLoading = ref(false)
const reference = ref<SysOrgReference | null>(null)
const referenceOrg = ref<OrgRow | null>(null)

async function openReferences(row: OrgRow) {
  referenceOrg.value = row
  reference.value = null
  referenceVisible.value = true
  referenceLoading.value = true
  try {
    reference.value = await orgApi.references(row.id)
  } finally {
    referenceLoading.value = false
  }
}

onMounted(load)
</script>

<template>
  <StandardListPage
    title="机构管理"
    :total="total"
    :page-num="query.pageNum"
    :page-size="query.pageSize"
    :loading="loading"
    :show-pagination="isExternal"
    @search="handleSearch"
    @reset="handleReset"
    @page-change="handlePageChange"
  >
    <template #query>
      <label class="yd-field">
        <span class="yd-field__label">机构类型</span>
        <YdRadioGroup v-model="query.orgType" :options="ORG_TYPE_OPTIONS" @change="handleSearch" />
      </label>
      <label class="yd-field">
        <span class="yd-field__label">机构代码</span>
        <input v-model="query.orgCode" class="yd-control" placeholder="模糊匹配" />
      </label>
      <label class="yd-field">
        <span class="yd-field__label">机构名称</span>
        <input v-model="query.orgName" class="yd-control" placeholder="模糊匹配" />
      </label>
      <label class="yd-field">
        <span class="yd-field__label">状态</span>
        <YdSelect v-model="query.status" :options="STATUS_OPTIONS" clearable placeholder="全部" />
      </label>
    </template>

    <template #actions>
      <YdAddButton v-permission="'CONFIG_ORG_CREATE'" text="新增机构" @click="openCreate" />
    </template>

    <template #table>
      <table class="yd-table">
        <thead>
          <tr>
            <th>机构名称</th>
            <th>机构代码</th>
            <th>机构类型</th>
            <th>上级机构</th>
            <th>层级</th>
            <th>排序</th>
            <th>状态</th>
            <th>更新时间</th>
            <th>操作</th>
          </tr>
        </thead>
        <tbody>
          <tr v-for="row in rows" :key="row.id">
            <td>
              <span :style="{ paddingLeft: `${row.depth * 16}px` }">{{ row.orgName }}</span>
            </td>
            <td>{{ row.orgCode }}</td>
            <td>{{ row.orgType === 'INTERNAL' ? '内部' : '外部' }}</td>
            <td>{{ row.parentName ?? '—' }}</td>
            <td>{{ row.orgLevel }}</td>
            <td>{{ row.sortNo }}</td>
            <td>
              <YdTag :text="statusText(row.status)" :type="isEnabled(row.status) ? 'success' : 'default'" />
            </td>
            <td>{{ formatDateTime(row.updateTime) }}</td>
            <td class="yd-list-page__row-actions">
              <button
                v-permission="'CONFIG_ORG_UPDATE'"
                type="button"
                class="yd-btn yd-btn--text yd-btn--sm"
                @click="openEdit(row)"
              >
                修改
              </button>
              <button
                v-permission="['CONFIG_ORG_ENABLE', 'CONFIG_ORG_DISABLE']"
                type="button"
                class="yd-btn yd-btn--text yd-btn--sm"
                @click="toggleStatus(row)"
              >
                {{ isEnabled(row.status) ? '停用' : '启用' }}
              </button>
              <button
                v-permission="'CONFIG_ORG_DELETE'"
                type="button"
                class="yd-btn yd-btn--text yd-btn--sm"
                @click="removeOrg(row)"
              >
                删除
              </button>
              <button
                v-permission="'CONFIG_ORG_REFERENCE'"
                type="button"
                class="yd-btn yd-btn--text yd-btn--sm"
                @click="openReferences(row)"
              >
                引用关系
              </button>
            </td>
          </tr>
          <tr v-if="rows.length === 0">
            <td colspan="9" class="yd-list-page__empty-cell">暂无数据</td>
          </tr>
        </tbody>
      </table>
    </template>
  </StandardListPage>

  <YdDialog v-model:visible="dialogVisible" :title="editingId === null ? '新增机构' : '修改机构'" :width="620" :show-footer="false">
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
            <span class="yd-field__label">机构代码<span class="yd-field__required">*</span></span>
            <input v-model="form.orgCode" class="yd-control" :disabled="editingId !== null" placeholder="全局唯一，创建后不可修改" />
          </label>
          <label class="yd-field">
            <span class="yd-field__label">机构名称<span class="yd-field__required">*</span></span>
            <input v-model="form.orgName" class="yd-control" placeholder="请输入机构名称" />
          </label>
          <label class="yd-field">
            <span class="yd-field__label">机构类型<span class="yd-field__required">*</span></span>
            <YdRadioGroup v-model="form.orgType" :options="ORG_TYPE_OPTIONS" :disabled="editingId !== null" />
          </label>
          <label class="yd-field">
            <span class="yd-field__label">上级机构</span>
            <YdTreeSelect v-model="form.parentId" :data="parentOptions" clearable placeholder="为空表示根机构" />
            <span class="yd-field__desc">仅内部机构可指定上级机构</span>
          </label>
          <label class="yd-field">
            <span class="yd-field__label">排序号</span>
            <YdNumberInput v-model="form.sortNo" :min="0" placeholder="数值越小越靠前" />
          </label>
          <label class="yd-field">
            <span class="yd-field__label">联系人</span>
            <input v-model="form.contactName" class="yd-control" placeholder="外部机构补充" />
          </label>
          <label class="yd-field">
            <span class="yd-field__label">联系电话</span>
            <input v-model="form.contactPhone" class="yd-control" placeholder="外部机构补充" />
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

  <YdDialog v-model:visible="referenceVisible" title="机构引用关系" :width="680" :show-footer="false">
    <div v-if="referenceLoading" class="yd-reference__loading">加载中…</div>
    <div v-else class="yd-reference">
      <p class="yd-reference__title">机构：{{ referenceOrg?.orgName }}</p>
      <section v-for="group in [
        { key: 'depts', label: '引用部门', items: reference?.depts ?? [] },
        { key: 'users', label: '引用用户', items: reference?.users ?? [] },
        { key: 'products', label: '引用产品', items: reference?.products ?? [] },
      ]" :key="group.key" class="yd-reference__group">
        <h4 class="yd-reference__group-title">{{ group.label }}（{{ group.items.length }}）</h4>
        <ul v-if="group.items.length > 0" class="yd-reference__list">
          <li v-for="item in group.items" :key="`${group.key}-${item.refId}`">
            {{ item.refName }}（{{ item.refCode }}）
          </li>
        </ul>
        <p v-else class="yd-reference__empty">无</p>
      </section>
    </div>
  </YdDialog>
</template>

<style scoped>
.yd-list-page__row-actions {
  display: flex;
  flex-wrap: wrap;
  gap: 2px;
  white-space: nowrap;
}

.yd-list-page__empty-cell {
  padding: 28px 0;
  color: var(--yd-text-tertiary);
  text-align: center;
}

.yd-reference {
  display: flex;
  flex-direction: column;
  gap: 12px;
}

.yd-reference__title {
  font-weight: 600;
}

.yd-reference__group {
  border: 1px solid var(--yd-border-light);
  border-radius: var(--yd-radius);
  padding: 10px 12px;
}

.yd-reference__group-title {
  margin-bottom: 6px;
  font-size: 13px;
  font-weight: 600;
}

.yd-reference__list {
  margin: 0;
  padding-left: 18px;
  color: var(--yd-text-secondary);
}

.yd-reference__empty,
.yd-reference__loading {
  color: var(--yd-text-tertiary);
  font-size: 12px;
}
</style>
