## 第三章 技术选型

### 3.1 后端

| 类别      | 技术                    | 版本             |
| ------- | --------------------- | -------------- |
| 语言      | JDK                   | 21             |
| 基础框架    | Spring Boot           | 3.2.x          |
| 微服务     | Spring Cloud          | 2023.0.x       |
| 注册与配置   | Nacos                 | 2.x            |
| 服务调用    | OpenFeign             | 随 Spring Cloud |
| 网关      | Spring Cloud Gateway  | 随 Spring Cloud |
| 安全      | Spring Security + JWT | 随 Spring Boot  |
| 持久层     | MyBatis-Plus          | 3.5.x          |
| 数据库     | PostgreSQL            | 15+            |
| 缓存      | Redis                 | 7.x            |
| 对象存储    | MinIO                 | 最新稳定版          |
| 数据库版本管理 | Flyway                | 10.x           |
| 分布式调度   | XXL-Job               | 2.4.x          |
| 消息中间件   | Kafka                 | 第二阶段接入         |
| 日志检索    | Elasticsearch         | 第二阶段接入         |

Spring Boot、Spring Cloud、JDK 三者版本必须严格对齐，禁止跨版本混用。

### 3.2 前端
Vue 3.4+、TypeScript 5、Vite 5、Pinia、自研控件库。

### 3.3 全局禁用项
- 禁止使用 `double` / `float` 参与金额、利率运算。
- 禁止绕过 Flyway 手工变更数据库结构。
- 禁止跨服务直连对方数据库。
- 禁止在代码中以用户名字符串判定超级管理员。
- 禁止运行时执行用户自定义 SQL。
