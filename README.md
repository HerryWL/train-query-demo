# 火车票车次列表查询 Demo

基于简历「火车票项目」还原的核心技术方案可运行 Demo。聚焦车次列表查询链路，落地 **7 个核心技术亮点**。

## 一、技术栈

| 项 | 选型 |
| --- | --- |
| JDK | 21 |
| 框架 | Spring Boot 3.2.5 |
| 服务通信 | Apache Dubbo 3.2.14 + Zookeeper 注册中心 |
| 缓存 | Redis（L2）+ Caffeine（L1） |
| MQ | RocketMQ 2.3.0 |
| DB | MySQL + MyBatis（连接配置留空，待填写） |
| 构建 | Maven 3.9 |

## 二、模块结构

```
train-query-demo/
├── train-common/            # 统一模型 TrainInfo/SeatInfo、DTO、Dubbo RPC 接口
├── train-supplier-service/  # 服务二：供应商数据标准化（Dubbo Provider，端口 8081/20880）
└── train-api-service/       # 服务一：对外查询接口 + 高并发组件（Dubbo Consumer，端口 8080）
```

## 三、7 个核心技术亮点对照

| # | 亮点 | 代码位置 |
| --- | --- | --- |
| 1 | 两服务 Dubbo 拆分 | `TrainQueryRpcService`（common）+ `@DubboService` / `@DubboReference` |
| 2 | 接口字段命名映射 | `supplier/mapping/FieldMappingService.java` + 3 家 `adapter/` |
| 3 | 多级缓存 L1+L2 | `api/cache/MultiLevelCache.java` + `component/RedisCacheComponent.java` |
| 4 | 热门线路主动缓存 | `api/cache/HotLineWarmer.java`（`@Scheduled` 定时预热） |
| 5 | 请求合并 singleflight | `api/merge/RequestMerger.java` |
| 6 | 限流 + 熔断 + 降级 | `api/limit/TokenBucketLimiter.java` + `supplier/route/SupplierHealthChecker.java` + `TrainQueryService.degraded()` |
| 7 | MQ 异步化 | `component/MqEventPublisher.java` + `event/QueryHeatListener.java` |

> 关键认知：各供应商票源均来自 12306，车次 / 坐席 / 余票数据值一致，差异只在接口字段命名。因此 `FieldMappingService` 只做**字段名映射**，不做数据内容转换。

## 四、核心流程

```mermaid
flowchart TD
    A["用户查询 /api/train/list"] --> B["参数校验 + 令牌桶限流"]
    B -->|超阈| Z1["降级:读缓存/空结果"]
    B --> C["多级缓存 L1 Caffeine"]
    C -->|命中| R["返回 CACHE_L1"]
    C --> D{"L2 Redis 命中?"}
    D -->|是| E["回填 L1"] --> R2["返回 CACHE_L2"]
    D -->|否| F["请求合并 singleflight"]
    F --> G["Dubbo 调用供应商平台"]
    G --> H["供应商适配器(3家字段各异)"]
    H --> I["字段命名映射→统一模型"]
    I --> J["去重/排序+回填 L1/L2"]
    J --> R3["返回 SUPPLIER"]
    B -.旁路.-> M["MQ 异步上报查询热度"]
```

## 五、配置说明（重要）

所有外部中间件连接配置**均已留空占位**，需你后续填写。两种方式：

**方式 A：改 application.yml** — 直接填对应服务的 `src/main/resources/application.yml`。

**方式 B：环境变量启动** — 推荐，不改代码：

| 环境变量 | 说明 | 对应服务 |
| --- | --- | --- |
| `ZK_ADDRESS` | Zookeeper 地址，如 `127.0.0.1:2181` | 两个服务 |
| `REDIS_HOST` | Redis 地址 | api-service |
| `REDIS_PORT` | Redis 端口，默认 6379 | api-service |
| `REDIS_PASSWORD` | Redis 密码 | api-service |
| `ROCKETMQ_NAMESRV` | RocketMQ NameServer 地址 | api-service |
| `TRAIN_DB_URL` | MySQL JDBC URL | supplier-service |
| `TRAIN_DB_USER` | MySQL 用户名 | supplier-service |
| `TRAIN_DB_PASSWORD` | MySQL 密码 | supplier-service |

## 六、运行方式

### 0. 前置：启动中间件

依次启动 **Zookeeper、Redis、RocketMQ(NameServer+Broker)、MySQL**，并按上表填好配置。

### 1. 编译

```bash
cd train-query-demo
mvn clean package -DskipTests
```

### 2. 启动服务二（供应商标准化服务）

```bash
java -jar train-supplier-service/target/train-supplier-service-1.0.0.jar
```

### 3. 启动服务一（对外查询服务）

```bash
java -jar train-api-service/target/train-api-service-1.0.0.jar
```

### 4. 验证

```bash
# 健康检查
curl http://localhost:8080/api/train/health

# 车次查询（首次返回 source=SUPPLIER，再次返回 CACHE_L1/CACHE_L2）
curl "http://localhost:8080/api/train/list?from=SHA&to=BJP&date=2026-11-22"

# 指定供应商
curl "http://localhost:8080/api/train/list?from=SHA&to=BJP&date=2026-11-22&supplier=SUPPLIER_A"
```

响应示例：

```json
{
  "code": 0,
  "message": "success",
  "source": "SUPPLIER",
  "trains": [
    {
      "trainNo": "G12",
      "trainType": "G",
      "depStation": "出发站",
      "depTime": "08:00",
      "arrStation": "到达站",
      "arrTime": "12:30",
      "duration": 270,
      "seats": [
        { "seatType": "SECOND", "remain": 35, "price": 553.0, "status": "AVAILABLE" }
      ],
      "source": "SUPPLIER_A"
    }
  ]
}
```

观察 `source` 字段变化即可验证多级缓存：第一次 `SUPPLIER`（回源）→ 第二次 `CACHE_L2` → 第三次 `CACHE_L1`。

## 七、验证边界与已知限制

- 本机未启动 Redis / RocketMQ / Zookeeper / MySQL，交付时**仅保证编译通过**，无法端到端运行。填好配置并启动中间件后可完整验证。
- 3 家供应商为 Mock 适配器（内置同源 12306 的假数据），用于演示字段命名差异，非真实供应商接口。
- 熔断、限流、请求合并为便于讲解的简化实现，生产环境建议替换为 Sentinel / Resilience4j 等成熟组件。
- `dubbo.consumer.check=false`，允许服务一在服务二未启动时也能启动（便于单独调试）。
