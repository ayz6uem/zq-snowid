# 分布式唯一ID生成服务 API 文档

## 目录

1. [概述](#1-概述)
2. [Snowflake 算法位分配图解](#2-snowflake-算法位分配图解)
3. [各业务线默认配置表](#3-各业务线默认配置表)
4. [时钟回拨处理策略说明](#4-时钟回拨处理策略说明)
5. [API 接口](#5-api-接口)

---

## 1. 概述

本服务基于改进型 Snowflake 算法实现分布式唯一 ID 生成，具有以下特性：

- **支持自定义位分配**：可根据业务需求调整 timestamp/workerId/sequence 的位数
- **多业务线隔离**：不同业务类型（ORDER/PAYMENT/LOGISTICS/USER）使用独立的 ID 序列
- **时钟回拨防护**：提供多种时钟回拨处理策略
- **批量生成**：支持单次批量生成最多 1000 个连续递增的 ID
- **ID 可解析**：可从生成的 ID 中还原出 timestamp、workerId、sequence 等信息

---

## 2. Snowflake 算法位分配图解

### 2.1 标准位分配结构（64位）

```
+---------------------------------------------------------------------------------------------------------+
|                                          64-bit Long Integer                                            |
+--------+---------------------------------------+----------------------+--------------------------------+
| 符号位  |               时间戳                    |      工作机器ID      |            序列号              |
| (1bit) |            (timestampBits)             |    (workerIdBits)   |        (sequenceBits)          |
+--------+---------------------------------------+----------------------+--------------------------------+
|   0    | 00000000000000000000000000000000000 | 0000000000           | 000000000000                   |
+--------+---------------------------------------+----------------------+--------------------------------+
                                                             |
                                                             V
                                    +------------------------------------------------+
                                    |  各段含义说明                                   |
                                    +------------------------------------------------+
                                    | 1. 符号位: 固定为0，保证ID为正数               |
                                    | 2. 时间戳: 当前时间与起始时间的毫秒差值         |
                                    | 3. 工作机器ID: 分布式环境下的唯一节点标识       |
                                    | 4. 序列号: 同一毫秒内的自增序列                 |
                                    +------------------------------------------------+
```

### 2.2 位分配约束条件

| 字段 | 最小值 | 最大值 | 默认值 | 说明 |
|-----|-------|-------|-------|-----|
| timestampBits | 39 | 43 | 41 | 时间戳位数，决定ID使用年限 |
| workerIdBits | 5 | 12 | 10 | 工作机器ID位数，决定最大节点数 |
| sequenceBits | 10 | 15 | 12 | 序列号位数，决定每毫秒最大ID数 |

**重要约束**：timestampBits + workerIdBits + sequenceBits = 63

### 2.3 位分配计算示例

**默认配置：41-10-12**
```
timestampBits = 41
workerIdBits = 10
sequenceBits = 12
总计：41 + 10 + 12 = 63 位

时间戳最大值：2^41 - 1 = 2199023255551 毫秒 ≈ 69.7 年
最大节点数：2^10 = 1024 个节点
每毫秒最大ID数：2^12 = 4096 个ID/毫秒
```

**高可用性配置：42-8-13**
```
timestampBits = 42
workerIdBits = 8
sequenceBits = 13
总计：42 + 8 + 13 = 63 位

时间戳最大值：2^42 - 1 = 4398046511103 毫秒 ≈ 139.4 年
最大节点数：2^8 = 256 个节点
每毫秒最大ID数：2^13 = 8192 个ID/毫秒
```

---

## 3. 各业务线默认配置表

| 业务类型 (bizType) | 时间戳位数 (timestampBits) | 工作机器ID位数 (workerIdBits) | 序列号位数 (sequenceBits) | 默认workerId | 起始时间戳 (epoch) |
|-------------------|----------------------------|------------------------------|---------------------------|-------------|-------------------|
| ORDER | 41 | 10 | 12 | 0 | 2020-01-01 00:00:00 |
| PAYMENT | 41 | 10 | 12 | 1 | 2020-01-01 00:00:00 |
| LOGISTICS | 41 | 10 | 12 | 2 | 2020-01-01 00:00:00 |
| USER | 41 | 10 | 12 | 3 | 2020-01-01 00:00:00 |

### 3.1 配置说明

- **起始时间戳 (epoch)**：默认设置为 2020-01-01 00:00:00，对应的毫秒时间戳为 `1577808000000`
- **ID 使用年限**：使用 41 位时间戳时，可使用约 69 年（到 2089 年）
- **各业务线独立**：每个 bizType 拥有独立的配置和 ID 序列，互不干扰

---

## 4. 时钟回拨处理策略说明

### 4.1 什么是时钟回拨？

在分布式系统中，服务器时钟可能因为以下原因发生回拨：
1. **NTP 时间同步**：服务器定期与 NTP 服务器同步时间，可能导致时钟回拨
2. **人工调整**：运维人员手动调整服务器时间
3. **虚拟机恢复**：虚拟机从快照恢复时，时钟可能回拨到过去的时间点
4. **闰秒调整**：操作系统处理闰秒时可能导致时钟异常

### 4.2 时钟回拨检测机制

每次生成 ID 时执行以下检查：

```
1. 获取当前时间戳 currentTimestamp
2. 与上次生成 ID 的时间戳 lastTimestamp 比较
3. 如果 currentTimestamp < lastTimestamp，则检测到时钟回拨
```

### 4.3 三种处理策略

#### 策略一：WAIT（等待策略）- 默认

**适用场景**：轻微时钟回拨（如 NTP 校准）

**处理流程**：
```
检测到时钟回拨
    |
    V
计算回拨时间差 offset = lastTimestamp - currentTimestamp
    |
    V
offset <= 阈值 (默认 100ms)?
    |           |
   是          否
    |           |
    V           V
等待时钟追上    抛出 ClockBackwardException
(最大等待 1000ms)
    |
    V
等待超时?
    |     |
   是    否
    |     |
    V     V
抛出异常  继续生成ID
```

**配置参数**：
```yaml
snowid:
  clock-backward-policy: WAIT
  max-wait-time-ms: 1000      # 最大等待时间（毫秒）
  max-clock-backward-threshold-ms: 100  # 等待阈值（毫秒）
```

#### 策略二：REJECT（拒绝策略）

**适用场景**：强一致性要求的业务

**处理流程**：
```
检测到时钟回拨
    |
    V
立即抛出 ClockBackwardException
    |
    V
由业务层决定如何处理
```

**配置参数**：
```yaml
snowid:
  clock-backward-policy: REJECT
```

#### 策略三：ADVANCED（高级策略）

**适用场景**：高可用性要求的分布式系统

**处理流程**：
```
检测到时钟回拨
    |
    V
计算回拨时间差 offset
    |
    V
offset <= 阈值?
    |           |
   是          否
    |           |
    V           V
等待时钟追上    建议切换 workerId
                抛出 ClockBackwardException
```

**配置参数**：
```yaml
snowid:
  clock-backward-policy: ADVANCED
  max-wait-time-ms: 1000
  max-clock-backward-threshold-ms: 100
```

### 4.4 策略选择建议

| 业务场景 | 推荐策略 | 理由 |
|---------|---------|-----|
| 普通订单系统 | WAIT | NTP 同步导致的轻微回拨可通过等待解决 |
| 支付系统 | REJECT | 强一致性要求，不容许时间倒流 |
| 分布式集群 | ADVANCED | 可通过切换 workerId 实现高可用 |

---

## 5. API 接口

### 5.1 生成单个 ID

**接口地址**：`POST /api/ids/generate`

**请求示例**：
```json
{
  "bizType": "ORDER"
}
```

**请求参数**：
| 参数 | 类型 | 必填 | 说明 |
|-----|------|-----|-----|
| bizType | string | 是 | 业务类型：ORDER/PAYMENT/LOGISTICS/USER |

**响应示例**：
```json
{
  "success": true,
  "message": "ID generated successfully",
  "data": 1234567890123456789,
  "timestamp": "2024-05-20T10:30:00"
}
```

---

### 5.2 批量生成 ID

**接口地址**：`POST /api/ids/generate/batch`

**请求示例**：
```json
{
  "bizType": "ORDER",
  "count": 10
}
```

**请求参数**：
| 参数 | 类型 | 必填 | 说明 |
|-----|------|-----|-----|
| bizType | string | 是 | 业务类型：ORDER/PAYMENT/LOGISTICS/USER |
| count | integer | 否 | 生成数量，默认 10，最大 1000 |

**响应示例**：
```json
{
  "success": true,
  "message": "Batch IDs generated successfully",
  "data": [
    1234567890123456789,
    1234567890123456790,
    1234567890123456791
  ],
  "timestamp": "2024-05-20T10:30:00"
}
```

**重要特性**：
- 批量生成的 ID 保证**连续递增**且**不重复**
- 数量上限为 1000，超出会返回错误

---

### 5.3 解析 ID

**接口地址**：`GET /api/ids/parse/{id}`

**请求示例**：
```
GET /api/ids/parse/1234567890123456789
```

**路径参数**：
| 参数 | 类型 | 必填 | 说明 |
|-----|------|-----|-----|
| id | long | 是 | 要解析的 Snowflake ID |

**响应示例**：
```json
{
  "success": true,
  "message": "ID parsed successfully",
  "data": {
    "snowflakeId": 1234567890123456789,
    "timestamp": 1716200000000,
    "workerId": 0,
    "sequence": 1,
    "timestampBits": 41,
    "workerIdBits": 10,
    "sequenceBits": 12,
    "epoch": 1577808000000,
    "dateTime": "2024-05-20T10:33:20"
  },
  "timestamp": "2024-05-20T10:30:00"
}
```

**响应字段说明**：
| 字段 | 类型 | 说明 |
|-----|------|-----|
| snowflakeId | long | 原始 ID |
| timestamp | long | 时间戳（毫秒） |
| workerId | long | 工作机器 ID |
| sequence | long | 序列号 |
| timestampBits | integer | 时间戳位数 |
| workerIdBits | integer | 工作机器 ID 位数 |
| sequenceBits | integer | 序列号位数 |
| epoch | long | 起始时间戳 |
| dateTime | string | 可读日期时间 |

---

### 5.4 查询所有配置

**接口地址**：`GET /api/ids/config`

**请求示例**：
```
GET /api/ids/config
```

**响应示例**：
```json
{
  "success": true,
  "message": "Success",
  "data": [
    {
      "id": 1,
      "bizType": "ORDER",
      "workerId": 0,
      "sequenceBits": 12,
      "timestampBits": 41,
      "maxSequence": 4095,
      "status": "ACTIVE",
      "createdAt": "2024-05-20T10:00:00",
      "updatedAt": null
    },
    {
      "id": 2,
      "bizType": "PAYMENT",
      "workerId": 1,
      "sequenceBits": 12,
      "timestampBits": 41,
      "maxSequence": 4095,
      "status": "ACTIVE",
      "createdAt": "2024-05-20T10:00:00",
      "updatedAt": null
    }
  ],
  "timestamp": "2024-05-20T10:30:00"
}
```

---

### 5.5 更新指定业务线配置

**接口地址**：`PUT /api/ids/config/{bizType}`

**请求示例**：
```
PUT /api/ids/config/ORDER
Content-Type: application/json

{
  "timestampBits": 42,
  "workerIdBits": 8,
  "sequenceBits": 13,
  "workerId": 5
}
```

**路径参数**：
| 参数 | 类型 | 必填 | 说明 |
|-----|------|-----|-----|
| bizType | string | 是 | 业务类型：ORDER/PAYMENT/LOGISTICS/USER |

**请求参数**：
| 参数 | 类型 | 必填 | 说明 |
|-----|------|-----|-----|
| timestampBits | integer | 是 | 时间戳位数，39-43 |
| workerIdBits | integer | 是 | 工作机器ID位数，5-12 |
| sequenceBits | integer | 是 | 序列号位数，10-15 |
| workerId | long | 否 | 工作机器ID，需在有效范围内 |

**约束条件**：
- timestampBits + workerIdBits + sequenceBits = 63
- 各字段值需在允许范围内

**响应示例**：
```json
{
  "success": true,
  "message": "Configuration updated successfully",
  "data": {
    "id": 1,
    "bizType": "ORDER",
    "workerId": 5,
    "sequenceBits": 13,
    "timestampBits": 42,
    "maxSequence": 8191,
    "status": "ACTIVE",
    "createdAt": "2024-05-20T10:00:00",
    "updatedAt": "2024-05-20T10:30:00"
  },
  "timestamp": "2024-05-20T10:30:00"
}
```

---

### 5.6 查询 Worker 运行状态

**接口地址**：`GET /api/ids/status`

**请求示例**：
```
GET /api/ids/status
```

**响应示例**：
```json
{
  "success": true,
  "message": "Success",
  "data": [
    {
      "bizType": "ORDER",
      "workerId": 0,
      "lastTimestamp": 1716200000000,
      "lastSequence": 5,
      "lastGeneratedAt": "2024-05-20T10:33:20",
      "isActive": true,
      "idsGeneratedTotal": 10000
    },
    {
      "bizType": "PAYMENT",
      "workerId": 1,
      "lastTimestamp": 1716200001000,
      "lastSequence": 0,
      "lastGeneratedAt": "2024-05-20T10:33:21",
      "isActive": true,
      "idsGeneratedTotal": 5000
    }
  ],
  "timestamp": "2024-05-20T10:30:00"
}
```

**响应字段说明**：
| 字段 | 类型 | 说明 |
|-----|------|-----|
| bizType | string | 业务类型 |
| workerId | long | 工作机器 ID |
| lastTimestamp | long | 最后生成 ID 的时间戳 |
| lastSequence | long | 最后生成 ID 的序列号 |
| lastGeneratedAt | string | 最后生成 ID 的时间 |
| isActive | boolean | 是否激活 |
| idsGeneratedTotal | long | 累计生成 ID 数量 |

---

## 6. 错误码说明

| HTTP 状态码 | 错误类型 | 说明 |
|------------|---------|-----|
| 400 | BAD_REQUEST | 请求参数错误 |
| 404 | NOT_FOUND | 业务类型不存在 |
| 409 | CONFLICT | 时钟回拨 |
| 500 | INTERNAL_SERVER_ERROR | 服务器内部错误 |
| 503 | SERVICE_UNAVAILABLE | 服务暂时不可用（如序列号溢出） |

---

## 7. 在线 API 文档

启动服务后，可访问以下地址查看 Swagger 文档：

- **Swagger UI**: `http://localhost:8080/swagger-ui.html`
- **OpenAPI JSON**: `http://localhost:8080/v3/api-docs`

---

## 附录：位分配快速参考表

| 时间戳位数 | 使用年限 | 最大节点数 (workerIdBits=10) | 每毫秒最大ID数 (sequenceBits=12) |
|-----------|---------|------------------------------|---------------------------------|
| 39 | 17.4年 | 1024 | 4096 |
| 40 | 34.8年 | 1024 | 4096 |
| 41 (默认) | 69.7年 | 1024 | 4096 |
| 42 | 139.4年 | 1024 | 4096 |
| 43 | 278.8年 | 1024 | 4096 |

| 序列号位数 | 每毫秒最大ID数 |
|-----------|--------------|
| 10 | 1024 |
| 11 | 2048 |
| 12 (默认) | 4096 |
| 13 | 8192 |
| 14 | 16384 |
| 15 | 32768 |

| 工作机器ID位数 | 最大节点数 |
|--------------|-----------|
| 5 | 32 |
| 6 | 64 |
| 7 | 128 |
| 8 | 256 |
| 9 | 512 |
| 10 (默认) | 1024 |
| 11 | 2048 |
| 12 | 4096 |
