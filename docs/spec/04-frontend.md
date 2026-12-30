## 第五章 前端架构

### 5.1 基础控件清单

下拉框、日期、文本域、多选框、Radio、Checkbox、时间、日期范围、时间范围、文件上传、新增按钮、删除按钮、修改按钮（三类按钮均兼容纯图标形态）、金额输入框、数字输入框、树形选择器、日历、分页选择器、提示框、确认弹窗、进度条、倒计时、标签、对话框、加载状态、步骤条、Timeline、空状态、滑块、InputTag。

**控件的 props / emits 必须有完整 TS 类型定义并导出**

### 5.2 目录结构

```
src/common/components/   公共组件
src/common/api/          公共 API 方法
src/common/assets/       公共静态资源
src/common/styles/       公共样式
src/common/utils/        公共工具方法

src/configservice/       配置中心
src/iamservice/          身份认证
src/productservice/      产品中心
src/depositservice/      存款中心
src/marketingservice/    营销中心
src/reportservice/       监管报送
src/batchservice/        批量调度
```

模块内部固定目录：`views`（页面）、`components`（组件）、`api`（接口）、`assets`（资源）、`constant`（常量）、`router`（路由）、`styles`（样式）、`utils`（工具）。

其余可复用内容一律置于 `src/common/` 下。

### 5.3 页面模板
沉淀两类标准模板，所有页面基于模板生成：
- **标准列表页**：查询区 + 操作区 + 表格 + 分页
- **标准表单页**：分组表单 + 校验 + 暂存 + 提交

### 5.4 路由与鉴权
- 登录后由后端返回菜单树，前端据此生成动态路由。
- 直接输入 URL 访问未授权页面必须拦截并跳转提示页。
- 按钮级权限通过权限指令控制显隐。
- 前端权限控制仅为体验优化，后端必须独立校验。
