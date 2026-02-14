# 拼团交易结算功能详解教程

## 📚 目录

- [1. 功能概述](#1-功能概述)
- [2. 功能对比：锁单 vs 结算](#2-功能对比锁单-vs-结算)
- [3. 领域模型设计](#3-领域模型设计)
- [4. 架构设计与分层实现](#4-架构设计与分层实现)
- [5. 数据库设计](#5-数据库设计)
- [6. 核心流程详解](#6-核心流程详解)
- [7. 配置中心](#7-配置中心)
- [8. 测试验证](#8-测试验证)
- [9. 总结与最佳实践](#9-总结与最佳实践)

---

## 1. 功能概述

**拼团交易结算功能**是在用户完成支付后,对拼团订单进行结算处理的核心业务流程。该功能负责：

1. **验证支付的有效性**：检查外部交易单号、渠道来源、交易时间等
2. **更新订单状态**：将订单从"初始锁定"状态更新为"消费完成"
3. **更新拼团进度**：增加拼团完成数量，判断拼团是否达成
4. **触发后续流程**：拼团成功后创建回调通知任务

### 业务场景

当用户在电商平台参与拼团活动并完成支付后，系统需要：
- 确认用户支付的真实性和有效性
- 更新该用户在拼团中的订单状态
- 检查整个拼团是否已完成
- 如果拼团完成，则通知所有参团用户并触发后续业务（如发货）

---

## 2. 功能对比：锁单 vs 结算

### 2.1 锁单功能（ITradeLockOrderService）

**目的**：在用户下单但尚未支付时，预先锁定拼团资源

**核心方法**：
```java
MarketPayOrderEntity lockMarketPayOrder(
    UserEntity userEntity, 
    PayActivityEntity payActivityEntity, 
    PayDiscountEntity payDiscountEntity
)
```

**主要职责**：
1. 创建或加入拼团队伍
2. 生成订单明细
3. 增加拼团的锁定数量
4. 防止并发超卖

**涉及的表操作**：
- `group_buy_order`：创建新拼团或增加 `lock_count`
- `group_buy_order_list`：插入订单明细记录

### 2.2 结算功能（ITradeSettlementOrderService）

**目的**：在用户完成支付后，结算订单并更新拼团状态

**核心方法**：
```java
TradePaySettlementEntity settlementMarketPayOrder(
    TradePaySuccessEntity tradePaySuccessEntity
)
```

**主要职责**：
1. **多重规则校验**（责任链模式）
   - 渠道黑名单校验
   - 外部交易单号有效性校验
   - 交易时间有效性校验
2. **订单结算**
   - 更新订单状态为"完成"
   - 减少锁定数量，增加完成数量
   - 判断拼团是否成功
3. **通知任务创建**
   - 拼团成功时写入回调任务

**涉及的表操作**：
- `group_buy_order_list`：更新订单状态、外部交易时间
- `group_buy_order`：增加 `complete_count`，可能更新拼团状态
- `notify_task`：拼团完成时插入通知任务

### 2.3 关键差异总结

| 维度 | 锁单功能 | 结算功能 |
|-----|---------|---------|
| **触发时机** | 用户下单时 | 用户支付成功后 |
| **数据验证** | 活动有效性、库存 | 支付有效性、交易时间 |
| **订单状态** | 创建（CREATE） | 完成（COMPLETE） |
| **拼团计数** | 增加 `lock_count` | 增加 `complete_count` |
| **设计模式** | 直接调用 + 规则过滤链 | 责任链模式（多过滤器） |
| **新增实体** | 无 | 新增多个结算相关实体 |
| **事务复杂度** | 较简单 | 较复杂（多表联动） |

---

## 3. 领域模型设计

相比锁单功能，结算功能新增了大量领域对象来支撑复杂的业务逻辑。

### 3.1 实体对象（Entity）

#### TradePaySuccessEntity - 交易支付成功实体

**作用**：封装外部支付系统传入的支付成功信息

**文件路径**：[TradePaySuccessEntity.java](file:///Users/linnuo/IdeaProjects/java_project/GroupDeal/GroupDeal-domain/src/main/java/cn/byp/domain/trade/model/entity/TradePaySuccessEntity.java)

```java
public class TradePaySuccessEntity {
    private String source;        // 渠道（如：s01）
    private String channel;       // 来源（如：c01）
    private String userId;        // 用户ID
    private String outTradeNo;    // 外部交易单号
    private Date outTradeTime;    // 外部交易时间（支付完成时间）
}
```

**为什么需要这个实体？**
- 外部支付系统（如支付宝、微信支付）回调时，需要带上支付成功的关键信息
- 该实体作为结算服务的入参，明确定义了结算所需的最小数据集

#### TradePaySettlementEntity - 交易结算订单实体

**作用**：封装结算完成后的返回信息

**文件路径**：[TradePaySettlementEntity.java](file:///Users/linnuo/IdeaProjects/java_project/GroupDeal/GroupDeal-domain/src/main/java/cn/byp/domain/trade/model/entity/TradePaySettlementEntity.java)

```java
public class TradePaySettlementEntity {
    private String source;        // 渠道
    private String channel;       // 来源
    private String userId;        // 用户ID
    private String teamId;        // 拼单组队ID
    private Long activityId;      // 活动ID
    private String outTradeNo;    // 外部交易单号
}
```

#### TradeSettlementRuleCommandEntity - 结算规则命令实体

**作用**：传递给责任链过滤器的命令对象

```java
public class TradeSettlementRuleCommandEntity {
    private String source;        // 渠道
    private String channel;       // 来源
    private String userId;        // 用户ID
    private String outTradeNo;    // 外部交易单号
    private Date outTradeTime;    // 外部交易时间
}
```

**设计模式关联**：这是**命令模式**的体现，封装了一次结算请求的所有参数。

#### TradeSettlementRuleFilterBackEntity - 结算规则过滤反馈实体

**作用**：责任链过滤器的输出结果

```java
public class TradeSettlementRuleFilterBackEntity {
    private String teamId;              // 拼单组队ID
    private Long activityId;            // 活动ID
    private Integer targetCount;        // 目标数量
    private Integer completeCount;      // 完成数量
    private Integer lockCount;          // 锁单数量
    private GroupBuyOrderEnumVO status; // 拼团状态
    private Date validStartTime;        // 拼团开始时间
    private Date validEndTime;          // 拼团结束时间
}
```

#### GroupBuyTeamEntity - 拼团组队实体

**作用**：表示一个拼团的完整信息

```java
public class GroupBuyTeamEntity {
    private String teamId;              // 拼单组队ID
    private Long activityId;            // 活动ID
    private Integer targetCount;        // 目标数量（如3人团）
    private Integer completeCount;      // 完成数量（已支付人数）
    private Integer lockCount;          // 锁单数量（已下单未支付人数）
    private GroupBuyOrderEnumVO status; // 状态（0-拼单中、1-完成、2-失败）
    private Date validStartTime;        // 拼团开始时间
    private Date validEndTime;          // 拼团结束时间
}
```

### 3.2 聚合根（Aggregate）

#### GroupBuyTeamSettlementAggregate - 拼团组队结算聚合

**作用**：将结算操作涉及的多个实体聚合在一起，确保事务一致性

```java
public class GroupBuyTeamSettlementAggregate {
    private UserEntity userEntity;                    // 用户实体对象
    private GroupBuyTeamEntity groupBuyTeamEntity;    // 拼团组队实体对象
    private TradePaySuccessEntity tradePaySuccessEntity; // 交易支付订单实体对象
}
```

**为什么使用聚合根？**
1. **保证事务边界**：结算操作涉及多张表的更新，聚合根明确了事务范围
2. **业务完整性**：确保用户、拼团、支付信息的一致性
3. **领域驱动设计（DDD）**：聚合根是领域模型的核心概念，统一管理相关实体

### 3.3 值对象（Value Object）

#### TradeOrderStatusEnumVO - 交易订单状态枚举

```java
public enum TradeOrderStatusEnumVO {
    CREATE(0, "初始创建"),
    COMPLETE(1, "消费完成"),
    CLOSE(2, "超时关单");
}
```

---

## 4. 架构设计与分层实现

### 4.1 服务层设计

#### ITradeSettlementOrderService - 结算服务接口

```java
public interface ITradeSettlementOrderService {
    TradePaySettlementEntity settlementMarketPayOrder(
        TradePaySuccessEntity tradePaySuccessEntity
    ) throws Exception;
}
```

#### TradeSettlementOrderService - 结算服务实现

**核心流程**：

```java
@Service
public class TradeSettlementOrderService implements ITradeSettlementOrderService {

    @Resource
    private ITradeRepository repository;
    
    @Resource
    private BusinessLinkedList<...> tradeSettlementRuleFilter;

    @Override
    public TradePaySettlementEntity settlementMarketPayOrder(...) throws Exception {
        // 1. 结算规则过滤（责任链模式）
        TradeSettlementRuleFilterBackEntity filterBackEntity = 
            tradeSettlementRuleFilter.apply(...);

        // 2. 构建拼团实体对象
        GroupBuyTeamEntity groupBuyTeamEntity = ...;

        // 3. 构建聚合对象
        GroupBuyTeamSettlementAggregate aggregate = ...;

        // 4. 调用仓储层执行结算
        repository.settlementMarketPayOrder(aggregate);

        // 5. 返回结算结果
        return TradePaySettlementEntity.builder()...build();
    }
}
```

**流程拆解**：

1. **责任链校验**：通过多个过滤器验证支付的合法性
2. **数据转换**：将过滤器返回的数据转换为业务实体
3. **聚合构建**：组装聚合根，准备事务操作
4. **仓储调用**：执行数据库事务操作
5. **结果返回**：返回结算信息给调用方

### 4.2 责任链过滤器设计

**为什么使用责任链模式？**

结算功能需要进行多项校验（渠道黑名单、外部交易单号有效性、交易时间有效性）。如果使用 `if-else` 嵌套，代码会非常臃肿且难以扩展。责任链模式将每个校验逻辑封装为独立的过滤器，符合**单一职责原则**和**开闭原则**。

#### TradeSettlementRuleFilterFactory - 过滤器工厂

```java
@Service
public class TradeSettlementRuleFilterFactory {

    @Bean("tradeSettlementRuleFilter")
    public BusinessLinkedList<...> tradeSettlementRuleFilter(
            SCRuleFilter scRuleFilter,
            OutTradeNoRuleFilter outTradeNoRuleFilter,
            SettableRuleFilter settableRuleFilter,
            EndRuleFilter endRuleFilter) {

        LinkArmory<...> linkArmory = new LinkArmory<>(
            "交易结算规则过滤链", 
            scRuleFilter, outTradeNoRuleFilter, 
            settableRuleFilter, endRuleFilter
        );

        return linkArmory.getLogicLink();
    }

    @Data
    @Builder
    public static class DynamicContext {
        private MarketPayOrderEntity marketPayOrderEntity;
        private GroupBuyTeamEntity groupBuyTeamEntity;
    }
}
```

**DynamicContext 的作用**：
- 在责任链各节点间传递中间数据
- 避免重复查询数据库
- 第一个过滤器查询的数据，后续过滤器可以直接使用

**责任链顺序**：
1. `SCRuleFilter` → 渠道黑名单校验
2. `OutTradeNoRuleFilter` → 外部交易单号校验
3. `SettableRuleFilter` → 交易时间有效性校验
4. `EndRuleFilter` → 结束节点，组装返回数据

#### SCRuleFilter - 渠道黑名单过滤器

**文件路径**：[SCRuleFilter.java](file:///Users/linnuo/IdeaProjects/java_project/GroupDeal/GroupDeal-domain/src/main/java/cn/byp/domain/trade/service/settlement/filter/SCRuleFilter.java)

```java
@Service
public class SCRuleFilter implements ILogicHandler<...> {

    @Resource
    private ITradeRepository repository;

    @Override
    public TradeSettlementRuleFilterBackEntity apply(...) throws Exception {
        // 调用动态配置中心，检查渠道是否在黑名单
        boolean intercept = repository.isSCBlackIntercept(
            requestParameter.getSource(), 
            requestParameter.getChannel()
        );
        
        if (intercept) {
            throw new AppException(ResponseCode.E0105);
        }

        return next(requestParameter, dynamicContext);
    }
}
```

**业务场景**：某些签约渠道可能因违规被下架，通过动态配置中心（DCC）实时控制黑名单，无需重启服务。

#### OutTradeNoRuleFilter - 外部交易单号过滤器

```java
@Service
public class OutTradeNoRuleFilter implements ILogicHandler<...> {

    @Override
    public TradeSettlementRuleFilterBackEntity apply(...) throws Exception {
        // 查询外部交易单号对应的订单
        MarketPayOrderEntity marketPayOrderEntity = 
            repository.queryMarketPayOrderEntityByOutTradeNo(...);

        if (null == marketPayOrderEntity) {
            throw new AppException(ResponseCode.E0104);
        }

        // 将查询结果存入上下文
        dynamicContext.setMarketPayOrderEntity(marketPayOrderEntity);

        return next(requestParameter, dynamicContext);
    }
}
```

**为什么需要这个过滤器？**
- 防止重复结算（幂等性保障）
- 防止伪造的外部单号结算
- 查询订单同时也获取了 `teamId`，减少后续查询

#### SettableRuleFilter - 可结算规则过滤器

```java
@Service
public class SettableRuleFilter implements ILogicHandler<...> {

    @Override
    public TradeSettlementRuleFilterBackEntity apply(...) throws Exception {
        // 从上下文获取订单信息
        MarketPayOrderEntity marketPayOrderEntity = dynamicContext.getMarketPayOrderEntity();

        // 查询拼团对象
        GroupBuyTeamEntity groupBuyTeamEntity = 
            repository.queryGroupBuyTeamByTeamId(marketPayOrderEntity.getTeamId());

        // 判断支付时间是否在拼团有效期内
        Date outTradeTime = requestParameter.getOutTradeTime();
        if (!outTradeTime.before(groupBuyTeamEntity.getValidEndTime())) {
            throw new AppException(ResponseCode.E0106);
        }

        dynamicContext.setGroupBuyTeamEntity(groupBuyTeamEntity);
        return next(requestParameter, dynamicContext);
    }
}
```

**为什么需要时间校验？**
- 拼团有有效期限制（如24小时内完成）
- 用户可能在拼团失败后才支付成功（支付系统延迟）
- 超时的订单不应被计入拼团完成数量

#### EndRuleFilter - 结束节点过滤器

```java
@Service
public class EndRuleFilter implements ILogicHandler<...> {

    @Override
    public TradeSettlementRuleFilterBackEntity apply(...) throws Exception {
        // 从上下文获取拼团信息
        GroupBuyTeamEntity groupBuyTeamEntity = dynamicContext.getGroupBuyTeamEntity();

        // 组装返回数据
        return TradeSettlementRuleFilterBackEntity.builder()
            .teamId(groupBuyTeamEntity.getTeamId())
            .activityId(groupBuyTeamEntity.getActivityId())
            ...
            .build();
    }
}
```

### 4.3 仓储层实现

#### TradeRepository.settlementMarketPayOrder() - 结算核心逻辑

**文件路径**：[TradeRepository.java:L215-L265](file:///Users/linnuo/IdeaProjects/java_project/GroupDeal/GroupDeal-infrastructure/src/main/java/cn/byp/infrastructure/adapter/repository/TradeRepository.java#L215-L265)

```java
@Transactional(timeout = 500)
@Override
public void settlementMarketPayOrder(GroupBuyTeamSettlementAggregate aggregate) {

    // 1. 更新拼团订单明细状态
    int updateOrderListStatusCount = 
        groupBuyOrderListDao.updateOrderStatus2COMPLETE(groupBuyOrderListReq);
    if (1 != updateOrderListStatusCount) {
        throw new AppException(ResponseCode.UPDATE_ZERO);
    }

    // 2. 更新拼团达成数量
    int updateAddCount = 
        groupBuyOrderDao.updateAddCompleteCount(groupBuyTeamEntity.getTeamId());
    if (1 != updateAddCount) {
        throw new AppException(ResponseCode.UPDATE_ZERO);
    }

    // 3. 检查拼团是否完成
    if (groupBuyTeamEntity.getTargetCount() - groupBuyTeamEntity.getCompleteCount() == 1) {
        // 更新拼团状态为完成
        groupBuyOrderDao.updateOrderStatus2COMPLETE(...);

        // 查询拼团成功的所有外部单号
        List<String> outTradeNoList = ...;

        // 创建回调通知任务
        NotifyTask notifyTask = new NotifyTask();
        ...
        notifyTaskDao.insert(notifyTask);
    }
}
```

**流程详解**：

1. **更新订单明细状态**：将订单状态从 CREATE 更新为 COMPLETE
2. **更新拼团完成数量**：`complete_count` +1，使用乐观锁防止并发问题
3. **判断拼团是否完成**：当前支付正好凑齐拼团所需人数
4. **拼团完成后的操作**：更新拼团状态、查询所有外部单号、插入回调任务

**事务保障**：
- `@Transactional(timeout = 500)`：500毫秒超时限制
- 任何步骤失败都会回滚整个事务
- 确保订单状态和拼团状态的一致性

---

## 5. 数据库设计

### 5.1 核心表结构

#### group_buy_order_list - 拼团订单明细表

**新增/修改的字段**：

| 字段名 | 类型 | 说明 | 是否新增 |
|-------|------|------|---------|
| `out_trade_time` | `DATETIME` | 外部交易时间（支付完成时间） | ✅ 新增 |
| `status` | `INT` | 订单状态（0-初始锁定，1-消费完成，2-超时关单） | 扩展 |

**新增字段的作用**：
- `out_trade_time`：记录用户实际支付时间，用于时效性校验和数据分析

#### group_buy_order - 拼团表

**新增/修改的字段**：

| 字段名 | 类型 | 说明 | 是否新增 |
|-------|------|------|---------|
| `complete_count` | `INT` | 完成数量（已支付人数） | ✅ 新增 |
| `status` | `INT` | 拼团状态（0-拼团中，1-完成，2-失败） | 扩展 |

**新增字段的作用**：
- `complete_count`：区分"下单"和"支付"两个阶段
  - **锁单阶段**：`lock_count` +1
  - **结算阶段**：`complete_count` +1

#### notify_task - 通知回调任务表

**作用**：存储拼团成功后需要通知的任务

| 字段名 | 类型 | 说明 |
|-------|------|------|
| `id` | `BIGINT` | 自增ID |
| `activity_id` | `BIGINT` | 活动ID |
| `team_id` | `VARCHAR` | 拼团组队ID |
| `notify_url` | `VARCHAR` | 回调接口地址 |
| `notify_count` | `INT` | 回调次数 |
| `notify_status` | `INT` | 回调状态（0-初始，1-完成，2-重试，3-失败） |
| `parameter_json` | `TEXT` | 参数对象（JSON格式） |

**业务场景**：拼团成功后，异步任务扫描该表，调用 `notify_url` 通知外部系统（如物流、消息推送），支持失败重试机制。

---

## 6. 核心流程详解

### 6.1 完整结算流程图

```mermaid
sequenceDiagram
    participant Client as 调用方
    participant Service as TradeSettlementOrderService
    participant Chain as 责任链过滤器
    participant Repo as TradeRepository
    participant DB as 数据库

    Client->>Service: settlementMarketPayOrder()
    Service->>Chain: apply(commandEntity, context)
    
    Chain->>Chain: SCRuleFilter - 渠道黑名单校验
    Chain->>Chain: OutTradeNoRuleFilter - 外部单号校验
    Chain->>Chain: SettableRuleFilter - 时间有效性校验
    Chain->>Chain: EndRuleFilter - 组装返回数据
    Chain-->>Service: filterBackEntity
    
    Service->>Repo: settlementMarketPayOrder(aggregate)
    
    Repo->>DB: 更新订单状态为完成
    Repo->>DB: 更新拼团完成数量+1
    
    alt 拼团完成
        Repo->>DB: 更新拼团状态为完成
        Repo->>DB: 插入回调任务
    end
    
    Repo-->>Service: 返回成功
    Service-->>Client: 返回结算结果
```

### 6.2 关键业务逻辑说明

#### 幂等性保障

**问题**：支付回调可能重复触发，如何防止重复结算？

**解决方案**：
1. `OutTradeNoRuleFilter` 查询订单时，检查订单状态
2. 如果订单已经是 `COMPLETE` 状态，抛出异常拦截
3. 数据库更新语句加上 `WHERE status = 0` 条件

#### 并发控制

**问题**：两个用户同时完成支付，可能导致拼团数量异常

**解决方案**：
1. 使用数据库行锁（`FOR UPDATE`）
2. 乐观锁机制（检查更新行数）

#### 拼团完成判断

**条件**：
```java
if (groupBuyTeamEntity.getTargetCount() - groupBuyTeamEntity.getCompleteCount() == 1)
```

**为什么是 `== 1`？**
- `targetCount` 是拼团目标人数（如3人团）
- `completeCount` 是当前已支付人数（如2人）
- 当前这笔支付会使 `completeCount` +1，变成3人
- 所以判断条件是"差1人就满"

---

## 7. 配置中心

### 7.1 动态配置中心（DCC）

**作用**：实时控制业务开关、黑名单等配置，无需重启服务

**在结算功能中的应用**：

```java
public interface DCCService {
    boolean isSCBlackIntercept(String source, String channel);
}
```

**配置示例**：
```yaml
trade:
  settlement:
    sc-black-list:
      - source: "s01"
        channel: "c02"
      - source: "s03"
        channel: "c01"
```

---

## 8. 测试验证

### 8.1 单元测试

**文件路径**：[TradeSettlementOrderServiceTest.java](file:///Users/linnuo/IdeaProjects/java_project/GroupDeal/GroupDeal-app/src/test/java/cn/byp/test/domain/trade/TradeSettlementOrderServiceTest.java)

```java
@Test
public void test_settlementMarketPayOrder() throws Exception {
    TradePaySuccessEntity entity = new TradePaySuccessEntity();
    entity.setSource("s01");
    entity.setChannel("c01");
    entity.setUserId("xiaofuge");
    entity.setOutTradeNo("909000098111");
    entity.setOutTradeTime(new Date());

    TradePaySettlementEntity result = 
        tradeSettlementOrderService.settlementMarketPayOrder(entity);

    log.info("测试结果:{}", JSON.toJSONString(result));
}
```

### 8.2 异常场景测试

| 测试场景 | 预期结果 |
|---------|---------|
| 渠道在黑名单 | 抛出 `E0105` 异常 |
| 外部单号不存在 | 抛出 `E0104` 异常 |
| 支付时间超出拼团有效期 | 抛出 `E0106` 异常 |
| 重复结算同一订单 | 抛出 `UPDATE_ZERO` 异常 |

---

## 9. 总结与最佳实践

### 9.1 核心技术亮点

#### 领域驱动设计（DDD）

- **实体分离**：区分领域实体（Entity）和持久化对象（PO）
- **聚合根**：使用 `GroupBuyTeamSettlementAggregate` 管理事务边界
- **值对象**：枚举类型封装业务状态

#### 设计模式应用

| 设计模式 | 应用场景 | 好处 |
|---------|---------|------|
| **责任链模式** | 结算规则过滤 | 单一职责、易扩展 |
| **工厂模式** | 过滤器链组装 | 集中管理、依赖注入 |
| **命令模式** | 结算请求封装 | 参数统一、便于传递 |
| **仓储模式** | 数据访问层 | 领域层与基础设施解耦 |

### 9.2 与锁单功能的架构对比

| 维度 | 锁单功能 | 结算功能 |
|-----|---------|---------|
| **实体数量** | 3个基础实体 | 8个实体（新增5个） |
| **聚合根** | `GroupBuyOrderAggregate` | `GroupBuyTeamSettlementAggregate` |
| **责任链** | 简单规则校验 | 完整4节点过滤链 |
| **事务操作** | 2张表（insert） | 3张表（update + insert） |
| **业务复杂度** | 中等 | 高 |

### 9.3 新增类汇总

**领域层新增类**（13个）：
1. `TradePaySuccessEntity` - 支付成功实体
2. `TradePaySettlementEntity` - 结算结果实体
3. `TradeSettlementRuleCommandEntity` - 结算命令实体
4. `TradeSettlementRuleFilterBackEntity` - 结算反馈实体
5. `GroupBuyTeamEntity` - 拼团组队实体
6. `GroupBuyTeamSettlementAggregate` - 结算聚合根
7. `ITradeSettlementOrderService` - 结算服务接口
8. `TradeSettlementOrderService` - 结算服务实现
9. `TradeSettlementRuleFilterFactory` - 过滤器工厂
10. `SCRuleFilter` - 渠道过滤器
11. `OutTradeNoRuleFilter` - 单号过滤器
12. `SettableRuleFilter` - 时间过滤器
13. `EndRuleFilter` - 结束节点过滤器

**基础设施层新增类**（2个）：
1. `NotifyTask` - 通知任务PO
2. `INotifyTaskDao` - 通知任务DAO

**仓储层新增方法**（6个）：
1. `settlementMarketPayOrder()` - 结算仓储方法
2. `queryGroupBuyTeamByTeamId()` - 查询拼团信息
3. `updateAddCompleteCount()` - 增加完成数量
4. `updateOrderStatus2COMPLETE()` - 更新拼团状态
5. `updateOrderStatus2COMPLETE(GroupBuyOrderList)` - 更新订单状态
6. `queryGroupBuyCompleteOrderOutTradeNoListByTeamId()` - 查询完成订单列表

### 9.4 最佳实践建议

1. **代码规范**：Entity 结尾（领域实体）、PO 结尾（持久化对象）
2. **异常处理**：使用自定义异常 `AppException`，统一错误码
3. **事务管理**：仓储层方法加 `@Transactional`，设置超时时间
4. **扩展性设计**：新增过滤器只需实现 `ILogicHandler` 接口并注册到工厂

---

## 附录

### A. 常见问题（FAQ）

**Q1：为什么需要区分 `lock_count` 和 `complete_count`？**

A：区分下单和支付两个阶段。用户下单但未支付时，增加 `lock_count`；支付成功后，增加 `complete_count`。

**Q2：责任链过滤器的顺序可以调整吗？**

A：可以，但需要注意依赖关系。例如 `SettableRuleFilter` 依赖 `OutTradeNoRuleFilter` 查询的订单信息。

**Q3：拼团完成后，如果回调失败怎么办？**

A：`notify_task` 表记录了回调状态。异步任务会定期扫描状态为"重试"的记录，进行重试。

**Q4：如何防止拼团超卖？**

A：锁单时使用 `updateAddLockCount`，会检查 `lock_count < target_count`。结算时使用 `updateAddCompleteCount`，会检查 `complete_count < target_count`。

---

**文档版本**：v1.0  
**最后更新**：2026-02-13  
**作者**：Antigravity AI Assistant
