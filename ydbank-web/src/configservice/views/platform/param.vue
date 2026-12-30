<script setup lang="ts">
import { onMounted, reactive, ref } from 'vue'
import { paramApi, type ParamVO } from '@/configservice/api/param'
import { MODULE_OPTIONS } from '@/configservice/constant/modules'
import StandardListPage from '@/common/templates/StandardListPage.vue'
import StandardFormPage from '@/common/templates/StandardFormPage.vue'
import type { FormRules } from '@/common/templates/types'
import {
  YdDialog,
  YdSelect,
  YdTag,
  YdTextarea,
  type SelectValue,
} from '@/common/components'
import { message } from '@/common/utils/message'

/**
 * 参数管理（《平台能力》9.4）。
 * 参数键不可改、值可改，变更留审计；只读参数（editableFlag=0）不可编辑。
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

const query = reactive({
  moduleCode: props.moduleCode as SelectValue,
})

const loading = ref(false)
const rows = ref<ParamVO[]>([])

async function load() {
  loading.value = true
  try {
    rows.value = await paramApi.list(query.moduleCode === null ? undefined : String(query.moduleCode))
  } finally {
    loading.value = false
  }
}

/* ==================== 修改参数值 ==================== */
const dialogVisible = ref(false)
const editing = ref<ParamVO | null>(null)
const submitting = ref(false)
const formRef = ref<InstanceType<typeof StandardFormPage> | null>(null)

const form = reactive({ paramValue: '' })

const formGroups = [{ key: 'base', title: '参数值' }]

const formRules: FormRules = {
  paramValue: [{ required: true, message: '请输入参数值' }],
}

function openEdit(row: ParamVO) {
  editing.value = row
  form.paramValue = row.paramValue
  dialogVisible.value = true
}

async function handleSubmit() {
  const result = formRef.value?.validate({ paramValue: form.paramValue })
  if (!result?.valid || !editing.value) return

  submitting.value = true
  try {
    await paramApi.update(editing.value.id, form.paramValue, editing.value.version)
    message.success('参数值已保存')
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
    title="参数管理"
    :total="rows.length"
    :loading="loading"
    :show-pagination="false"
    @search="load"
    @reset="load"
  >
    <template #query>
      <label v-if="showModuleSelect" class="yd-field">
        <span class="yd-field__label">所属模块</span>
        <YdSelect v-model="query.moduleCode" :options="MODULE_OPTIONS" @change="load" />
      </label>
    </template>

    <template #table>
      <table class="yd-table">
        <thead>
          <tr>
            <th>参数键</th>
            <th>参数名称</th>
            <th>参数值</th>
            <th>默认值</th>
            <th>可修改</th>
            <th>状态</th>
            <th>备注</th>
            <th>操作</th>
          </tr>
        </thead>
        <tbody>
          <tr v-for="row in rows" :key="row.id">
            <td>{{ row.paramKey }}</td>
            <td>{{ row.paramName }}</td>
            <td class="yd-param__value">{{ row.paramValue }}</td>
            <td>{{ row.defaultValue ?? '—' }}</td>
            <td>{{ row.editableFlag === 1 ? '是' : '否' }}</td>
            <td>
              <YdTag :text="row.status === 'ENABLED' ? '启用' : '停用'" :type="row.status === 'ENABLED' ? 'success' : 'default'" />
            </td>
            <td>{{ row.remark ?? '—' }}</td>
            <td>
              <button
                v-permission="'CONFIG_PLATFORM_PARAM_UPDATE'"
                type="button"
                class="yd-btn yd-btn--text yd-btn--sm"
                :disabled="row.editableFlag !== 1"
                @click="openEdit(row)"
              >
                修改
              </button>
            </td>
          </tr>
          <tr v-if="rows.length === 0">
            <td colspan="8" class="yd-list-page__empty-cell">暂无数据</td>
          </tr>
        </tbody>
      </table>
    </template>
  </StandardListPage>

  <YdDialog v-model:visible="dialogVisible" title="修改参数值" :width="620" :show-footer="false">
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
            <span class="yd-field__label">参数键</span>
            <input class="yd-control" :value="editing?.paramKey" disabled />
            <span class="yd-field__desc">参数键不可修改</span>
          </label>
          <label class="yd-field">
            <span class="yd-field__label">参数值<span class="yd-field__required">*</span></span>
            <YdTextarea v-model="form.paramValue" :rows="4" :maxlength="2000" show-count placeholder="请输入参数值" />
            <span v-if="editing?.valueOptions" class="yd-field__desc">可选值：{{ editing.valueOptions }}</span>
          </label>
          <label class="yd-field">
            <span class="yd-field__label">备注</span>
            <span class="yd-field__desc">{{ editing?.remark ?? '—' }}</span>
          </label>
        </div>
      </template>
    </StandardFormPage>
  </YdDialog>
</template>

<style scoped>
.yd-list-page__empty-cell {
  padding: 28px 0;
  color: var(--yd-text-tertiary);
  text-align: center;
}

.yd-param__value {
  max-width: 320px;
  overflow-wrap: anywhere;
}
</style>
