# 极运智能物流平台 — 功能模块流程图

> 依据当前代码整理（2026-12-13）。所有节点、阈值、枚举值均来自源码，图中标注的相对路径可在仓库内直接定位。
> 渲染方式：GitHub / VS Code Markdown Preview Mermaid / Typora 均支持下列 Mermaid 图。

## 目录

| 章节 | 模块 | 内容 |
| --- | --- | --- |
| [0](#0-系统总览与服务拓扑) | 全局 | 服务拓扑与请求入口 |
| [1](#1-网关-jiyun-gateway) | jiyun-gateway | 统一鉴权过滤链、网关级异常处理 |
| [2](#2-管理后台-jiyun-admin) | jiyun-admin | 登录认证、工单状态机、操作日志、用户与角色、权限快照 |
| [3](#3-订单-jiyun-order) | jiyun-order | 订单/包裹双状态机、创建、Excel 导入、称重、状态回填 |
| [4](#4-仓储-jiyun-warehouse) | jiyun-warehouse | 库存原子增减、入库质检、分拣任务、绩效评分 |
| [5](#5-物联网-jiyun-iot) | jiyun-iot | 设备生命周期、环境上报、告警引擎、告警处理、OTA、MQTT 桥接 |
| [6](#6-物流配送-jiyun-logistics) | jiyun-logistics | 车辆/骑手、路径规划三算法、派单、配送生命周期、轨迹、电子面单 |
| [7](#7-跨切面流程-jiyun-common) | jiyun-common | 单一会话体系、数据权限判定、服务间鉴权、统一返回码 |
| [8](#8-端到端全链路) | 全平台 | 客户下单 → 签收 全链路时序 |

---

## 0. 系统总览与服务拓扑

```mermaid
flowchart LR
    subgraph CLIENT["使用方"]
        UI["jiyun-ui 管理后台<br/>Vue3 + Element Plus"]
        CUI["客户端下单页<br/>用 customer 角色账号登录"]
        DEV["IoT 设备<br/>STM32 / 称重RFID / 分拣机 / OLED"]
    end

    GW["jiyun-gateway<br/>:33330<br/>统一鉴权 + 异常处理"]

    subgraph SVC["微服务（Nacos 注册发现）"]
        ADMIN["jiyun-admin<br/>:33331<br/>jiyun-system 库"]
        WH["jiyun-warehouse<br/>:33332<br/>jiyun-warehourse 库"]
        IOT["jiyun-iot<br/>:33333<br/>jiyun-iot 库"]
        ORD["jiyun-order<br/>:33334<br/>jiyun-order 库"]
        LOG["jiyun-logistics<br/>:33335<br/>jiyun-logistics 库"]
    end

    NACOS["Nacos<br/>注册中心 + 配置中心"]
    REDIS["Redis<br/>Sa-Token 会话 / 序列号 / 告警窗口"]
    MYSQL["MySQL<br/>按域分库"]
    EMQX["EMQX (MQTT)<br/>iot.mqtt.enabled 默认 false"]

    UI -->|"/api 代理"| GW
    CUI --> GW
    GW -->|"/sys /work"| ADMIN
    GW -->|"/wms"| WH
    GW -->|"/iot"| IOT
    GW -->|"/order"| ORD
    GW -->|"/logistics"| LOG
    DEV -.->|"HTTP 回调 / MQTT"| EMQX
    IOT -->|"指令下发"| EMQX
    EMQX -->|"设备上报"| IOT

    ADMIN -.->|"Feign + Same-Token（不经网关）"| WH
    WH -.->|"/iot/command/publish"| IOT
    WH -.->|"/order/parcel/internal"| ORD
    ORD -.->|"/logistics/track/internal"| LOG
    ORD -.->|"/work/order/internal/from-customer"| ADMIN
    IOT -.->|"/wms/inbound/report /wms/sort/task"| WH
    IOT -.->|"/work/order/trigger"| ADMIN
    LOG -.->|"/order/parcel/internal/advance"| ORD
    LOG -.->|"/iot/command/publish"| IOT

    SVC --> MYSQL
    SVC --> REDIS
    SVC --> NACOS
```

要点：
- 前端只访问网关 33330；服务间 Feign 走注册中心直连，**不经过网关**，靠 Sa-Token Same-Token 互信。
- 设备回调接口全部在网关白名单内（无登录态），预留后续接入 IoT 时改 Same-Token。

---

## 1. 网关 jiyun-gateway

关键文件：`jiyun-gateway/src/main/resources/application.yml`、`jiyun-gateway/src/main/java/com/jiyun/gateway/configuration/GatewayAuthConfig.java`、`jiyun-gateway/src/main/java/com/jiyun/gateway/handler/GatewayExceptionHandler.java`

### 1.1 统一鉴权过滤链

```mermaid
flowchart TD
    A["请求进入 :33330"] --> B["CorsWebFilter"]
    B --> C["SaReactorFilter<br/>include /**  exclude /favicon.ico"]
    C --> D{"命中白名单?"}
    D -->|是| PASS["放行到目标服务路由"]
    D -->|否| CM{"自助路由<br/>/sys/user/me 或 /sys/user/logout"}
    CM -->|是| CM2["仅 StpKit.SYS_USER.checkLogin<br/>两端共用，不按角色裁"]
    CM -->|否| E{"路径属于客户端路由<br/>/order/customer/** 或<br/>/work/order/my/**"}
    CM2 --> H
    E -->|是| F["读会话快照 UserScope<br/>要求 hasRole(customer)"]
    E -->|否| G["StpKit.SYS_USER.checkLogin<br/>loginType=sys_user 单一会话<br/>再要求不是纯客户账号"]
    F --> H{"校验结果"}
    G --> H
    H -->|通过| PASS
    H -->|NotLoginException| R1["Result.reLogin<br/>code 4011"]
    H -->|NotRole / NotPermission| R2["Result.forbidden<br/>code 4031"]
    H -->|其他异常| R3["Result.fail<br/>code 5001"]
    R1 --> Z["HTTP 200 + Result JSON<br/>前端按码值处理"]
    R2 --> Z
    R3 --> Z
```

员工和客户都是 `sys_user` 的账号、共用同一套会话，所以网关不再按 token 类型分流，而是按会话快照里的
角色裁路由：客户端路由要求持有 `customer` 角色，其余路由拒绝「只挂了 customer 角色」的纯客户账号。
角色判定用 `JiyunSessions.currentUserScope()` 读共享 Redis 里的快照，网关自身不连 `jiyun-system` 库。

白名单清单（`GatewayAuthConfig.WHITE_LIST`）：

| 类别 | 路径 |
| --- | --- |
| 登录 | `/sys/user/login/**`（员工与客户同一入口） |
| 设备回调 | `/wms/inbound/report`、`/wms/sort/task/start`、`/wms/sort/task/finish`、`/wms/sort/task/jam` |
| 设备回调 | `/iot/env/report`、`/iot/device/heartbeat`、`/iot/ota/report` |
| 公开验证 | `/logistics/waybill/verify` |
| 基础 | `/error`、`/actuator/**`、`/favicon.ico` |

### 1.2 网关级异常处理

```mermaid
flowchart TD
    E["下游抛异常 / 路由失败"] --> F["GatewayExceptionHandler<br/>@Order(-2) 优先于默认 -1"]
    F --> G{"响应已提交?"}
    G -->|是| H["rethrow 交给容器"]
    G -->|否| I{"异常类型"}
    I -->|NotFoundException| J1["服务暂不可用"]
    I -->|Timeout / ConnectException| J2["后端服务响应超时"]
    I -->|ResponseStatus 404| J3["请求的资源不存在"]
    I -->|ServiceException| J4["透传业务文案"]
    I -->|其他| J5["系统异常，请联系管理员"]
    J1 --> K["Result.fail 5001 + HTTP 200"]
    J2 --> K
    J3 --> K
    J4 --> K
    J5 --> K
    K --> L{"Jackson 序列化成功?"}
    L -->|否| M["硬编码兜底 JSON"]
    L -->|是| N["写回响应"]
    M --> N
```

---

## 2. 管理后台 jiyun-admin

关键文件：`jiyun-admin/src/main/java/com/jiyun/admin/controller/SysUserController.java`、`service/impl/AuthService.java`、`service/impl/WorkOrderServiceImpl.java`、`domain/enums/WorkOrderAction.java`、`aop/OperLogAspect.java`

### 2.1 登录认证流程（员工与客户同一入口）

```mermaid
flowchart TD
    A["POST /sys/user/login/{type}"] --> B["AuthService.createAuthHandler<br/>context.getBean(type, IAuthTemplate)"]
    B --> C{"Bean 存在?"}
    C -->|否| D["ServiceException<br/>不支持的登录类型"]
    C -->|是| F["UsernamePasswordImpl<br/>查 sys_user by username"]
    F --> H{"用户存在?"}
    H -->|否| I["用户名或密码错误<br/>不区分账号不存在与密码错"]
    H -->|是| J{"BCrypt.checkpw 通过?"}
    J -->|否| I
    J -->|是| K["StpKit.SYS_USER.login(userId)<br/>token-name=Authorization<br/>会话写入共享 Redis"]
    K --> N["UserScopeServiceImpl.resolve(userId)<br/>写快照 jiyunRoleCodes<br/>jiyunDataScope / jiyunWarehouseId"]
    N --> O["返回 token"]
    O --> P["登出 /sys/user/logout<br/>StpKit.SYS_USER"]
```

> 全仓库无验证码逻辑（grep `captcha` 为 0 命中）。会话统一在 `StpKit` 门面类里声明：
> `SYS_USER = StpLogic("sys_user")`，不复用原生 `StpUtil`（loginType=login）。
> 客户与员工都是 `sys_user` 的账号，登录走同一条链路、拿到同一套 token，
> 差别只在登录快照里写进去的角色码：客户是 `customer`，员工是 `admin` / `warehouse_manager` 等岗位码。
> `{type}` 仍然是 Spring bean 名，将来加「手机验证码」「微信授权」只需多一个 `IAuthTemplate` 实现，
> 不需要再拆第二套会话体系。

### 2.2 工单状态机

```mermaid
stateDiagram-v2
    [*] --> PENDING_ASSIGN: CREATE
    PENDING_ASSIGN --> PENDING_PROCESS: ASSIGN
    REJECTED --> PENDING_PROCESS: ASSIGN 重新指派
    PENDING_PROCESS --> PROCESSING: PROCESS
    PROCESSING --> PENDING_REVIEW: SUBMIT
    PENDING_REVIEW --> FINISHED: REVIEW_PASS
    PENDING_REVIEW --> REJECTED: REVIEW_REJECT
    PENDING_ASSIGN --> CLOSED: CLOSE
    PENDING_PROCESS --> CLOSED: CLOSE
    PROCESSING --> CLOSED: CLOSE
    PENDING_REVIEW --> CLOSED: CLOSE
    FINISHED --> CLOSED: CLOSE
    REJECTED --> CLOSED: CLOSE
    CLOSED --> [*]
```

| 状态 | code | 动作 | 允许来源 | 目标 | 角色门槛 |
| --- | --- | --- | --- | --- | --- |
| PENDING_ASSIGN | 0 待分配 | CREATE | 无 | 0 | ADMIN / CUSTOMER_SERVICE / WAREHOUSE_MANAGER |
| PENDING_PROCESS | 1 待处理 | ASSIGN | 0, 6 | 1 | ADMIN / CUSTOMER_SERVICE |
| PROCESSING | 2 处理中 | PROCESS | 1 | 2 | + WAREHOUSE_MANAGER / DEVICE_OPS |
| PENDING_REVIEW | 3 待复核 | SUBMIT | 2 | 3 | + WAREHOUSE_MANAGER / DEVICE_OPS |
| FINISHED | 4 已完成 | REVIEW_PASS | 3 | 4 | ADMIN / CUSTOMER_SERVICE |
| REJECTED | 6 已驳回 | REVIEW_REJECT | 3 | 6 | ADMIN / CUSTOMER_SERVICE |
| CLOSED | 5 已关闭（终态） | CLOSE | 0,1,2,3,4,6 | 5 | + WAREHOUSE_MANAGER / DEVICE_OPS |

状态流转的并发安全实现：

```mermaid
flowchart TD
    A["transition(workOrderId, action, mutator)"] --> B{"工单存在?"}
    B -->|否| C["工单不存在或者已被删除"]
    B -->|是| D{"action.transition(currentStatus) 允许?"}
    D -->|否| E["当前状态不允许该操作"]
    D -->|是| F["执行可选 mutator<br/>复核写 reviewerId / reviewTime / finishedAt"]
    F --> G["CAS 条件更新<br/>UPDATE ... WHERE id=? AND status=fromStatus"]
    G --> H{"影响行数 == 1?"}
    H -->|否| I["工单状态已被其他操作变更 → 回滚"]
    H -->|是| J["写 work_order_flow<br/>action / fromStatus / toStatus / 操作人<br/>无会话记为 系统"]
```

### 2.3 工单三种创建入口

```mermaid
flowchart TD
    subgraph IN1["入口1 人工创建"]
        A1["POST /work/order<br/>@SaCheckRole ADMIN 或 CS 或 WM（mode=OR）"]
    end
    subgraph IN2["入口2 规则自动创建（IoT 紧急告警）"]
        B1["POST /work/order/trigger<br/>登录态 或 Same-Token"] --> B2["WorkRuleServiceImpl.matchRules(facts)"]
        B2 --> B3["SpEL 受限求值 SimpleEvaluationContext<br/>求值异常按 false 处理"]
        B3 --> B4{"命中规则?"}
        B4 -->|否| B5["返回空列表"]
        B4 -->|是| B6{"规则含 printLabel?"}
        B6 -->|是| B7["仅记日志<br/>实际打标由 STM32 侧处理"]
        B6 -->|否| B8["pickAssignee(autoAssignRole)<br/>取该角色在途单（status 小于 4）最少者"]
        B7 --> B8
    end
    subgraph IN3["入口3 客户投诉"]
        C1["POST /order/customer/{id}/complaint<br/>校验订单归属"] --> C2["Feign → POST /work/order/internal/from-customer<br/>Same-Token"]
        C2 --> C3["固定 woType=4 / bizType=ORDER / 带 customerId"]
    end
    IN1 --> D["createWorkOrder → status PENDING_ASSIGN(0)"]
    B8 --> D
    IN3 --> D
    D --> E{"已选到处理人?"}
    E -->|是| F["立即 doAssign → 待处理(1)"]
    E -->|否| G["保持待分配(0)"]
```

客户侧只读：`GET /work/order/my`、`GET /work/order/my/{id}`，`@SaCheckRole(customer)` 准入，
按当前 `sys_user.id` 过滤 `work_order.customer_id`，越权查他人 → 「无权查看他人的工单」。

### 2.4 操作日志（注解 + AOP + 异步）

```mermaid
flowchart TD
    A["方法标注 @OperLog"] --> B["OperLogAspect @Around"]
    B --> C["填充 module / type / content / method"]
    C --> D["fillRequestInfo<br/>requestUrl / 客户端IP / buildParamJson<br/>跳过 ServletRequest 与 MultipartFile<br/>AuthDTO 仅记 principal 掩码密码<br/>参数截断 2000 字符"]
    D --> E["joinPoint.proceed()"]
    E --> F{"执行结果"}
    F -->|成功| G["status = true"]
    F -->|异常| H["status = false<br/>errorMsg 截断 490 后 rethrow"]
    G --> I["finally: fillOperator"]
    H --> I
    I --> J{"已登录 sys_user?"}
    J -->|是| K["取 sys_user 操作人<br/>员工与客户同表"]
    J -->|否| M["留空（如登录失败）"]
    K --> N["SysOperLogServiceImpl.saveLog<br/>@Async operLogExecutor"]
    M --> N
    N --> O["INSERT sys_oper_log<br/>不阻塞主业务"]
```

### 2.5 客户账号的开通方式

客户不再有独立表和独立注册入口：管理员在「系统管理-用户」里建账号并勾选「客户」角色即可。

```mermaid
flowchart TD
    A["管理端 POST /sys/user<br/>@SaCheckRole ADMIN"] --> B["SysUserServiceImpl.addSysUser"]
    B --> C["BCrypt hash cost 10"]
    C --> D["INSERT sys_user<br/>id_card / warehouse_id 留空"]
    D --> E["按 roles 批量 INSERT sys_user_role<br/>挂 customer 角色"]
    E --> F["客户用 /sys/user/login/username 登录<br/>拿到与其它账号同一套 token"]
    F --> G["客户能力：下单 / 查自己的订单<br/>提交投诉 / 只读自己的工单"]

    H["改角色 / 换绑仓库<br/>PUT /sys/user"] --> I["userScopeService.refreshSession<br/>重算会话快照，免重新登录"]
```

> 迁移脚本见 `database/upgrade/2026-12-13-customer-into-sys-user.sql`：
> 存量 `customer` 行按原 id 平移到 `sys_user`，因此 `order.customer_id`、`work_order.customer_id`
> 的历史值不用重算；`customer` 独有的 `role`（个人/学生/商家）、`avatar`、`birthday`、
> `wechat_unionid`、`remark` 字段随表一起废弃。

---

## 3. 订单 jiyun-order

关键文件：`jiyun-order/src/main/java/com/jiyun/order/domain/enums/OrderAction.java`、`domain/enums/OrderStatus.java`、`domain/enums/ParcelAction.java`、`service/impl/OrderServiceImpl.java`、`service/impl/ParcelServiceImpl.java`、`service/OrderStatusSyncer.java`

### 3.1 订单状态机（OrderAction 0-7）

```mermaid
stateDiagram-v2
    [*] --> PENDING_AUDIT: CREATE
    PENDING_AUDIT --> AUDITED: AUDIT 审核通过
    PENDING_AUDIT --> CANCELED: CANCEL
    AUDITED --> CANCELED: CANCEL
    AUDITED --> WAREHOUSED: WAREHOUSE 任一包裹已称重
    WAREHOUSED --> SORTING: SORT_START 任一分拣中
    SORTING --> DISPATCHED: DISPATCH 全部包裹出库
    DISPATCHED --> IN_TRANSIT: TRANSPORT 全部运输中
    IN_TRANSIT --> SIGNED: SIGN 全部签收
    SIGNED --> [*]
    CANCELED --> [*]
```

| 动作 | 允许来源 | 目标 | 触发方式 |
| --- | --- | --- | --- |
| CREATE | 无 | 0 PENDING_AUDIT | 人工 / 客户下单 |
| AUDIT | 0 | 1 AUDITED | `PUT /order/audit`（ADMIN / CUSTOMER_SERVICE） |
| CANCEL | 0, 1 | 7 CANCELED | `PUT /order/{id}/cancel`、客户 `PUT /order/customer/{id}/cancel` |
| WAREHOUSE / SORT_START / DISPATCH / TRANSPORT / SIGN | 逐级 | 2 / 3 / 4 / 5 / 6 | 由 `OrderStatusSyncer` 依包裹进度自动推进 |

终态判定 `isFinal()` = SIGNED(6) 或 CANCELED(7)；非法流转抛「当前订单状态[x]不允许执行[y]操作」；`canTransition()` 为不抛异常版本，供回填器使用。

### 3.2 订单创建（人工 / 客户）

```mermaid
flowchart TD
    A["POST /order 员工<br/>或 POST /order/customer 客户"] --> B{"来源"}
    B -->|"员工"| C["customerId 来自 DTO<br/>角色 ADMIN 或 CS 或 WM（mode=OR）<br/>@Validated Insert"]
    B -->|"客户"| D["customerId = StpKit.SYS_USER.getLoginIdAsLong<br/>强制本人归属<br/>接口另标 @SaCheckRole(customer)"]
    C --> E["insertNewOrder 私有方法"]
    D --> E
    E --> F["orderNo = RedisSeqNoGenerator.next OD<br/>前缀 + yyyyMMdd + Redis INCR 4 位"]
    F --> G["status = PENDING_AUDIT<br/>totalAmount 默认 0，deleted=false"]
    G --> H["INSERT order（表名保留字需反引号）"]
    H --> I["遍历 items 生成包裹"]
    I --> J["parcelNo = next PK<br/>rfidTag 空则 null<br/>status = PENDING_INBOUND 0<br/>weightAbnormal = false<br/>warehouseId 复制自订单（数据权限列）"]
    J --> K["INSERT oms_parcel"]
    K --> L{"订单申报重量如何确定?"}
    L -->|"显式 declaredWeight"| M["直接使用"]
    L -->|"为空（客户下单恒为空）"| N["取各 item 申报重量之和<br/>全为 null 则 null"]
    M --> O["返回订单 id"]
    N --> O
```

### 3.3 审核 / 修改 / 删除

```mermaid
flowchart TD
    A["PUT /order/audit<br/>AuditOrderDTO.pass"] --> B{"pass == TRUE?"}
    B -->|是| C["action = AUDIT → 1"]
    B -->|否| D["action = CANCEL → 7"]
    C --> E["CAS UPDATE WHERE id AND status=当前<br/>写 auditUserId（StpKit.SYS_USER）、auditTime、remark"]
    D --> E
    E --> F{"影响行数 0?"}
    F -->|是| G["订单状态已被其他操作变更，请刷新后重试"]
    F -->|否| H["完成"]

    I["PUT /order 修改"] --> J{"status == PENDING_AUDIT?"}
    J -->|否| K["只有待审核订单可以修改"]
    J -->|是| L["强制置空 customerId 与 status 再更新"]

    M["DELETE /order?ids="] --> N{"全部订单都是 CANCELED?"}
    N -->|否| O["订单…未取消，不允许删除"]
    N -->|是| P["逻辑删除 order + 按 orderId 删除 oms_parcel"]
```

### 3.4 Excel 批量导入

```mermaid
flowchart TD
    A["POST /order/import<br/>上传 xlsx 模板：GET /order/import/template"] --> B["EasyExcel 同步读 OrderImportDTO"]
    B --> C{"读取 IOException?"}
    C -->|是| D["Excel 文件读取失败，请确认为 xlsx 格式"]
    C -->|否| E{"行集为空?"}
    E -->|是| F["ImportResultVO(0,0,0,空)"]
    E -->|否| G["逐行处理，rowNo = 下标 + 2"]
    G --> H["validateImportRow"]
    H --> I{"必填校验<br/>customerId 为空 / 收货人空白 /<br/>电话空白或不符合 1 开头 11 位号段 /<br/>地址空白 / 重量为负 / 金额为负"}
    I -->|命中| J["errors 追加 第N行：原因，continue"]
    I -->|通过| K["importRow → insertNewOrder<br/>单包裹，rfidTag = null"]
    K --> L{"落库抛异常?"}
    L -->|是| M["errors 追加该行异常信息"]
    L -->|否| N["successCount++"]
    J --> O{"还有下一行?"}
    M --> O
    N --> O
    O -->|是| G
    O -->|否| P["返回 ImportResultVO(total, success, fail, errors)"]
```

> 方法级无 `@Transactional`，故单行失败不影响已成功行（逐行独立落库）。

### 3.5 包裹状态机（ParcelAction 0-8）

```mermaid
stateDiagram-v2
    [*] --> PENDING_INBOUND
    PENDING_INBOUND --> INBOUNDED: INBOUND
    PENDING_INBOUND --> WEIGH_DONE: WEIGH
    INBOUNDED --> WEIGH_DONE: WEIGH
    WEIGH_DONE --> PENDING_SORT: TO_SORT
    PENDING_SORT --> SORTING: SORT_START
    SORTING --> SORTED: SORT_DONE
    SORTED --> DISPATCHED: OUTBOUND
    DISPATCHED --> IN_TRANSIT: TRANSPORT
    IN_TRANSIT --> SIGNED: SIGN
    SIGNED --> [*]
```

| 包裹动作 | 调用方 | 服务 |
| --- | --- | --- |
| WEIGH（经 `PUT /order/parcel/internal/weigh-result`） | warehouse 入库质检回写 | jiyun-warehouse → jiyun-order |
| TO_SORT / SORT_START / SORT_DONE | `tryAdvanceParcel` | jiyun-warehouse 分拣任务 |
| OUTBOUND / TRANSPORT | 发车时 `advanceOrderParcels` | jiyun-logistics |
| SIGN | 途经点签收 / 异常 | jiyun-logistics |

### 3.6 称重回写与偏差判定

```mermaid
flowchart TD
    A["PUT /order/parcel/internal/weigh-result<br/>Same-Token 或登录态"] --> B["读取包裹 + 订单"]
    B --> C{"declaredWeight 非空且 > 0?"}
    C -->|否| D["deviation = null，weightAbnormal = false"]
    C -->|是| E["偏差 = (实际 − 申报)/申报<br/>scale 4 HALF_UP × 100 再 scale 2"]
    E --> F{"绝对值 > 5（严格大于）?"}
    F -->|是| G["weightAbnormal = true"]
    F -->|否| H["weightAbnormal = false"]
    D --> I["回写 actualWeight / weightDeviation / locationId"]
    G --> I
    H --> I
    I --> J{"WEIGH.canTransition(当前状态)?"}
    J -->|是| K["CAS 推进 → WEIGH_DONE<br/>0 行则抛异常"]
    J -->|否| L["仅覆盖重量指标，状态不动（支持复称）"]
    K --> M["OrderStatusSyncer.syncFromParcels(orderId)"]
    L --> M
    M --> N["reportTrack 上报节点 WEIGH<br/>偏差超阈值时描述带 超过阈值"]
```

RFID 唯一性：`bindRfid` → `checkRfidUnique`（`rfid_tag=? AND id<>?` 存在即拒），库表 `uk_rfid` 兜底。基础资料仅 `PENDING_INBOUND` 可改。

### 3.7 OrderStatusSyncer 聚合回填

```mermaid
flowchart TD
    A["syncFromParcels(orderId)<br/>仅由 weighResult / advance 调用"] --> B{"订单存在且非终态?"}
    B -->|否| Z["直接返回"]
    B -->|是| C["加载该订单全部包裹"]
    C --> D{"存在包裹?"}
    D -->|否| Z
    D -->|是| E["计算聚合量"]
    E --> E1["anyWeighed = 任一 status ≥ 2"]
    E --> E2["anySorting = 任一 status ≥ 3"]
    E --> E3["allDispatched = 全部 ≥ 6"]
    E --> E4["allInTransit = 全部 ≥ 7"]
    E --> E5["allSigned = 全部 == 8"]
    E1 --> F["tryAdvance WAREHOUSE"]
    E2 --> G["tryAdvance SORT_START"]
    E3 --> H["tryAdvance DISPATCH"]
    E4 --> I["tryAdvance TRANSPORT"]
    E5 --> J["tryAdvance SIGN（成功则写 signTime）"]
    F --> K{"条件成立 且 canTransition 且 CAS 成功?"}
    K -->|否| Z
    K -->|是| L["同步更新内存 status"]
    L --> M["继续下一级判断<br/>一次调用可跨多级推进，幂等可重入"]
    G --> K
    H --> K
    I --> K
    J --> K
```

---

## 4. 仓储 jiyun-warehouse

关键文件：`jiyun-warehouse/src/main/java/com/jiyun/warehouse/service/impl/WmsInventoryServiceImpl.java`、`dao/WmsInventoryMapper.java`、`service/impl/WmsInboundServiceImpl.java`、`service/impl/WmsSortTaskServiceImpl.java`、`service/impl/WmsPerformanceServiceImpl.java`、`configuration/DataScopeConfig.java`

### 4.1 库存原子增减与流水

```mermaid
flowchart TD
    A["POST /wms/inventory/stock-in 或 stock-out 或 transfer 或 adjust<br/>@SaCheckRole ADMIN 或 WAREHOUSE_MANAGER（mode=OR）"] --> B["getExisting(inventoryId)"]
    B --> C["unitWeight = totalWeight / quantity<br/>3 位 HALF_UP，quantity ≤ 0 则 0"]
    C --> D["applyQuantityChange(±quantity)"]
    D --> E["原子 SQL<br/>UPDATE wms_inventory<br/>SET quantity = quantity + delta,<br/>total_weight = total_weight + weightDelta,<br/>version = version + 1<br/>WHERE id = ? AND quantity + delta >= 0 AND deleted = 0"]
    E --> F{"影响行数 == 0?"}
    F -->|是| G["库存不足，无法出库 / 移库<br/>或档案不存在 → 抛异常 → 事务回滚"]
    F -->|否| H["writeRecord 写 wms_stock_record<br/>beforeQty / afterQty / operator / device"]
    H --> I["updateLocationUsage(±weight)<br/>newUsed = max(used+Δ, 0)<br/>仅 FREE 与 OCCUPIED 之间自动翻转<br/>LOCKED / DISABLED 不自动改"]
    I --> J{"是入库?"}
    J -->|是| K["incrementInbound(operatorId, 1)<br/>仅登录态下计入绩效"]
    J -->|否| L["出库不挂绩效"]
```

流水类型 `StockRecordType`：INBOUND(1, dir +1)、OUTBOUND(2, dir −1)、TRANSFER(3, dir 0)、ADJUST(4, dir 0)。写流水的路径：建档期初、入库、出库、移库（移出 + 移入两条）、盘点调整（盘盈/盘亏）、Excel 导入。

移库额外分支：

```mermaid
flowchart TD
    A["transfer"] --> B{"源库位 == 目标库位?"}
    B -->|是| C["拒绝"]
    B -->|否| D["源侧原子扣减"]
    D --> E{"目标库位容量 used + Δ > capacity?"}
    E -->|是| F["目标库位容量不足，剩余 Xkg"]
    E -->|否| G{"目标 SKU 库存行存在?"}
    G -->|否| H["自动新建库存档案"]
    G -->|是| I["累加"]
    H --> J["目标行更新失败 → 移库失败：目标库存更新冲突，请重试"]
    I --> J
    J --> K["写两条流水：移出 / 移入"]
```

### 4.2 入库质检（RFID 自动匹配，跨服务）

```mermaid
flowchart TD
    A["设备上报 MQTT warehouse/inbound/{deviceId}<br/>或 POST /wms/inbound/report（白名单，无鉴权）"] --> B["WmsInboundServiceImpl.report"]
    B --> C["deviceTime 为空则取当前时间"]
    C --> D["DeviceWarehouseResolver.resolve(deviceId)<br/>Feign GET /iot/device/internal/{id}/warehouse"]
    D --> E{"Feign 成功?"}
    E -->|否| F["warehouseId = null 仅 warn<br/>该记录只对 ALL 范围可见"]
    E -->|是| G["得到 warehouseId"]
    F --> H{"请求自带 parcelId?"}
    G --> H
    H -->|否| I["tryMatchByRfid<br/>Feign GET /order/parcel/internal/match-by-rfid"]
    I --> J{"返回成功且非空?"}
    J -->|否| K["match_status = UNMATCHED(0)<br/>order 服务不可用不阻断入库记录落库"]
    J -->|是| L["applyMatchResult"]
    H -->|是| L
    K --> M["INSERT wms_inbound_record"]
    L --> N{"declaredWeight 为空或 ≤ 0?"}
    N -->|是| O["weightDeviation = null<br/>match_status = MATCHED(1)"]
    N -->|否| P["偏差 = (weight − declared)/declared × 100<br/>scale 4 再 scale 2"]
    P --> Q{"绝对值 > 5?"}
    Q -->|是| R["match_status = WEIGHT_ABNORMAL(2)"]
    Q -->|否| O
    M --> S{"parcelId 非空?"}
    O --> S
    R --> S
    S -->|是| T["syncParcelWeigh<br/>Feign PUT /order/parcel/internal/weigh-result<br/>失败仅 warn"]
    S -->|否| U["结束"]
    T --> U
```

人工补匹配：`PUT /wms/inbound/{id}/match`（ADMIN / WAREHOUSE_MANAGER）→ 已 MATCHED 拒绝「不允许重复匹配」；`parcelId == null` → `TAG_NOT_FOUND(3)` 并清空 parcelId/orderId/weightDeviation；否则走同一 `applyMatchResult` + `syncParcelWeigh`。

> 入库质检链路**不写库存**，库存变动只发生在 `/wms/inventory/stock-in` 等接口。

### 4.3 分拣任务状态机

```mermaid
stateDiagram-v2
    [*] --> QUEUED: createTask
    QUEUED --> ISSUED: ISSUE
    ISSUED --> EXECUTING: START
    ISSUED --> SUCCESS: FINISH
    EXECUTING --> SUCCESS: FINISH
    ISSUED --> JAMMED: JAM
    EXECUTING --> JAMMED: JAM
    JAMMED --> INTERVENED: INTERVENE
    QUEUED --> CANCELED: CANCEL
    ISSUED --> CANCELED: CANCEL
    SUCCESS --> [*]
    INTERVENED --> [*]
    CANCELED --> [*]
```

`SortTaskStatus`：QUEUED 0 / ISSUED 1 / EXECUTING 2 / SUCCESS 3 / JAMMED 4 / INTERVENED 5 / CANCELED 6；终态 = SUCCESS、INTERVENED、CANCELED。

### 4.4 分拣任务创建与指令下发

```mermaid
flowchart TD
    A["POST /wms/sort/task（ADMIN 或 WM）"] --> B["getAvailableChannel(deviceId, channelNo)"]
    B --> C{"通道存在?"}
    C -->|否| D["分拣通道不存在"]
    C -->|是| E{"channel.status == 1?"}
    E -->|否| F["通道已停用，无法下发分拣任务"]
    E -->|是| G["taskNo = next ST，warehouseId 取自通道<br/>cmdTopic = sort/cmd/{deviceId}<br/>resultTopic = sort/result/{deviceId}<br/>status = QUEUED"]
    G --> H["构建 cmdPayload JSON<br/>taskId / taskNo / parcelId / channelNo / channelName / action SORT"]
    H --> I["tryAdvanceParcel → TO_SORT（order 侧 WEIGH_DONE → PENDING_SORT）"]

    J["PUT /wms/sort/task/issue"] --> K["ISSUE 状态流转 + issuedAt"]
    K --> L["Feign POST /iot/command/publish<br/>{cmdTopic, cmdPayload}"]
    L --> M{"返回 data == TRUE?"}
    M -->|否| N["warn 分拣指令未真实下发到MQTT<br/>状态保持 ISSUED，可重试"]
    M -->|异常| O["warn 仅降级，不抛"]
    M -->|是| P["指令进入 EMQX"]
    N --> Q["tryAdvanceParcel → SORT_START"]
    O --> Q
    P --> Q
```

设备回报（无角色注解，白名单）：MQTT `sort/result/{deviceId}` → iot 转发 → `success == true` 走 `PUT /wms/sort/task/finish`（+ `SORT_DONE` 推包裹 SORTED），否则 `PUT /wms/sort/task/jam`，`failReason = reason ?: "设备上报卡货"`。
`intervene` 必须登录（否则「人工介入必须登录后操作」），写 `interveneUserId`、`finishedAt`，并 `incrementSort(operatorId, 1, 1)` 计绩效。所有流转用 CAS `WHERE id=? AND status=fromStatus`，0 行 → 「分拣任务状态已被其他操作变更，请刷新后重试」。

### 4.5 绩效统计与加权得分

```mermaid
flowchart TD
    A["触发源：POST /wms/performance/record 手工<br/>incrementInbound ← 入库<br/>incrementSort ← 人工介入"] --> B{"sortCorrect > sortCount?"}
    B -->|是| C["抛异常"]
    B -->|否| D["MySQL UPSERT<br/>INSERT ... ON DUPLICATE KEY UPDATE<br/>pick_count = pick_count + VALUES(...)<br/>唯一键 user_id + stat_date + stat_hour"]
    D --> E["重读小时行"]
    E --> F["recalculate 重算得分"]
    F --> G["sortAccuracy = sortCorrect × 100 / sortCount（sortCount>0，scale 2）"]
    G --> H["遍历启用规则 WmsPerformanceRule"]
    H --> I{"metric 属于 LOWER_BETTER<br/>即 avg_response_sec?"}
    I -->|是| J["ratio = min / value（value ≤ 0 取 1）"]
    I -->|否| K{"minValue 为空或 ≤ 0?"}
    K -->|是| L["ratio = 1"]
    K -->|否| M["ratio = value / min（scale 4）"]
    J --> N["ratio 封顶 1.5"]
    L --> N
    M --> N
    N --> O["score = Σ(weight × ratio) / Σ(weight) × 100<br/>Σweight 为 0 → score = null"]
    O --> P["updateById 写回"]
    P --> Q["派生视图：getRanking（默认 10，clamp 1-100，分数降序 null 垫底）<br/>getTrend（默认近 30 天，优先小时行，回退日行）<br/>getAlerts（低于 warnValue，或 LOWER_BETTER 高于 warnValue）"]

    R["POST /wms/performance/rollup?date=<br/>手工触发，模块内无 @Scheduled"] --> S["按用户聚合小时行 → 写或更新 stat_hour IS NULL 的日行"]
    S --> T{"无小时数据?"}
    T -->|是| U["该日期没有可汇总的小时数据"]
```

指标集合：pick_count、sort_count、sort_correct、sort_accuracy、inbound_count、avg_response_sec。自调用通过 `AopContext.currentProxy()` 保证事务/切面生效。

---

## 5. 物联网 jiyun-iot

关键文件：`jiyun-iot/src/main/java/com/jiyun/iot/service/impl/IotDeviceServiceImpl.java`、`schedule/DeviceOfflineChecker.java`、`service/impl/AlarmEngineImpl.java`、`service/impl/AlarmServiceImpl.java`、`service/impl/IotEnvControlServiceImpl.java`、`service/impl/IotDeviceOtaServiceImpl.java`、`mqtt/MqttInboundRouter.java`

### 5.1 设备生命周期

```mermaid
flowchart TD
    A["POST /iot/device（ADMIN 或 DEVICE_OPS（mode=OR））"] --> B["DeviceType.of 校验<br/>1 环境监测 / 2 称重RFID / 3 分拣执行 / 4 路线按钮 / 5 串口终端 / 6 OLED面单"]
    B --> C["onlineStatus = 0 离线<br/>runStatus 默认 NORMAL(1)，可选 FAULT(2) / MAINTENANCE(3)"]
    C --> D["INSERT iot_device"]

    E["POST /iot/device/heartbeat（白名单）"] --> F{"deviceCode 已登记?"}
    F -->|否| G["设备未登记"]
    F -->|是| H["onlineStatus = 1<br/>lastOnlineAt = now"]
    I["环境数据上报也视为在线<br/>IotEnvDataServiceImpl.report"] --> H

    J["@Scheduled fixedDelay 60s<br/>DeviceOfflineChecker.checkOffline"] --> K["SELECT 在线 且 lastOnlineAt 早于 now 减 offlineSeconds（默认 30）"]
    K --> L{"命中行?"}
    L -->|否| M["结束（并发心跳已抢占）"]
    L -->|是| N["CAS UPDATE WHERE id AND onlineStatus=1<br/>SET onlineStatus=0"]
    N --> O{"影响行数 > 0?"}
    O -->|是| P["alarmEngine.evaluate(DEVICE_OFFLINE 5,<br/>facts offline=1, deviceId, warehouseId)"]
    O -->|否| M
    P --> Q["进入告警引擎 5.3"]

    R["updateDevice"] --> S["强制置空 onlineStatus 与 lastOnlineAt<br/>该两字段只归心跳维护"]
```

### 5.2 环境数据上报

```mermaid
flowchart TD
    A1["入口A POST /iot/env/report（白名单）"] --> B["IotEnvDataServiceImpl.report 单事务"]
    A2["入口B MQTT warehouse/env/{nodeId}<br/>MqttInboundRouter.handleEnvReport"] --> C["deviceId = topic 后缀<br/>NumberFormatException → 非法topic"]
    A2 --> D["payload 解析 temperature / humidity /<br/>smoke / light / deviceTime / abnormal"]
    C --> E["组装 EnvReportDTO"]
    D --> E
    E --> B
    B --> F{"设备存在?"}
    F -->|否| G["抛异常"]
    F -->|是| H["标记在线"]
    H --> I["INSERT iot_env_data<br/>warehouseId 取自设备<br/>deviceTime 默认 now，abnormal 默认 false"]
    I --> J["构建 metrics（null 指标跳过）"]
    J --> K["alarmEngine.evaluate(ENV 1, metrics,<br/>deviceId, warehouseId, bizId = envDataId)"]
    K --> L["大屏 GET /iot/env/latest<br/>SELECT max(id) GROUP BY device_id 再回表<br/>MySQL 专用，无 Redis 缓存"]
    K --> M["历史 GET /iot/env/page<br/>deviceId / warehouseId / abnormal / deviceTime 区间<br/>limit 1-100，id 降序"]
```

### 5.3 告警规则引擎（AlarmEngineImpl.evaluate）

```mermaid
flowchart TD
    A["evaluate(sourceType, metrics, deviceId, warehouseId, bizId)"] --> B{"metrics 为空?"}
    B -->|是| Z["返回空列表"]
    B -->|否| C["加载规则：enabled=true<br/>AND source_type=code<br/>AND (device_id IS NULL OR device_id=?)"]
    C --> D["逐条规则"]
    D --> E{"metrics[rule.metric] 为 null?"}
    E -->|是| D
    E -->|否| F{"compare_op 匹配<br/>大于 大于等于 小于 小于等于 等于"}
    F -->|未知操作符| G["warn 后按 false"]
    F -->|比较结果 false| H["clearPending 删 Redis 窗口键"]
    H --> D
    F -->|比较结果 true| I{"durationSec ≤ 0 或缺省?"}
    I -->|是| K["视为已满足持续时长"]
    I -->|否| J["键 jiyun:iot:alarm:pending:{ruleId}:{deviceId 或 0}<br/>键不存在 → SET now，TTL = durationSec + 300s，返回 false<br/>键存在 → now − first ≥ durationSec ?"]
    J -->|未达标| D
    J -->|达标| K
    K --> L{"已存在同规则同设备 status=PENDING 的告警?"}
    L -->|是| M["冷却去重：跳过，防告警风暴"]
    L -->|否| N["alarmService.raise 落库"]
    N --> O["clearPending"]
    O --> P["联动 + 通知 + 升级（见 5.4）"]
    M --> D
    P --> D
```

### 5.4 告警处理、环境联动与升级

```mermaid
flowchart TD
    A["raise：INSERT alarm_record<br/>status=PENDING(0)，metricValue，内容截断 490"] --> B{"sourceType == ENV 且 rule.metric == temperature?"}
    B -->|是| C["executeControl(FAN_ON 1) 联动排风扇"]
    B -->|否| D
    C --> D["AlarmNotifyServiceImpl.dispatch 按 rule.notifyChannels 逗号拆分"]
    D --> E{"渠道"}
    E -->|SITE| F1["INSERT 站内信 send_status=1"]
    E -->|EMAIL| F2["日志模拟 「模拟邮件」<br/>收件人来自 iot.notify.emails（默认空）"]
    E -->|SMS| F3["日志模拟 「模拟短信」"]
    E -->|BUZZER| F4["executeControl(ALARM_ON 3)<br/>下发成功 status=1 否则 2"]
    E -->|未知| F5["warn 并 continue"]
    F1 --> G{"rule.alarmLevel == URGENT(1)?"}
    F2 --> G
    F3 --> G
    F4 --> G
    F5 --> G
    G -->|是| H["escalateToWorkOrder<br/>Feign POST /work/order/trigger<br/>bizType：ENV 与 DEVICE_OFFLINE→DEVICE，WEIGHT 与 SORT→PARCEL，STOCK→INVENTORY，PERFORMANCE→null<br/>title 截断 190，facts={metric:value}"]
    H --> I{"返回成功且 ids 非空?"}
    I -->|是| J["record.workOrderId = ids[0]"]
    I -->|否| K["warn，不阻断"]
    G -->|否| L["等待人工处理"]

    M["PUT /iot/alarm/handle<br/>ADMIN 或 DEVICE_OPS 或 WAREHOUSE_MANAGER"] --> N{"状态流转合法?<br/>PENDING→HANDLING/HANDLED/IGNORED<br/>HANDLING→HANDLED/IGNORED"}
    N -->|否| O["抛异常"]
    N -->|是| P["CAS UPDATE WHERE id AND status=当前<br/>写 handled_user_id / handled_at / handle_remark"]
    P --> Q{"影响行数 0?"}
    Q -->|是| R["状态已被其他操作变更"]
    Q -->|否| S{"target == HANDLED 且 sourceType == ENV 且 deviceId 非空?"}
    S -->|是| T["executeControl(ALARM_OFF 4) 关停声光"]
    S -->|否| U["结束"]
```

环境控制下发链路：`IotEnvControlServiceImpl.executeControl` → `MqttCommandPublisher.publish("env/control/{deviceId}", {controlType, action, desc, reason, timestamp})` → 无论成功失败都写 `iot_env_control_log`（result = 是否发布）。`ControlType`：1 FAN_ON / 2 FAN_OFF / 3 ALARM_ON / 4 ALARM_OFF。
站内信读取：`GET /iot/alarm/notify/my/page`、`PUT /{id}/read`（仅 SITE，校验接收人）、`PUT /read-all`。

### 5.5 OTA 升级

```mermaid
stateDiagram-v2
    [*] --> PENDING: 创建升级任务
    PENDING --> ISSUED: issue 接口发布成功
    ISSUED --> UPGRADING: 设备回报 status 2
    ISSUED --> SUCCESS: 设备回报 status 3
    ISSUED --> FAILED: 设备回报 status 4
    UPGRADING --> SUCCESS: 设备回报 status 3
    UPGRADING --> FAILED: 设备回报 status 4
    SUCCESS --> [*]
    FAILED --> [*]
```

```mermaid
flowchart TD
    A["POST /iot/ota（ADMIN 或 DEVICE_OPS）"] --> B{"设备存在?"}
    B -->|否| C["抛异常"]
    B -->|是| D["cmdTopic = ota/cmd/{deviceId}<br/>status = PENDING，operatorId = 当前用户"]
    E["PUT /iot/ota/{id}/issue"] --> F{"status == PENDING?"}
    F -->|否| G["抛异常"]
    F -->|是| H["payload {otaId, targetVer, firmwareUrl}<br/>MqttCommandPublisher.publish"]
    H --> I{"发布返回 true?"}
    I -->|否| J["MQTT 通道未启用 → 抛异常，状态不变"]
    I -->|是| K["status = ISSUED，issuedAt = now"]
    L["POST /iot/ota/report（白名单）"] --> M{"当前 ∈ {ISSUED, UPGRADING}?"}
    M -->|否| N["抛异常"]
    M -->|是| O["更新上报状态"]
    O --> P{"SUCCESS 或 FAILED?"}
    P -->|是| Q["写 finishedAt"]
    P -->|否| R["仅更新状态"]
    Q --> S{"SUCCESS?"}
    S -->|是| T["failReason 清空 + 同步 iot_device.firmwareVer = targetVer"]
    S -->|否| U["记录 failReason"]
```

### 5.6 MQTT 桥接（默认关闭）

```mermaid
flowchart TD
    A["iot.mqtt.enabled = true 时才装配<br/>MqttConfig 与 MqttInboundRouter"] --> B["订阅 QoS1：warehouse/env/+、warehouse/inbound/+、sort/result/+"]
    B --> C["mqttInboundChannel（DirectChannel）"]
    C --> D{"topic 前缀"}
    D -->|"warehouse/env/nodeId"| E["IotEnvDataServiceImpl.report"]
    D -->|"warehouse/inbound/deviceId"| F["Feign POST /wms/inbound/report → jiyun-warehouse"]
    D -->|"sort/result/deviceId"| G{"payload.success?"}
    G -->|true| H["Feign PUT /wms/sort/task/finish"]
    G -->|false| I["Feign PUT /wms/sort/task/jam"]
    D -->|其他| J["warn 忽略"]
    E --> K["逐条异常只记录日志，不影响其他消息"]
    F --> K
    H --> K
    I --> K
    J --> K
    L["出向：MqttPahoMessageHandler（async，defaultQos 1）<br/>经 MqttGateway.send(topic, payload)"] --> M["EMQX → 设备订阅<br/>sort/cmd/{id}、env/control/{id}、oled/cmd/{id}、ota/cmd/{id}"]
```

---

## 6. 物流配送 jiyun-logistics

关键文件：`jiyun-logistics/src/main/java/com/jiyun/logistics/service/impl/RoutePlanServiceImpl.java`、`route/{Greedy,NearestNeighbor,Genetic}RouteOptimizer.java`、`utils/GeoUtils.java`、`service/impl/RouteStopServiceImpl.java`、`service/impl/WaybillServiceImpl.java`

### 6.1 车辆与骑手

```mermaid
flowchart TD
    A["POST /logistics/vehicle（ADMIN）"] --> B["默认 vehicleType=1，status=1 可用"]
    B --> C["PUT /logistics/vehicle/{id}/status"]
    C --> D{"status ∈ {0,1}?"}
    D -->|否| E["车辆状态只能为 0停用 或 1可用"]
    D -->|是| F["更新可用性"]

    G["POST /logistics/rider（ADMIN）"] --> H["workStatus 默认 FREE(0)"]
    H --> I["PUT /logistics/rider/{id}/work-status?workStatus=0..2"]
    I --> J{"RiderWorkStatus.of 命中?"}
    J -->|否| K["未知的骑手工作状态"]
    J -->|是| L["FREE 空闲 / DELIVERING 配送中 / RESTING 休息"]
    M["PUT /logistics/rider/location 位置模拟上报"] --> N{"骑手存在?"}
    N -->|否| O["抛异常"]
    N -->|是| P["写 curLng / curLat 供地图实时展示"]
```

### 6.2 路径规划（策略模式三算法）

```mermaid
flowchart TD
    A["POST /logistics/route（ADMIN 或 WAREHOUSE_MANAGER）<br/>RoutePlanServiceImpl.createPlan @Transactional"] --> B["RouteAlgorithm.of(空值默认 NN)"]
    B --> C{"implemented?"}
    C -->|否 ACO / MAP_API| D["算法[X]尚未实现，当前支持 GREEDY/NN/GA"]
    C -->|是| E["totalWeight = Σ stops.weight（null 记 0）"]
    E --> F["checkVehicle(vehicleId)"]
    F --> F1{"vehicleId 为空?"}
    F1 -->|是| G["跳过校验"]
    F1 -->|否| F2{"存在 / status==1 / totalWeight ≤ maxLoad"}
    F2 -->|任一不满足| F3["已停用 或 超出车辆最大载重"]
    F2 -->|通过| H["checkRiderFree(riderId)"]
    G --> H
    H --> H1{"riderId 为空 → 跳过"}
    H1 --> H2{"workStatus == FREE?"}
    H2 -->|否| H3["骑手X当前状态为[…]，不可指派"]
    H2 -->|是| I["buildDistanceMatrix (n+1)×(n+1)<br/>下标 0 = 仓库<br/>GeoUtils.distanceKm Haversine，R=6371，结果 round 2 位"]
    H3 --> Z["结束"]
    I --> J["optimizerFor(algorithm.name())<br/>Spring 注入 RouteOptimizer 实现列表，按 algorithm() 匹配<br/>未注册 → 算法未注册：X"]
    J --> K{"策略"}
    K -->|GREEDY| L1["保持输入顺序 0..n-1，基线对照"]
    K -->|NN| L2["从仓库出发，每轮取未访问最近点，O(n²)"]
    K -->|GA| L3["POP_SIZE 60，GENERATIONS 300，ELITE 4<br/>TOURNAMENT 5，交叉 0.9，变异 0.3<br/>初始种群 = 1 个 NN 种子 + Fisher-Yates 随机<br/>每代按 routeLength 升序 → 精英拷贝 → 锦标赛 → OX 顺序交叉 → 交换变异<br/>末代与历史 best 取里程小者（n ≤ 1 直接返回）"]
    L1 --> M["routeLength 闭环：仓库 → 首点 → … → 末点 → 仓库"]
    L2 --> M
    L3 --> M
    M --> N["INSERT lgt_route_plan<br/>planNo = next RP，triggerSource 默认 2<br/>status = GENERATED(0)<br/>totalDistance = round(routeLength)<br/>totalDuration = round(km/40×60) + n×5"]
    N --> O["INSERT lgt_route_stop 按优化顺序 seq 从 1<br/>segmentKm 取矩阵逐段（首段 matrix[0][order[0]+1]）<br/>eta 累加 round(seg/40×60) + 5<br/>status = PENDING(0)"]
```

### 6.3 派单、改派与途经点重排

```mermaid
flowchart TD
    A["PUT /logistics/route/assign"] --> B{"plan.status == GENERATED?"}
    B -->|否| C["方案已开始配送或已终结，不能改派"]
    B -->|是| D["再次 checkVehicle(plan.totalWeight) + checkRiderFree"]
    D --> E["条件 UPDATE WHERE id AND status=GENERATED<br/>riderId / vehicleId 各自非空才 set"]
    E --> F{"影响行数 0?"}
    F -->|是| G["方案状态已被其他操作变更"]
    F -->|否| H["完成派单"]

    I["PUT /logistics/route/reorder（stopIds 必填仓库经纬度）"] --> J{"status == GENERATED?"}
    J -->|否| K["拒绝"]
    J -->|是| L{"stopIds 数量与集合完全匹配?"}
    L -->|否| M["途经点顺序列表与方案不匹配"]
    L -->|是| N["从仓库起逐点重算 distanceKm / seq / eta<br/>末尾加 末点→仓库 闭环里程"]
    N --> O["回写 plan.totalDistance / totalDuration"]
```

### 6.4 配送生命周期

```mermaid
stateDiagram-v2
    [*] --> GENERATED: createPlan
    GENERATED --> DELIVERING: start 发车
    GENERATED --> CANCELED: cancel
    DELIVERING --> FINISHED: tryFinishPlan 全部途经点终态
    FINISHED --> [*]
    CANCELED --> [*]
```

途经点状态 `RouteStopStatus`：PENDING(0) → ARRIVED(1) → SIGNED(2) / ABNORMAL(3)；可操作来源集合 = {PENDING, ARRIVED}；`isFinal()` = SIGNED 或 ABNORMAL。

```mermaid
flowchart TD
    A["PUT /logistics/route/{id}/start 发车"] --> B{"riderId 已指派?"}
    B -->|否| C["请先指派骑手再发车"]
    B -->|是| D{"status == GENERATED?"}
    D -->|否| E["只有未发车的方案可以发车"]
    D -->|是| F["CAS GENERATED→DELIVERING + startedAt"]
    F --> G["骑手 workStatus = DELIVERING"]
    G --> H["对每个途经点订单 advanceOrderParcels<br/>Feign GET /order/parcel/internal/list-by-order<br/>PUT /order/parcel/internal/advance 先 OUTBOUND 再 TRANSPORT"]
    H --> I{"Feign 异常?"}
    I -->|是| J["log.warn 降级，发车不回滚"]
    I -->|否| K["order 侧 SORTED→DISPATCHED→IN_TRANSIT<br/>并回填订单状态 + 上报轨迹"]

    L["PUT /logistics/route/stop/arrive"] --> M{"stop.status ∈ {PENDING, ARRIVED}?"}
    M -->|否| N["已[…]不能重复操作"]
    M -->|是| O["status = ARRIVED，actualArriveAt = now"]
    P["PUT /logistics/route/stop/sign"] --> Q["status = SIGNED（补 actualArriveAt）"]
    Q --> R["Feign advance SIGN → order 侧 IN_TRANSIT→SIGNED"]
    R --> S["tryFinishPlan"]
    T["PUT /logistics/route/stop/abnormal"] --> U["status = ABNORMAL"] --> S
    S --> V{"全部 stop 都是终态?"}
    V -->|否| W["返回"]
    V -->|是| X["CAS DELIVERING→FINISHED + finishedAt"]
    X --> Y{"成功 且 骑手 workStatus == DELIVERING?"}
    Y -->|是| Z["骑手释放为 FREE"]
```

### 6.5 物流轨迹

```mermaid
flowchart TD
    A["调用方 jiyun-order<br/>Feign POST /logistics/track/internal/report"] --> B{"TrackNode.of(node) 合法?<br/>INBOUND / WEIGH / SORT / OUTBOUND / TRANSPORT / SIGN"}
    B -->|否| C["抛异常"]
    B -->|是| D["INSERT lgt_track<br/>parcelId / orderId / node / nodeDesc 默认枚举描述<br/>warehouseId / deviceId / operatorId / operatorName<br/>locationDesc / trackTime 默认 now"]
    D --> E["查询 GET /logistics/track/parcel/{parcelId}<br/>trackTime、id 升序<br/>或 /order/{orderId} 或 /page"]
    F["守卫 SaTokenConfig<br/>SaRouter.match /logistics/track/internal/**"] --> G{"已登录?"}
    G -->|否| H["SaSameUtil.checkCurrentRequestToken"]
    G -->|是| I["放行"]
```

### 6.6 电子面单

```mermaid
flowchart TD
    A["POST /logistics/waybill<br/>ADMIN 或 CUSTOMER_SERVICE 或 WAREHOUSE_MANAGER"] --> B{"该 parcelId 已有面单?"}
    B -->|是| C["该包裹已生成面单"]
    B -->|否| D["waybillNo = next WB<br/>qrContent = AES.encryptBase64(parcelId + ':' + 时间戳)<br/>密钥 logistics.waybill.aesKey<br/>antiFakeCode = 随机 12 位大写<br/>expireTime = now + expireHours<br/>oledPushStatus = 0，printCount = 0"]
    D --> E["POST /logistics/waybill/oled-push"]
    E --> F["Feign POST /iot/command/publish<br/>topic = oled/cmd/{oledDeviceId}<br/>payload {waybillId, waybillNo, parcelId, antiFakeCode, action SHOW_WAYBILL}"]
    F --> G{"Feign 调用异常?"}
    G -->|是| H["IoT服务不可用，OLED推送失败"]
    G -->|否| I{"result 为空或 !isSuccess?"}
    I -->|是| J["IoT服务返回异常"]
    I -->|否| K{"data == TRUE?"}
    K -->|否| L["MQTT通道未启用"]
    K -->|是| M["oledPushStatus = 1，保存 oledDeviceId"]
    M --> N["PUT /logistics/waybill/{id}/oled-confirm<br/>仅当 oledPushStatus==1 → 置 2"]
    N --> O["PUT /{id}/print 打印计数<br/>GET /{id}/print-data 前端渲染打印数据<br/>（pdf_url 预留，暂未生成 PDF）"]

    P["POST /logistics/waybill/verify 白名单免登录"] --> Q["SELECT * FROM lgt_waybill WHERE qr_content = 提交码"]
    Q --> R{"命中?"}
    R -->|否| S["verifyResult = FAKE(2)，waybillId = 0"]
    R -->|是| T{"now > expireTime?"}
    T -->|是| U["EXPIRED(3)"]
    T -->|否| V["REAL(1)"]
    S --> W["INSERT lgt_waybill_verify<br/>verifyCode 截断190 / verifyResult / verifyIp（客户端IP）<br/>verifySource 默认 UNKNOWN"]
    U --> W
    V --> W
    W --> X["VerifyResultVO(code, desc,<br/>仅 REAL 时返回 waybillNo 与 expireTime)"]
```

---

## 7. 跨切面流程 jiyun-common

关键文件：`jiyun-common/src/main/java/com/jiyun/common/security/{StpKit,JiyunSessions,SessionStpInterface,RoleCodes,UserScope}.java`、`datapermission/JiyunDataPermissionHandler.java`、`exception/GlobalExceptionHandler.java`、`config/{JiyunMybatisPlusAutoConfiguration,JiyunJacksonAutoConfiguration}.java`

### 7.1 单一会话与角色解析

```mermaid
flowchart TD
    A["请求携带 Authorization token"] --> C["StpKit.SYS_USER = StpLogic(sys_user)<br/>员工与客户共用，共享 Redis"]
    C --> E["@SaCheckRole(type = sys_user)<br/>触发 StpInterface"]
    E --> F{"有自定义 StpInterface?"}
    F -->|jiyun-admin 查库版| G["AuthService 实时查 sys_role<br/>客户拿到的角色码就是 customer"]
    F -->|其他服务 SessionStpInterface| H["读会话快照 jiyunRoleCodes<br/>getPermissionList 恒空，无 permission 粒度"]
    H --> J{"快照缺失?"}
    J -->|是| K["角色判定失败 → 4031"]
    J -->|否| L["角色码需与 RoleCodes 完全一致<br/>admin / warehouse_manager / device_ops<br/>customer_service / customer"]
```

> `@SaCheckRole` 默认 `mode = AND`，多角色必须显式写 `mode = SaMode.OR`。
> 注意 `customer`（下单方本人）与 `customer_service`（客服岗位）是两个互不相干的角色码。

### 7.2 数据权限判定顺序（MultiDataPermissionHandler 逐表回调）

```mermaid
flowchart TD
    A["SQL 进入 DataPermissionInterceptor<br/>规则必须在分页插件之前挂载"] --> B{"DataScopeRules 为空?"}
    B -->|是| N0["返回 null，不过滤<br/>（logistics 未声明规则 → 全服务不过滤）"]
    B -->|否| C{"表名 normalize 后<br/>去反引号 / 去库名前缀 / 小写<br/>已在规则中注册?"}
    C -->|否| N1["不过滤（未注册表：如 wms_performance_rule、系统主数据）"]
    C -->|是| G{"取不到当前用户 id?<br/>JiyunSessions.currentUserId"}
    G -->|是 定时任务/MQTT/设备回调/Same-Token| N3["视为系统身份，不过滤"]
    G -->|否| H{"会话含 UserScope 快照?"}
    H -->|否| X["抛 ReLoginException<br/>登录凭证缺少数据范围信息，请重新登录"]
    H -->|是| D{"纯客户账号 isCustomerOnly<br/>且规则配了 customer 列?"}
    D -->|是| F["追加 别名.customer_id = 当前 sys_user.id"]
    D -->|否| I{"dataScope"}
    I -->|ALL 3| N4["不过滤"]
    I -->|SELF 1| J{"配了 self 列?"}
    J -->|否| DENY["追加 1 = 0 直接拒绝"]
    J -->|是| K["多列 OR（多于 1 列时加括号）"]
    I -->|WAREHOUSE 2| L{"配了 warehouse 列?"}
    L -->|否| N5["不过滤"]
    L -->|是| M{"快照 warehouseId 非空?"}
    M -->|否| DENY
    M -->|是| O["追加 别名.warehouse_id = ?"]
```

多角色取最大范围（ALL > WAREHOUSE > SELF），脏值解析为 SELF。`isCustomerOnly` 指「只挂了 customer 一个角色」，
客服若同时是自己名下订单的客户，不会被这一条降级。已注册规则的表（warehouse 侧）：`wms_warehouse`→按 id；`wms_location`/`wms_inventory`/`wms_stock_record`/`wms_inbound_record`/`wms_sort_channel`→按 warehouse_id；`wms_sort_task`→warehouse_id + intervene_user_id；`wms_performance`→warehouse_id + user_id。admin 侧 `work_order`→warehouse_id/customer_id/self(assignee_id,creator_id)、`sys_oper_log`→self(user_id)。order 侧 `order`→warehouse_id/customer_id/audit_user_id、`oms_parcel`→warehouse_id。iot 侧 `iot_device`/`iot_env_data`→warehouse_id、`alarm_record`→warehouse_id + handled_user_id、`alarm_notify`→self(receiver_id)。同时作用于 SELECT / UPDATE / DELETE。

### 7.3 服务间调用鉴权与降级

```mermaid
flowchart TD
    A["业务方法发起 Feign 调用"] --> B["FeignConfig 拦截器"]
    B --> C["转发当前请求头的用户 token<br/>RequestContextHolder 取"]
    B --> D["无条件附加 SaSameUtil SAME_TOKEN 头"]
    C --> E["注册中心直连目标服务 lb 名称，不经网关"]
    D --> E
    E --> F{"目标服务内部守卫路径?<br/>admin /work/order/trigger<br/>iot /iot/command/** 与 /iot/device/internal/**<br/>order /order/parcel/internal/** 与 /order/internal/**<br/>logistics /logistics/track/internal/**"}
    F -->|是| G{"已登录?"}
    G -->|是| H["放行"]
    G -->|否| I["SaSameUtil.checkCurrentRequestToken"]
    F -->|否| H
    I --> J{"调用结果"}
    J -->|"FeignResult.isSuccess = code 2001 或 2002"| K["正常返回"]
    J -->|异常或失败| L["多数链路 try/catch + log.warn 降级，不阻断本地事务<br/>例外：客户投诉提交失败直接抛 工单提交失败，请稍后重试"]
```

### 7.4 统一异常与返回码

```mermaid
flowchart TD
    A["Controller 抛异常"] --> B["GlobalExceptionHandler @RestControllerAdvice"]
    B --> C{"异常类型"}
    C -->|MethodArgumentNotValid / ConstraintViolation| D1["5001，取首个字段错误"]
    C -->|ServiceException| D2["5001，透传业务文案"]
    C -->|NotLogin / ReLogin| D3["4011 需重新登录"]
    C -->|NotRole / NotPermission| D4["4031 角色或权限不足"]
    C -->|MaxUploadSizeExceeded| D5["5001 上传文件过大"]
    C -->|Exception| D6["log.error + 5001 系统异常，请联系管理员"]
    D1 --> E["HTTP 200 + Result JSON"]
    D2 --> E
    D3 --> E
    D4 --> E
    D5 --> E
    D6 --> E
    E --> F["jiyun-ui request.ts 按码值判定<br/>2001/2002 成功，4011 跳登录（并发只跳一次），4031 权限提示"]
```

序列化约定：`Long`/`long` → String（雪花 ID 防 JS 精度丢失，分页 `total` 也是字符串）；时间固定 `yyyy-MM-dd HH:mm:ss`。JSON 键的下划线风格来自 Nacos `shared-jackson-config.yaml` 的 `property-naming-strategy: SNAKE_CASE`（非 jiyun-common 代码内配置），前端在 `utils/case.ts` + 请求拦截器做深度键名双向转换。

---

## 8. 端到端全链路

```mermaid
sequenceDiagram
    autonumber
    participant CU as 客户
    participant GW as gateway :33330
    participant OD as jiyun-order
    participant WH as jiyun-warehouse
    participant IoT as jiyun-iot
    participant LG as jiyun-logistics
    participant AD as jiyun-admin

    CU->>GW: POST /order/customer 下单
    GW->>GW: 匹配 /order/customer/** 校验快照含 customer 角色
    GW->>OD: 转发
    OD->>OD: order PENDING_AUDIT + oms_parcel PENDING_INBOUND
    OD-->>CU: 订单号 ODyyyyMMddNNNN

    Note over OD: 员工审核
    OD->>OD: PUT /order/audit → AUDITED（CAS）

    Note over IoT,WH: 入库质检
    IoT->>IoT: MQTT warehouse/inbound/{deviceId}
    IoT->>WH: Feign POST /wms/inbound/report（网关白名单）
    WH->>IoT: GET /iot/device/internal/{id}/warehouse 取仓库
    WH->>OD: GET /order/parcel/internal/match-by-rfid 自动匹配
    OD-->>WH: 包裹信息（含申报重量）
    WH->>WH: 偏差 >5% → WEIGHT_ABNORMAL(2) 否则 MATCHED(1)
    WH->>OD: PUT /order/parcel/internal/weigh-result
    OD->>OD: 包裹 → WEIGH_DONE，Syncer 推订单 → WAREHOUSED
    OD->>LG: POST /logistics/track/internal/report（INBOUND / WEIGH）

    Note over WH,IoT: 分拣
    WH->>WH: POST /wms/sort/task（通道校验，QUEUED）
    WH->>IoT: PUT /iot/command/publish（sort/cmd/{deviceId}）
    IoT->>IoT: MQTT 下发，订单包裹 TO_SORT / SORT_START
    IoT->>WH: sort/result → PUT /wms/sort/task/finish 或 jam
    WH->>OD: advance SORT_DONE → 包裹 SORTED
    WH->>WH: 卡货则 intervene 并计绩效

    Note over LG: 路径规划与发车
    LG->>LG: POST /logistics/route（载重 + 骑手空闲校验，NN/GREEDY/GA）
    LG->>LG: PUT /logistics/route/assign 派单
    LG->>LG: start 发车 GENERATED→DELIVERING，骑手 DELIVERING
    LG->>OD: list-by-order + advance OUTBOUND / TRANSPORT
    OD->>LG: 上报轨迹 OUTBOUND / TRANSPORT
    OD->>OD: Syncer 推订单 → DISPATCHED → IN_TRANSIT

    Note over LG: 送达
    LG->>LG: stop/arrive → stop/sign
    LG->>OD: advance SIGN → 包裹 SIGNED
    OD->>OD: 全部签收 → 订单 SIGNED + signTime
    LG->>LG: 全部途经点终态 → 方案 FINISHED，骑手释放 FREE
    LG->>IoT: 面单 oled/cmd/{deviceId} 推送

    Note over IoT,AD: 异常旁路
    IoT->>IoT: 告警引擎命中（阈值 + duration + 冷却）
    IoT->>AD: 紧急告警 Feign /work/order/trigger（SpEL 规则匹配 + 自动指派）
    AD->>AD: 工单 0→1，全流程 CAS 流转 + work_order_flow
    CU->>OD: POST /order/customer/{id}/complaint
    OD->>AD: POST /work/order/internal/from-customer（woType=4）
```

链路保障：
- 每一步状态变更都是 CAS 条件更新，并发下 0 行即失败重试，无脏推进。
- 所有跨服务调用异常仅 `log.warn` 降级（客户投诉除外），对端不可用不阻断本地事务。
- 前端统一入口 33330；设备回调与公开验证接口走白名单，其余统一校验 sys_user 会话（员工与客户同一套 token），再按会话快照里的角色裁客户端路由与管理端路由。
