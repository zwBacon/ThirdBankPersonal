## 附录 A 数据模型

### A.1 组织权限域

| 实体 | 关系 |
|---|---|
| sys_org 机构 | 自关联树；1—N sys_dept |
| sys_dept 部门 | N—1 sys_org；1—N sys_position |
| sys_position 岗位 | N—1 sys_dept；N—1 sys_role |
| sys_role 角色 | 1—N sys_user_role |
| sys_user 用户 | N—1 org / dept / position |
| sys_user_role 用户附加角色 | N—1 sys_user，N—1 sys_role |
| sys_module 模块 | 1—N sys_menu，1—N sys_permission |
| sys_menu 菜单 | 自关联树；N—1 sys_module |
| sys_permission 权限资源 | N—1 sys_module，N—1 sys_menu |
| sys_role_menu / sys_role_permission / sys_role_module | 角色授权关联表 |

### A.2 平台能力域（均含 module_code）

| 实体 | 关系 |
|---|---|
| plt_approval_flow 审批流模板 | 1—N plt_approval_node |
| plt_approval_node 节点 | N—1 plt_approval_flow |
| plt_approval_instance 审批实例 | N—1 业务对象；保存节点快照 |
| plt_approval_task 审批任务 | N—1 plt_approval_instance |
| plt_approval_history 审批历史 | N—1 plt_approval_instance |
| plt_approval_delegate 审批委托 | 委托人与被委托人 |
| plt_file 文件 | 1—N plt_file_version，1—N plt_file_biz |
| plt_file_biz 业务关联 | biz_type + biz_id |
| plt_dict_type / plt_dict_item | 1—N |
| plt_param 参数 | 按 module_code + param_key 唯一 |
| plt_calendar 工作日 | module_code + date 唯一 |

### A.3 产品域

| 实体 | 关系 |
|---|---|
| prd_type 产品类型 | 1—N prd_field_def，1—N prd_attach_type |
| prd_field_def 字段定义 | 带版本 |
| prd_attach_type 附件类型 | 按产品类型配置 |
| prd_template 产品模板 | 预填字段值 |
| prd_catalog 产品目录 | 自关联树 |
| prd_product 产品主表 | 1—N prd_product_ext，1—N prd_product_channel |
| prd_product_version 产品版本 | N—1 prd_product |
| prd_doc_template 文档模板 | 1—N prd_doc_placeholder |
| prd_gen_batch 生成批次 | 1—N prd_gen_detail |


## 附录 B 状态机

### B.1 产品状态

```
草稿 → 申报待审 → 申报通过 → 发行补充中 → 发行待审 → 发行通过 → 已上架 → 已下架 → 到期
```

分支：
- 申报拒绝 → 草稿
- 发行拒绝 → 发行补充中
- 无可用审批模板 → 待审批（台账可手动提交）
- 已上架发起变更 → 变更审批中 → 变更生效（回到已上架，版本递增）

### B.2 审批实例状态

```
待提交 → 审批中 → 通过 / 拒绝 / 超时退回 / 终止
```

### B.3 审批任务状态

```
待审批 → 通过 / 拒绝 / 退回 / 超时退回 / 已转办
```

### B.4 文件生成批次状态

```
待执行 → 执行中 → 全部成功 / 部分成功 / 全部失败
部分成功 → 续生成 → 全部成功
```