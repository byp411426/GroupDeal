# Kafka 用户行为埋点 + 实时数据看板 — 完整实施方案

> 本文档为**可直接交付 AI/开发者执行**的实施规划。所有路径、类名、配置、代码骨架均与 GroupDeal 项目现状核对过，按顺序执行即可。
>
> 编写日期：2026-07-24
> 前置状态：项目已完成好友社交、排行榜、拼团到期退款、风控引擎、通知中心、邀请助力，全部编译通过。

---

## 一、背景与目标

### 1.1 背景

GroupDeal 当前消息中间件全部使用 RabbitMQ（7 组 Exchange/Queue：支付成功、退款指令、退款结果、库存回滚、拼团到期、通知分发 Fanout、邀请助力），承载**业务消息**（不能丢、要事务语义、低延迟）。

本方案引入 Kafka 承载**数据流消息**（用户行为埋点），形成双 MQ 分工：

| | RabbitMQ | Kafka |
|---|---|---|
| 消息性质 | 业务指令（退款、通知） | 行为数据流（埋点） |
| 可靠性要求 | 一条不能丢 | 允许极小概率丢失 |
| 吞吐特征 | 低频、低延迟 | 高频、批量 |
| 消费特征 | 一次消费 | 可回溯重放、多消费组 |

### 1.2 目标（最小闭环）

```
用户操作(浏览/锁单/成团/助力)
  → 业务代码异步发埋点事件 → Kafka topic: groupdeal.user.behavior.log
  → 消费者聚合统计（按天维度计数）写入 Redis
  → 看板接口 GET /api/v1/gbm/dashboard/query_realtime_data 读 Redis 返回
```

### 1.3 明确不做（本期范围外）

- 不做行为数据落 MySQL（纯 Redis 聚合）
- 不做 Kafka 集群（单机 KRaft 模式）
- 不做 Flink/Stream 处理（消费者内直接聚合）
- 不动现有任何 RabbitMQ 链路

---

## 二、技术事实（已核对，执行时不要偏离）

| 项 | 值 |
|---|---|
| Spring Boot 父版本 | `3.4.3`（根 pom 的 parent）→ **spring-kafka 版本由 BOM 管理，不要写版本号** |
| Java 版本 | 17 |
| 注解包 | `jakarta.annotation.Resource`（不是 javax） |
| JSON 库 | `com.alibaba.fastjson2.JSON` |
| Lombok | `@Data @Builder @AllArgsConstructor @NoArgsConstructor` / `@Slf4j` |
| 统一响应 | `cn.byp.api.response.Response<T>`（字段 code/info/data，用 Builder 构建） |
| 响应码枚举 | `cn.byp.types.enums.ResponseCode`（SUCCESS/UN_ERROR/ILLEGAL_PARAMETER） |
| Redis 服务 | `cn.byp.infrastructure.redis.IRedisService`（Redisson 封装，有 incr/incrBy/getValue/setValue/isExists 等） |
| 雪花 ID | `cn.byp.types.common.SnowflakeIdGenerator.getInstance().nextIdStr()` |
| 模块依赖 | trigger → api/types/domain/infrastructure；domain → types（**domain 严禁 import infrastructure**）；app → trigger/infrastructure |
| 配置文件 | `GroupDeal-app/src/main/resources/application-dev.yml`（dev 为默认激活 profile） |
| MQ 常量约定 | `cn.byp.types.mq.XxxMqConstants`（private 构造器 + public static final String） |
| Redis key 约定 | `groupdeal:` 前缀，冒号分隔 |
| 接口路径约定 | `/api/v1/gbm/<域名>/<snake_case动作>` |
| 编译验证命令 | 项目根目录执行 `mvn compile -q`（必须零 ERROR） |

### 2.1 已知坑（前期踩过，必须规避）

1. **命名冲突**：API 层接口（`cn.byp.api.IXxxService`）与 Domain 层接口（`cn.byp.domain.xxx.service.IXxxService`）如果同名，Controller 同时 import 会编译失败。**规避方式**：本方案 API 层接口命名为 `IDashboardService`，Domain 层服务直接注入**具体类** `DashboardService`（与 SocialController 注入 SocialService 具体类的做法一致）。
2. **DDD 依赖违规**：Domain 层组件不能 import `cn.byp.infrastructure.*`。Domain 通过 `adapter/repository` 端口接口访问基础设施，由 infrastructure 层实现。
3. **maven-compiler-plugin 是 3.0 老版本**：不支持某些新语法糖，代码保持常规写法（switch 表达式可用，record 不要用在跨模块 DTO）。
4. `@Component`/`@Service` 扫描范围：主启动类在 `cn.byp`，所有 `cn.byp.**` 包下的 Bean 自动扫描，无需额外配置。

---

## 三、架构设计

### 3.1 分层落位（严格遵循现有 DDD 结构）

```
GroupDeal-types          常量 + 消息体 + 行为类型枚举
  └── cn.byp.types.mq.UserBehaviorKafkaConstants
  └── cn.byp.types.mq.UserBehaviorMessage
  └── cn.byp.types.enums.UserBehaviorTypeEnum

GroupDeal-domain         看板域（纯业务，不碰 Kafka/Redis 具体实现）
  └── cn.byp.domain.dashboard.model.entity.DashboardDataEntity
  └── cn.byp.domain.dashboard.adapter.repository.IDashboardRepository   (端口)
  └── cn.byp.domain.dashboard.service.IDashboardService
  └── cn.byp.domain.dashboard.service.DashboardService

GroupDeal-infrastructure 仓库实现（Redis 聚合读写）
  └── cn.byp.infrastructure.adapter.repository.DashboardRepository

GroupDeal-trigger        Kafka 生产者 + 消费者 + HTTP 看板接口
  └── cn.byp.trigger.kafka.UserBehaviorEventPublisher    (生产者，KafkaTemplate)
  └── cn.byp.trigger.kafka.UserBehaviorKafkaListener     (消费者，@KafkaListener)
  └── cn.byp.trigger.http.DashboardController

GroupDeal-api            对外接口定义
  └── cn.byp.api.IDashboardService
  └── cn.byp.api.dto.DashboardDataResponseDTO

GroupDeal-app            配置
  └── cn.byp.config.KafkaConfig                          (Topic Bean)
  └── application-dev.yml 增加 spring.kafka 配置
```

**设计说明**：
- 生产者/消费者放 trigger 层，与现有 `TeamExpireJob` 直接用 `RabbitTemplate`、`TeamExpireMessageListener` 用 `@RabbitListener` 的模式完全一致。
- 消费者收到消息后调用 **Domain 层 DashboardService**，由它通过 `IDashboardRepository` 端口写 Redis——保持 Domain 层不知道 Kafka 存在。

### 3.2 Kafka Topic 设计

| 项 | 值 | 理由 |
|---|---|---|
| Topic 名 | `groupdeal.user.behavior.log` | 与 RabbitMQ 常量命名风格一致 |
| 分区数 | 3 | 单机演示够用，key 用 userId 保证同一用户行为有序 |
| 副本数 | 1 | 单机 |
| 消费组 | `groupdeal-dashboard-group` | 看板聚合消费组；未来风控可加第二个消费组重复消费同一份数据（这是选 Kafka 的核心理由，面试要讲） |
| 消息 key | userId | 同一用户路由到同一分区 |
| 消息 value | UserBehaviorMessage 的 JSON 字符串 | 与 RabbitMQ 消息的 fastjson2 序列化方式一致 |

### 3.3 行为类型（4 种）

| 枚举值 | code | 触发点 |
|---|---|---|
| VIEW | `VIEW` | 商品拼团营销配置查询（首页浏览） |
| LOCK | `LOCK` | 锁单成功 |
| SETTLEMENT | `SETTLEMENT` | 结算成功（成团里程碑） |
| ASSIST | `ASSIST` | 邀请助力处理完成 |

### 3.4 Redis 聚合 Key 设计

全部使用 `IRedisService.incr()` 原子自增，天维度，过期 7 天（604800 秒）：

```
groupdeal:dashboard:{yyyyMMdd}:pv:view          当日浏览量
groupdeal:dashboard:{yyyyMMdd}:pv:lock          当日锁单量
groupdeal:dashboard:{yyyyMMdd}:pv:settlement    当日结算量
groupdeal:dashboard:{yyyyMMdd}:pv:assist        当日助力量
groupdeal:dashboard:{yyyyMMdd}:uv:{behaviorCode}  当日各行为 UV（Redis Set，SADD userId 后 SCARD）
```

UV 用 `IRedisService.addToSet(key, userId)` + 计数。注意：`IRedisService` 现有接口没有 `getSetSize`，**需要在 IRedisService/RedissonService 增加一个方法**（见 4.3 节文件清单第 14 项）。

转化率在查询时计算：`lock/view`、`settlement/lock`，不预存。

---

## 四、实施步骤（按序执行）

### Step 1：环境 — Docker Compose 增加 Kafka

**新建** `docs/dev-ops/docker-compose-kafka.yml`（风格对齐现有 docker-compose-rabbitmq.yml）：

```yaml
version: '3.9'
services:
  kafka:
    image: apache/kafka:3.7.0
    hostname: kafka
    restart: always
    ports:
      - "9092:9092"
    environment:
      KAFKA_NODE_ID: 1
      KAFKA_PROCESS_ROLES: broker,controller
      KAFKA_CONTROLLER_QUORUM_VOTERS: 1@kafka:9093
      KAFKA_LISTENERS: PLAINTEXT://0.0.0.0:9092,CONTROLLER://0.0.0.0:9093
      KAFKA_ADVERTISED_LISTENERS: PLAINTEXT://127.0.0.1:9092
      KAFKA_CONTROLLER_LISTENER_NAMES: CONTROLLER
      KAFKA_LISTENER_SECURITY_PROTOCOL_MAP: PLAINTEXT:PLAINTEXT,CONTROLLER:PLAINTEXT
      KAFKA_OFFSETS_TOPIC_REPLICATION_FACTOR: 1
      KAFKA_AUTO_CREATE_TOPICS_ENABLE: "true"
      TZ: Asia/Shanghai
    volumes:
      - kafka_data:/var/lib/kafka/data

volumes:
  kafka_data:
```

启动命令：`docker compose -f docs/dev-ops/docker-compose-kafka.yml up -d`

### Step 2：依赖 — 两个 pom 增加 spring-kafka

**修改** `GroupDeal-trigger/pom.xml` 和 `GroupDeal-app/pom.xml`，在 `<dependencies>` 中各增加（**不写 version，由 Boot 3.4.3 BOM 管理**）：

```xml
<dependency>
    <groupId>org.springframework.kafka</groupId>
    <artifactId>spring-kafka</artifactId>
</dependency>
```

### Step 3：配置 — application-dev.yml

**修改** `GroupDeal-app/src/main/resources/application-dev.yml`，在 `spring:` 节点下（与 rabbitmq 同级）增加：

```yaml
  kafka:
    bootstrap-servers: 127.0.0.1:9092
    producer:
      key-serializer: org.apache.kafka.common.serialization.StringSerializer
      value-serializer: org.apache.kafka.common.serialization.StringSerializer
      acks: 1
      retries: 1
      properties:
        linger.ms: 10
    consumer:
      group-id: groupdeal-dashboard-group
      key-deserializer: org.apache.kafka.common.serialization.StringDeserializer
      value-deserializer: org.apache.kafka.common.serialization.StringDeserializer
      auto-offset-reset: latest
      enable-auto-commit: true
```

> 说明：埋点数据允许极小概率丢失，故 `acks: 1` + 自动提交，换吞吐。这是与 RabbitMQ 业务消息的**核心差异**，面试话术素材。

### Step 4：types 层 — 常量 / 消息体 / 枚举（3 个新文件）

**4.1 新建** `GroupDeal-types/src/main/java/cn/byp/types/mq/UserBehaviorKafkaConstants.java`

```java
package cn.byp.types.mq;

/**
 * 用户行为埋点 Kafka 常量
 */
public final class UserBehaviorKafkaConstants {

    private UserBehaviorKafkaConstants() {
    }

    /** 用户行为日志 Topic */
    public static final String TOPIC = "groupdeal.user.behavior.log";
    /** 看板聚合消费组 */
    public static final String GROUP_DASHBOARD = "groupdeal-dashboard-group";

}
```

**4.2 新建** `GroupDeal-types/src/main/java/cn/byp/types/mq/UserBehaviorMessage.java`

```java
package cn.byp.types.mq;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.Date;

/**
 * 用户行为埋点消息
 */
@Data
@Builder
@AllArgsConstructor
@NoArgsConstructor
public class UserBehaviorMessage {

    private String messageId;
    /** 用户ID */
    private String userId;
    /** 行为类型：VIEW/LOCK/SETTLEMENT/ASSIST */
    private String behaviorType;
    /** 商品ID（可空） */
    private String goodsId;
    /** 活动ID（可空） */
    private Long activityId;
    /** 拼团组队ID（可空） */
    private String teamId;
    /** 渠道来源（可空） */
    private String source;
    private String channel;
    /** 行为发生时间 */
    private Date occurTime;

}
```

**4.3 新建** `GroupDeal-types/src/main/java/cn/byp/types/enums/UserBehaviorTypeEnum.java`

```java
package cn.byp.types.enums;

import lombok.AllArgsConstructor;
import lombok.Getter;

/**
 * 用户行为类型枚举
 */
@Getter
@AllArgsConstructor
public enum UserBehaviorTypeEnum {

    VIEW("VIEW", "商品浏览"),
    LOCK("LOCK", "锁单"),
    SETTLEMENT("SETTLEMENT", "结算成团"),
    ASSIST("ASSIST", "邀请助力");

    private final String code;
    private final String desc;

}
```

### Step 5：domain 层 — 看板域（4 个新文件）

**5.1 新建** `GroupDeal-domain/src/main/java/cn/byp/domain/dashboard/model/entity/DashboardDataEntity.java`

```java
package cn.byp.domain.dashboard.model.entity;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * 看板实时数据实体
 */
@Data
@Builder
@AllArgsConstructor
@NoArgsConstructor
public class DashboardDataEntity {

    /** 统计日期 yyyyMMdd */
    private String statDate;
    /** 浏览 PV/UV */
    private long viewPv;
    private long viewUv;
    /** 锁单 PV/UV */
    private long lockPv;
    private long lockUv;
    /** 结算 PV/UV */
    private long settlementPv;
    private long settlementUv;
    /** 助力 PV/UV */
    private long assistPv;
    private long assistUv;
    /** 浏览→锁单转化率（%，保留2位） */
    private double lockConversionRate;
    /** 锁单→结算转化率（%，保留2位） */
    private double settlementConversionRate;

}
```

**5.2 新建** `GroupDeal-domain/src/main/java/cn/byp/domain/dashboard/adapter/repository/IDashboardRepository.java`

```java
package cn.byp.domain.dashboard.adapter.repository;

/**
 * 看板域仓库接口
 */
public interface IDashboardRepository {

    /** 行为 PV +1 */
    void incrBehaviorPv(String statDate, String behaviorCode);

    /** 行为 UV 记录用户 */
    void recordBehaviorUv(String statDate, String behaviorCode, String userId);

    /** 查询行为 PV */
    long queryBehaviorPv(String statDate, String behaviorCode);

    /** 查询行为 UV */
    long queryBehaviorUv(String statDate, String behaviorCode);

}
```

**5.3 新建** `GroupDeal-domain/src/main/java/cn/byp/domain/dashboard/service/IDashboardService.java`

```java
package cn.byp.domain.dashboard.service;

import cn.byp.domain.dashboard.model.entity.DashboardDataEntity;

/**
 * 看板服务接口
 */
public interface IDashboardService {

    /** 记录一次用户行为（由 Kafka 消费者调用） */
    void recordBehavior(String userId, String behaviorCode);

    /** 查询指定日期实时看板数据，statDate 格式 yyyyMMdd，null 表示今天 */
    DashboardDataEntity queryRealtimeData(String statDate);

}
```

**5.4 新建** `GroupDeal-domain/src/main/java/cn/byp/domain/dashboard/service/DashboardService.java`

```java
package cn.byp.domain.dashboard.service;

import cn.byp.domain.dashboard.adapter.repository.IDashboardRepository;
import cn.byp.domain.dashboard.model.entity.DashboardDataEntity;
import cn.byp.types.enums.UserBehaviorTypeEnum;
import jakarta.annotation.Resource;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.lang3.StringUtils;
import org.springframework.stereotype.Service;

import java.text.SimpleDateFormat;
import java.util.Date;

/**
 * 看板服务实现
 */
@Slf4j
@Service
public class DashboardService implements IDashboardService {

    @Resource
    private IDashboardRepository repository;

    @Override
    public void recordBehavior(String userId, String behaviorCode) {
        if (StringUtils.isBlank(userId) || StringUtils.isBlank(behaviorCode)) return;
        String statDate = new SimpleDateFormat("yyyyMMdd").format(new Date());
        repository.incrBehaviorPv(statDate, behaviorCode);
        repository.recordBehaviorUv(statDate, behaviorCode, userId);
    }

    @Override
    public DashboardDataEntity queryRealtimeData(String statDate) {
        if (StringUtils.isBlank(statDate)) {
            statDate = new SimpleDateFormat("yyyyMMdd").format(new Date());
        }
        long viewPv = repository.queryBehaviorPv(statDate, UserBehaviorTypeEnum.VIEW.getCode());
        long lockPv = repository.queryBehaviorPv(statDate, UserBehaviorTypeEnum.LOCK.getCode());
        long settlementPv = repository.queryBehaviorPv(statDate, UserBehaviorTypeEnum.SETTLEMENT.getCode());
        long assistPv = repository.queryBehaviorPv(statDate, UserBehaviorTypeEnum.ASSIST.getCode());

        return DashboardDataEntity.builder()
                .statDate(statDate)
                .viewPv(viewPv)
                .viewUv(repository.queryBehaviorUv(statDate, UserBehaviorTypeEnum.VIEW.getCode()))
                .lockPv(lockPv)
                .lockUv(repository.queryBehaviorUv(statDate, UserBehaviorTypeEnum.LOCK.getCode()))
                .settlementPv(settlementPv)
                .settlementUv(repository.queryBehaviorUv(statDate, UserBehaviorTypeEnum.SETTLEMENT.getCode()))
                .assistPv(assistPv)
                .assistUv(repository.queryBehaviorUv(statDate, UserBehaviorTypeEnum.ASSIST.getCode()))
                .lockConversionRate(rate(lockPv, viewPv))
                .settlementConversionRate(rate(settlementPv, lockPv))
                .build();
    }

    private double rate(long numerator, long denominator) {
        if (denominator <= 0) return 0.0;
        return Math.round(numerator * 10000.0 / denominator) / 100.0;
    }

}
```

### Step 6：infrastructure 层 — 仓库实现 + IRedisService 扩展（2 处）

**6.1 修改** `GroupDeal-infrastructure/src/main/java/cn/byp/infrastructure/redis/IRedisService.java`
在 `boolean isSetMember(...)` 方法后增加：

```java
    /**
     * 获取集合大小（用于 UV 统计）
     */
    long getSetSize(String key);
```

**6.2 修改** `GroupDeal-infrastructure/src/main/java/cn/byp/infrastructure/redis/RedissonService.java`
在 `isSetMember` 实现后增加：

```java
    @Override
    public long getSetSize(String key) {
        RSet<String> set = redissonClient.getSet(key);
        return set.size();
    }
```

> 注意：RedissonService 已 `import org.redisson.api.*`，`RSet` 无需新增 import。

**6.3 新建** `GroupDeal-infrastructure/src/main/java/cn/byp/infrastructure/adapter/repository/DashboardRepository.java`

```java
package cn.byp.infrastructure.adapter.repository;

import cn.byp.domain.dashboard.adapter.repository.IDashboardRepository;
import cn.byp.infrastructure.redis.IRedisService;
import jakarta.annotation.Resource;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Repository;

/**
 * 看板仓库实现 - Redis 聚合计数
 */
@Slf4j
@Repository
public class DashboardRepository implements IDashboardRepository {

    private static final String KEY_PREFIX = "groupdeal:dashboard:";

    @Resource
    private IRedisService redisService;

    private String pvKey(String statDate, String behaviorCode) {
        return KEY_PREFIX + statDate + ":pv:" + behaviorCode.toLowerCase();
    }

    private String uvKey(String statDate, String behaviorCode) {
        return KEY_PREFIX + statDate + ":uv:" + behaviorCode.toLowerCase();
    }

    @Override
    public void incrBehaviorPv(String statDate, String behaviorCode) {
        redisService.incr(pvKey(statDate, behaviorCode));
    }

    @Override
    public void recordBehaviorUv(String statDate, String behaviorCode, String userId) {
        redisService.addToSet(uvKey(statDate, behaviorCode), userId);
    }

    @Override
    public long queryBehaviorPv(String statDate, String behaviorCode) {
        Long value = redisService.getAtomicLong(pvKey(statDate, behaviorCode));
        return null == value ? 0L : value;
    }

    @Override
    public long queryBehaviorUv(String statDate, String behaviorCode) {
        return redisService.getSetSize(uvKey(statDate, behaviorCode));
    }

}
```

> 注意：`incr()` 底层是 Redisson `RAtomicLong`，所以 PV 读取用 `getAtomicLong(key)`（该方法已存在于 IRedisService）。**执行时需确认** RedissonService 中 `incr` 与 `getAtomicLong` 使用的是同一种 Redisson 对象（都是 `getAtomicLong(key)`），若不一致以 `incr` 的实现为准调整读取方法。

### Step 7：app 层 — Kafka Topic 配置（1 个新文件）

**新建** `GroupDeal-app/src/main/java/cn/byp/config/KafkaConfig.java`

```java
package cn.byp.config;

import cn.byp.types.mq.UserBehaviorKafkaConstants;
import org.apache.kafka.clients.admin.NewTopic;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.kafka.config.TopicBuilder;

@Configuration
public class KafkaConfig {

    @Bean
    public NewTopic userBehaviorTopic() {
        return TopicBuilder.name(UserBehaviorKafkaConstants.TOPIC)
                .partitions(3)
                .replicas(1)
                .build();
    }

}
```

### Step 8：trigger 层 — 生产者（1 个新文件）

**新建** `GroupDeal-trigger/src/main/java/cn/byp/trigger/kafka/UserBehaviorEventPublisher.java`

```java
package cn.byp.trigger.kafka;

import cn.byp.types.common.SnowflakeIdGenerator;
import cn.byp.types.mq.UserBehaviorKafkaConstants;
import cn.byp.types.mq.UserBehaviorMessage;
import com.alibaba.fastjson2.JSON;
import jakarta.annotation.Resource;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.lang3.StringUtils;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.stereotype.Component;

import java.util.Date;

/**
 * 用户行为埋点事件发布器
 * <p>
 * 异步发送，任何异常只记日志，绝不影响业务主链路。
 */
@Slf4j
@Component
public class UserBehaviorEventPublisher {

    @Resource
    private KafkaTemplate<String, String> kafkaTemplate;

    public void publish(String userId, String behaviorType, String goodsId,
                        Long activityId, String teamId, String source, String channel) {
        try {
            if (StringUtils.isBlank(userId)) return;
            UserBehaviorMessage message = UserBehaviorMessage.builder()
                    .messageId(SnowflakeIdGenerator.getInstance().nextIdStr())
                    .userId(userId)
                    .behaviorType(behaviorType)
                    .goodsId(goodsId)
                    .activityId(activityId)
                    .teamId(teamId)
                    .source(source)
                    .channel(channel)
                    .occurTime(new Date())
                    .build();
            // key 用 userId：同一用户行为进同一分区保证有序
            kafkaTemplate.send(UserBehaviorKafkaConstants.TOPIC, userId, JSON.toJSONString(message));
        } catch (Exception e) {
            // 埋点失败静默降级，不抛出
            log.warn("用户行为埋点发送失败 userId:{} behaviorType:{}", userId, behaviorType, e);
        }
    }

}
```

### Step 9：trigger 层 — 消费者（1 个新文件）

**新建** `GroupDeal-trigger/src/main/java/cn/byp/trigger/kafka/UserBehaviorKafkaListener.java`

```java
package cn.byp.trigger.kafka;

import cn.byp.domain.dashboard.service.IDashboardService;
import cn.byp.types.mq.UserBehaviorKafkaConstants;
import cn.byp.types.mq.UserBehaviorMessage;
import com.alibaba.fastjson2.JSON;
import jakarta.annotation.Resource;
import lombok.extern.slf4j.Slf4j;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Component;

/**
 * 用户行为埋点 Kafka 消费者 - 看板聚合
 */
@Slf4j
@Component
public class UserBehaviorKafkaListener {

    @Resource
    private IDashboardService dashboardService;

    @KafkaListener(topics = UserBehaviorKafkaConstants.TOPIC,
            groupId = UserBehaviorKafkaConstants.GROUP_DASHBOARD)
    public void onMessage(String messageBody) {
        try {
            UserBehaviorMessage message = JSON.parseObject(messageBody, UserBehaviorMessage.class);
            dashboardService.recordBehavior(message.getUserId(), message.getBehaviorType());
            log.debug("看板聚合-消费行为消息 userId:{} type:{}", message.getUserId(), message.getBehaviorType());
        } catch (Exception e) {
            log.error("看板聚合-消费失败 message:{}", messageBody, e);
        }
    }

}
```

### Step 10：埋点点位（修改 3 个现有文件）

> 原则：埋点调用放在**成功路径**上，紧邻成功返回/成功日志处；publisher 内部已吞异常，无需再包 try-catch。

**10.1 修改** `GroupDeal-trigger/src/main/java/cn/byp/trigger/http/MarketIndexController.java`
- 注入 `UserBehaviorEventPublisher`（`@Resource`）
- 在 `queryGroupBuyMarketConfig` 方法**成功构建响应返回前**增加：

```java
userBehaviorEventPublisher.publish(requestDTO.getUserId(),
        UserBehaviorTypeEnum.VIEW.getCode(), requestDTO.getGoodsId(),
        null, null, requestDTO.getSource(), requestDTO.getChannel());
```

**10.2 修改** `GroupDeal-trigger/src/main/java/cn/byp/trigger/http/MarketTradeController.java`
- 注入 `UserBehaviorEventPublisher`
- `lockMarketPayOrder` 成功返回前（拿到锁单结果处）：

```java
userBehaviorEventPublisher.publish(userId,
        UserBehaviorTypeEnum.LOCK.getCode(), lockMarketPayOrderRequestDTO.getGoodsId(),
        lockMarketPayOrderRequestDTO.getActivityId(), null, source, channel);
```

- `settlementMarketPayOrder` 成功返回前：

```java
userBehaviorEventPublisher.publish(requestDTO.getUserId(),
        UserBehaviorTypeEnum.SETTLEMENT.getCode(), null,
        null, null, requestDTO.getSource(), requestDTO.getChannel());
```

> 注意：两个方法内的局部变量名以实际代码为准（执行时先读该文件，变量名可能是 `requestDTO`/`lockMarketPayOrderRequestDTO`，goodsId/activityId 字段是否存在以 DTO 实际字段为准，不存在则传 null）。

**10.3 修改** `GroupDeal-trigger/src/main/java/cn/byp/trigger/listener/InviteAssistMessageListener.java`
- 注入 `UserBehaviorEventPublisher`
- 在 `processAssist` 成功后（`log.info("邀请助力处理完成...` 之后）增加：

```java
userBehaviorEventPublisher.publish(message.getInviterUserId(),
        UserBehaviorTypeEnum.ASSIST.getCode(), null,
        message.getActivityId(), message.getTeamId(), null, null);
```

### Step 11：api 层 — 接口与 DTO（2 个新文件）

**11.1 新建** `GroupDeal-api/src/main/java/cn/byp/api/dto/DashboardDataResponseDTO.java`

```java
package cn.byp.api.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * 实时看板数据应答
 */
@Data
@Builder
@AllArgsConstructor
@NoArgsConstructor
public class DashboardDataResponseDTO {

    private String statDate;
    private long viewPv;
    private long viewUv;
    private long lockPv;
    private long lockUv;
    private long settlementPv;
    private long settlementUv;
    private long assistPv;
    private long assistUv;
    /** 浏览→锁单转化率 % */
    private double lockConversionRate;
    /** 锁单→结算转化率 % */
    private double settlementConversionRate;

}
```

**11.2 新建** `GroupDeal-api/src/main/java/cn/byp/api/IDashboardService.java`

```java
package cn.byp.api;

import cn.byp.api.dto.DashboardDataResponseDTO;
import cn.byp.api.response.Response;

/**
 * 实时数据看板服务
 */
public interface IDashboardService {

    /**
     * 查询实时看板数据
     *
     * @param statDate 统计日期 yyyyMMdd，为空则查今天
     */
    Response<DashboardDataResponseDTO> queryRealtimeData(String statDate);

}
```

### Step 12：trigger 层 — 看板 Controller（1 个新文件）

**新建** `GroupDeal-trigger/src/main/java/cn/byp/trigger/http/DashboardController.java`

> ⚠️ 命名冲突规避：本类实现 `cn.byp.api.IDashboardService`，注入 **Domain 层具体类** `cn.byp.domain.dashboard.service.DashboardService`（不要 import Domain 层的 IDashboardService，两者同名会编译失败）。

```java
package cn.byp.trigger.http;

import cn.byp.api.IDashboardService;
import cn.byp.api.dto.DashboardDataResponseDTO;
import cn.byp.api.response.Response;
import cn.byp.domain.dashboard.model.entity.DashboardDataEntity;
import cn.byp.domain.dashboard.service.DashboardService;
import cn.byp.types.enums.ResponseCode;
import jakarta.annotation.Resource;
import lombok.extern.slf4j.Slf4j;
import org.springframework.web.bind.annotation.CrossOrigin;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestMethod;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/**
 * 实时数据看板接口
 */
@Slf4j
@RestController
@CrossOrigin("*")
@RequestMapping("/api/v1/gbm/dashboard/")
public class DashboardController implements IDashboardService {

    @Resource
    private DashboardService dashboardService;

    @RequestMapping(value = "query_realtime_data", method = RequestMethod.GET)
    @Override
    public Response<DashboardDataResponseDTO> queryRealtimeData(
            @RequestParam(value = "statDate", required = false) String statDate) {
        try {
            DashboardDataEntity entity = dashboardService.queryRealtimeData(statDate);
            DashboardDataResponseDTO dto = DashboardDataResponseDTO.builder()
                    .statDate(entity.getStatDate())
                    .viewPv(entity.getViewPv())
                    .viewUv(entity.getViewUv())
                    .lockPv(entity.getLockPv())
                    .lockUv(entity.getLockUv())
                    .settlementPv(entity.getSettlementPv())
                    .settlementUv(entity.getSettlementUv())
                    .assistPv(entity.getAssistPv())
                    .assistUv(entity.getAssistUv())
                    .lockConversionRate(entity.getLockConversionRate())
                    .settlementConversionRate(entity.getSettlementConversionRate())
                    .build();
            return Response.<DashboardDataResponseDTO>builder()
                    .code(ResponseCode.SUCCESS.getCode())
                    .info(ResponseCode.SUCCESS.getInfo())
                    .data(dto)
                    .build();
        } catch (Exception e) {
            log.error("查询实时看板数据失败 statDate:{}", statDate, e);
            return Response.<DashboardDataResponseDTO>builder()
                    .code(ResponseCode.UN_ERROR.getCode())
                    .info(ResponseCode.UN_ERROR.getInfo())
                    .build();
        }
    }

}
```

> ⚠️ 执行时先读一个现有 Controller（如 SocialController）确认 `Response` 的 Builder 用法、`@CrossOrigin` 是否使用，保持完全一致的风格。

### Step 13：编译与验证

```bash
# 1. 编译（必须零 ERROR）
mvn compile -q

# 2. 启动 Kafka
docker compose -f docs/dev-ops/docker-compose-kafka.yml up -d

# 3. 启动应用（需要 MySQL/Redis/RabbitMQ/Kafka 全部就绪）
# 4. 手动验证（见第五节验收标准）
```

---

## 五、验收标准

| # | 验收项 | 方法 | 预期 |
|---|---|---|---|
| 1 | 编译通过 | 根目录 `mvn compile -q` | 无 ERROR 输出 |
| 2 | Topic 自动创建 | 应用启动后 `docker exec <kafka容器> /opt/kafka/bin/kafka-topics.sh --list --bootstrap-server localhost:9092` | 存在 `groupdeal.user.behavior.log` |
| 3 | 浏览埋点 | 调用 `POST /api/v1/gbm/index/query_group_buy_market_config` | Kafka 收到 VIEW 消息，Redis `groupdeal:dashboard:{今天}:pv:view` 自增 |
| 4 | 看板接口 | `GET /api/v1/gbm/dashboard/query_realtime_data` | 返回 JSON 含 viewPv/lockPv/转化率字段，code=0000（以 ResponseCode.SUCCESS 实际值为准） |
| 5 | 埋点不影响主链路 | 关掉 Kafka 容器后调用浏览接口 | 业务接口正常返回，仅 warn 日志 |
| 6 | UV 去重 | 同一 userId 调用浏览接口 3 次 | pv=3，uv=1 |

---

## 六、面试话术要点（实现后可讲的故事）

1. **为什么双 MQ**：业务消息（退款/通知）要求不丢、低延迟、灵活路由 → RabbitMQ；行为数据高吞吐、可重放、多消费组独立消费 → Kafka。各取所长而非二选一。
2. **为什么 acks=1 + 自动提交**：埋点数据允许极小概率丢失，用可靠性换吞吐——体现"按数据价值分级设计可靠性"的思路。
3. **分区 key 为什么用 userId**：同一用户行为落同一分区保证局部有序，为后续用户行为序列分析（风控）留扩展。
4. **消费者故障不影响业务**：生产端 fire-and-forget + 吞异常，Kafka 堆积消息等消费者恢复后继续消费（对比 RabbitMQ 需要死信处理）。
5. **扩展路径**：同一 Topic 加第二个消费组 `groupdeal-risk-group` 给风控引擎做行为分析，零改造生产端——这是 Kafka 多订阅模型的价值。

---

## 七、执行注意事项汇总（给执行 AI 的检查清单）

- [ ] 所有新 Java 文件用 `jakarta.annotation.Resource`，不要用 javax
- [ ] JSON 序列化统一 `com.alibaba.fastjson2.JSON`
- [ ] spring-kafka 依赖**不写版本号**（Boot 3.4.3 BOM 管理）
- [ ] Domain 层（Step 5）严禁 import `cn.byp.infrastructure.*` 和 `org.springframework.kafka.*`
- [ ] DashboardController 注入 Domain **具体类** `DashboardService`，避免与 `cn.byp.api.IDashboardService` 同名冲突
- [ ] Step 10 埋点前**先读目标文件**确认局部变量名和 DTO 字段（goodsId/activityId 不存在就传 null），不要盲改
- [ ] Step 6.3 执行时确认 RedissonService 中 `incr` 的实现对象与 `getAtomicLong` 一致，不一致则以 incr 为准调整 PV 读取
- [ ] 修改现有文件（2 个 pom、application-dev.yml、3 个埋点文件、IRedisService、RedissonService）用精确替换，不要重写整个文件
- [ ] 全部完成后执行 `mvn compile -q` 验证，有报错必须修复到零 ERROR
- [ ] 不要动任何现有 RabbitMQ 相关代码和配置

---

## 八、文件清单总览

**新建 14 个**：

| 模块 | 文件 |
|---|---|
| dev-ops | `docs/dev-ops/docker-compose-kafka.yml` |
| types | `UserBehaviorKafkaConstants.java` / `UserBehaviorMessage.java` / `UserBehaviorTypeEnum.java` |
| domain | `DashboardDataEntity.java` / `IDashboardRepository.java` / `IDashboardService.java` / `DashboardService.java` |
| infrastructure | `DashboardRepository.java` |
| app | `KafkaConfig.java` |
| trigger | `UserBehaviorEventPublisher.java` / `UserBehaviorKafkaListener.java` / `DashboardController.java` |
| api | `IDashboardService.java` / `DashboardDataResponseDTO.java` |

**修改 8 个**：

| 文件 | 改动 |
|---|---|
| `GroupDeal-trigger/pom.xml` | +spring-kafka 依赖 |
| `GroupDeal-app/pom.xml` | +spring-kafka 依赖 |
| `application-dev.yml` | +spring.kafka 配置 |
| `IRedisService.java` | +getSetSize 方法声明 |
| `RedissonService.java` | +getSetSize 实现 |
| `MarketIndexController.java` | +VIEW 埋点 |
| `MarketTradeController.java` | +LOCK/SETTLEMENT 埋点 |
| `InviteAssistMessageListener.java` | +ASSIST 埋点 |
