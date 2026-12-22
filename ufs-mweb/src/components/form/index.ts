// [新增] 17 种 FieldType 组件统一出口
// 来源：FEATURE_CONFIG_CONTRACT v1.0.2 §1
// 供 Schema 引擎（批 3）与业务页面直接按 type 引用

// FieldType=text
export { default as TextInput } from './TextInput.vue'
// FieldType=textarea
export { default as TextareaInput } from './TextareaInput.vue'
// FieldType=amount（复用已存在）
export { default as AmountInput } from '@/components/AmountInput.vue'
// FieldType=rate
export { default as RateInput } from './RateInput.vue'
// FieldType=percent
export { default as PercentInput } from './PercentInput.vue'
// FieldType=integer
export { default as IntegerInput } from './IntegerInput.vue'
// FieldType=date（复用已存在）
export { default as DatePicker } from '@/components/DatePicker.vue'
// FieldType=datetime
export { default as DateTimePicker } from './DateTimePicker.vue'
// FieldType=select（复用已存在，已扩展 parentCode / groupBy）
export { default as DictSelect } from '@/components/DictSelect.vue'
// FieldType=multiSelect
export { default as MultiSelect } from './MultiSelect.vue'
// FieldType=radio
export { default as RadioGroup } from './RadioGroup.vue'
// FieldType=switch
export { default as SwitchInput } from './SwitchInput.vue'
// FieldType=readonly
export { default as ReadonlyField } from './ReadonlyField.vue'
export type { ReadonlyFormat } from './ReadonlyField.vue'
// FieldType=array
export { default as ArrayField } from './ArrayField.vue'
// FieldType=file
export { default as FileUpload } from './FileUpload.vue'
// FieldType=image
export { default as ImageUpload } from './ImageUpload.vue'
// FieldType=richtext（降级 textarea）
export { default as RichTextArea } from './RichTextArea.vue'

// 通用下拉（非 FieldType，保留兼容）
export { default as SelectInput } from '@/components/SelectInput.vue'
