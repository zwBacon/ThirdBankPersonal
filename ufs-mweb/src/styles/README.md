# styles/ 目录说明

**本目录当前为空**，保留用途如下。

## 1. 现有 CSS 归属

所有现有样式文件位于 `src/assets/`，**本轮改造未迁移、未修改**：

| 文件                              | 用途                                 |
| --------------------------------- | ------------------------------------ |
| `src/assets/base.css`             | Vue 官方模板基础样式                 |
| `src/assets/main.css`             | 全局重置 + 极光背景 `glow-orbs`      |
| `src/assets/styles/variables.css` | 设计变量（`--primary`、`--dark` 等） |
| `src/assets/styles/aurum.css`     | AURUM 页面骨架（`au-*` 类）          |
| `src/assets/logo.svg`             | 项目图标                             |

## 2. 未来新增样式落位规则

- 新增全局设计变量：新建 `src/styles/tokens.css`
- 新增动画/过渡：新建 `src/styles/motion.css`
- 禁止修改上述 4 个定稿 CSS 文件

## 3. 页面级样式规则

- 页面局部 `<style scoped>` 允许保留
- 优先复用 `aurum.css` 中 `au-*` 类（表格、分页、按钮、KPI、Tab、面包屑等 80% 场景已覆盖）
- 严禁修改 `.au-*` 全局类来适配单个页面

## 4. 类名规范

- 全局骨架类：`au-{block}`（如 `au-table`、`au-btn-primary`）
- 页面局部类：`{pageName}-{element}`（如 `product-table`、`change-row`）
