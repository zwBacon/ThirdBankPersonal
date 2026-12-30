## 第四章 后端服务架构

### 4.1 服务清单

| 服务                | 启动类                  | 端口   | 职责                    |
| ----------------- | -------------------- | ---- | --------------------- |
| gateway-service   | GatewayApplication   | 4080 | 路由、认证、权限校验、上下文注入、访问日志 |
| iam-service       | IamApplication       | 4081 | 登录、令牌、密码、会话           |
| config-service    | ConfigApplication    | 4082 | 平台服务中心：组织权限 + 平台能力    |
| product-service   | ProductApplication   | 4083 | 产品中心                  |
| deposit-service   | DepositApplication   | 4084 | 存款中心                  |
| marketing-service | MarketingApplication | 4085 | 营销中心                  |
| report-service    | ReportApplication    | 4086 | 监管报送                  |
| batch-service     | BatchApplication     | 4087 | 批量调度平台                |

**iam-core**：公共 jar，不作为独立服务部署。

### 4.2 配置中心内部结构

配置中心是全局平台服务中心，内部分为两个自治模块：

```
com.target.ydbank.config.org        机构、部门、岗位、角色、用户、菜单、权限
com.target.ydbank.config.platform   审批、文件、字典、参数、工作日
```

- API 前缀分离：`/config/org/**`、`/config/platform/**`
- Feign 契约按模块分包
- `platform` 模块禁止依赖 `org` 模块的实现类，仅可依赖其对外契约
- `platform` 模块禁止读写任何业务模块的数据表

### 4.3 包路径规范

统一根路径 `com.target.ydbank.<服务名>`，分层如下：

```
controller   接口层，参数校验与响应封装
service      业务编排
domain       领域逻辑与状态流转
mapper       数据访问
entity       持久化对象
dto          请求与响应对象
convert      对象转换
feign        对外契约与远程调用
config       配置类
```

### 4.4 依赖方向

```
业务服务（product / deposit / marketing / report / batch）
        ↓ 仅通过 Feign 契约
config-service（org / platform）、iam-service
        ↓
iam-core
```

禁止反向依赖，禁止业务服务之间直连数据库。

### 4.5 iam-core 内容
统一响应体、错误码枚举、业务异常体系、审计字段基类、雪花 ID 生成、业务编号生成、`module_code` 上下文、数据范围拦截器、金额与利率工具、日期与工作日工具、平台能力引擎抽象、通用注解、日志与 traceId 工具。
