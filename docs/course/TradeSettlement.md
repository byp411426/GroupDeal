# 拼团交易结算功能详细教程

## 一、功能概述

交易结算功能是拼团系统的核心模块之一，负责处理用户支付成功后的订单结算流程。相比之前的锁单功能，交易结算功能增加了更复杂的业务逻辑和数据处理。

### 1.1 功能定位

- **锁单功能**：用户发起拼团或参与拼团时，创建订单并锁定库存
- **结算功能**：用户支付成功后，完成订单结算、更新拼团状态、触发回调通知

### 1.2 核心职责

1. 验证支付订单的合法性（渠道黑名单、订单存在性、时间有效性）
2. 更新订单状态为已完成
3. 更新拼团进度（完成数量）
4. 判断拼团是否达成，触发回调任务
5. 返回结算结果

## 二、架构设计

### 2.1 整体架构

交易结算功能采用DDD（领域驱动设计）架构，主要分为以下几层：

```
trigger层（触发器层）
    ↓
domain层（领域层）
    ├── service（服务层）
    │   ├── ITradeSettlementOrderService（结算服务接口）
    │   └── settlement（结算实现包）
    │       ├── TradeSettlementOrderService（结算服务实现）
    │       ├── factory（工厂包）
    │       │   └── TradeSettlementRuleFilterFactory（规则过滤工厂）
    │       └── filter（过滤器包）
    │           ├── SCRuleFilter（渠道黑名单过滤）
    │           ├── OutTradeNoRuleFilter（订单号过滤）
    │           ├── SettableRuleFilter（时间有效性过滤）
    │           └── EndRuleFilter（结束过滤器）
    ├── model（模型层）
    │   ├── entity（实体对象）
    │   │   ├── TradePaySuccessEntity（支付成功实体）
    │   │   ├── TradePaySettlementEntity（结算结果实体）
    │   │   ├── TradeSettlementRuleCommandEntity（规则命令实体）
    │   │   ├── TradeSettlementRuleFilterBackEntity（规则返回实体）
    │   │   └── GroupBuyTeamEntity（拼团组队实体）
    │   └── aggregate（聚合对象）
    │       └── GroupBuyTeamSettlementAggregate（结算聚合）
    └── adapter（适配器层）
        └── repository（仓储接口）
            └── ITradeRepository
    ↓
infrastructure层（基础设施层）
    ├── adapter.repository（仓储实现）
    │   └── TradeRepository
    ├── dao（数据访问对象）
    │   ├── IGroupBuyOrderDao
    │   ├── IGroupBuyOrderListDao
    │   └── INotifyTaskDao（新增）
    └── dao.po（持久化对象）
        ├── GroupBuyOrder
        ├── GroupBuyOrderList
        └── NotifyTask（新增）
```

### 2.2 设计模式

#### 2.2.1 责任链模式（Chain of Responsibility）

交易结算使用责任链模式实现规则过滤，每个过滤器负责一个特定的校验逻辑：

- **SCRuleFilter**：渠道黑名单校验
- **OutTradeNoRuleFilter**：外部订单号校验
- **SettableRuleFilter**：时间有效性校验
- **EndRuleFilter**：结束节点

#### 2.2.2 聚合根模式（Aggregate Root）

使用`GroupBuyTeamSettlementAggregate`作为聚合根，封装结算所需的所有实体：
- UserEntity（用户实体）
- GroupBuyTeamEntity（拼团组队实体）
- TradePaySuccessEntity（支付成功实体）

## 三、核心实体对象详解

### 3.1 TradePaySuccessEntity（支付成功实体）

**作用**：封装外部支付成功的订单信息

**字段说明**：
```java
public class TradePaySuccessEntity {
    private String source;        // 渠道（如：s01）
    private String channel;       // 来源（如：c01）
    private String userId;        // 用户ID
    private String outTradeNo;    // 外部交易单号（幂等性保证）
    private Date outTradeTime;    // 外部交易时间（支付完成时间）
}
```

**使用场景**：作为结算服务的输入参数，携带支付成功的订单信息。

### 3.2 TradePaySettlementEntity（结算结果实体）

**作用**：封装结算完成后的返回信息

**字段说明**：
```java
public class TradePaySettlementEntity {
    private String source;        // 渠道
    private String channel;       // 来源
    private String userId;        // 用户ID
    private String teamId;        // 拼团ID
    private Long activityId;      // 活动ID
    private String outTradeNo;    // 外部交易单号
}
```

**使用场景**：作为结算服务的返回结果，提供给上层调用方。

### 3.3 TradeSettlementRuleCommandEntity（规则命令实体）

**作用**：封装责任链过滤器的输入参数

**字段说明**：
```java
public class TradeSettlementRuleCommandEntity {
    private String source;        // 渠道
    private String channel;       // 来源
    private String userId;        // 用户ID
    private String outTradeNo;    // 外部交易单号
    private Date outTradeTime;    // 外部交易时间
}
```

**使用场景**：在责任链中传递，每个过滤器根据这些参数进行校验。

### 3.4 TradeSettlementRuleFilterBackEntity（规则返回实体）

**作用**：封装责任链过滤器的返回结果

**字段说明**：
```java
public class TradeSettlementRuleFilterBackEntity {
    private String teamId;           // 拼团ID
    private Long activityId;         // 活动ID
    private Integer targetCount;     // 目标数量
    private Integer completeCount;   // 完成数量
    private Integer lockCount;       // 锁定数量
    private GroupBuyOrderEnumVO status;  // 拼团状态
    private Date validStartTime;     // 有效开始时间
    private Date validEndTime;       // 有效结束时间
}
```

**使用场景**：责任链执行完成后，返回拼团相关信息供后续使用。

### 3.5 GroupBuyTeamEntity（拼团组队实体）

**作用**：封装拼团组队的核心信息

**字段说明**：
```java
public class GroupBuyTeamEntity {
    private String teamId;           // 拼团ID
    private Long activityId;         // 活动ID
    private Integer targetCount;     // 目标数量（需要几人成团）
    private Integer completeCount;   // 完成数量（已支付成功人数）
    private Integer lockCount;       // 锁定数量（已锁单人数）
    private GroupBuyOrderEnumVO status;  // 状态（0-拼单中、1-完成、2-失败）
    private Date validStartTime;     // 拼团开始时间
    private Date validEndTime;       // 拼团结束时间
}
```

**使用场景**：表示一个拼团的完整状态，用于判断拼团是否达成。

### 3.6 GroupBuyTeamSettlementAggregate（结算聚合）

**作用**：聚合结算所需的所有实体对象

**字段说明**：
```java
public class GroupBuyTeamSettlementAggregate {
    private UserEntity userEntity;                    // 用户实体
    private GroupBuyTeamEntity groupBuyTeamEntity;    // 拼团组队实体
    private TradePaySuccessEntity tradePaySuccessEntity;  // 支付成功实体
}
```

**使用场景**：作为仓储层方法的参数，一次性传递所有结算所需的数据。

## 四、责任链过滤器详解

### 4.1 过滤器执行顺序

```
SCRuleFilter（渠道黑名单）
    ↓
OutTradeNoRuleFilter（订单号校验）
    ↓
SettableRuleFilter（时间有效性）
    ↓
EndRuleFilter（结束节点）
```

### 4.2 SCRuleFilter（渠道黑名单过滤器）

**职责**：校验渠道和来源是否在黑名单中

**核心逻辑**：
```java
@Override
public TradeSettlementRuleFilterBackEntity apply(
    TradeSettlementRuleCommandEntity requestParameter,
    TradeSettlementRuleFilterFactory.DynamicContext dynamicContext) throws Exception {

    // 查询渠道是否在黑名单中
    boolean intercept = repository.isSCBlackIntercept(
        requestParameter.getSource(),
        requestParameter.getChannel()
    );

    if (intercept) {
        throw new AppException(ResponseCode.E0105);
    }

    // 通过校验，继续下一个过滤器
    return next(requestParameter, dynamicContext);
}
```

**业务场景**：某些签约渠道下架后，不再进行订单结算。

### 4.3 OutTradeNoRuleFilter（订单号过滤器）

**职责**：校验外部交易单号是否存在，是否已退单

**核心逻辑**：
```java
@Override
public TradeSettlementRuleFilterBackEntity apply(
    TradeSettlementRuleCommandEntity requestParameter,
    TradeSettlementRuleFilterFactory.DynamicContext dynamicContext) throws Exception {

    // 根据用户ID和外部单号查询订单
    MarketPayOrderEntity marketPayOrderEntity = repository.queryMarketPayOrderEntityByOutTradeNo(
        requestParameter.getUserId(),
        requestParameter.getOutTradeNo()
    );

    if (null == marketPayOrderEntity) {
        throw new AppException(ResponseCode.E0104);
    }

    // 将订单信息存入上下文，供后续过滤器使用
    dynamicContext.setMarketPayOrderEntity(marketPayOrderEntity);

    return next(requestParameter, dynamicContext);
}
```

**关键点**：
1. 查询订单是否存在
2. 将订单信息存入DynamicContext，实现过滤器间的数据传递
3. 防止重复结算或对不存在的订单进行结算

### 4.4 SettableRuleFilter（时间有效性过滤器）

**职责**：校验支付时间是否在拼团有效期内

**核心逻辑**：
```java
@Override
public TradeSettlementRuleFilterBackEntity apply(
    TradeSettlementRuleCommandEntity requestParameter,
    TradeSettlementRuleFilterFactory.DynamicContext dynamicContext) throws Exception {

    // 从上下文获取订单信息
    MarketPayOrderEntity marketPayOrderEntity = dynamicContext.getMarketPayOrderEntity();

    // 查询拼团信息
    GroupBuyTeamEntity groupBuyTeamEntity = repository.queryGroupBuyTeamByTeamId(
        marketPayOrderEntity.getTeamId()
    );

    // 校验支付时间是否在拼团有效期内
    Date outTradeTime = requestParameter.getOutTradeTime();
    if (!outTradeTime.before(groupBuyTeamEntity.getValidEndTime())) {
        throw new AppException(ResponseCode.E0106);
    }

    // 将拼团信息存入上下文
    dynamicContext.setGroupBuyTeamEntity(groupBuyTeamEntity);

    return next(requestParameter, dynamicContext);
}
```

**关键点**：
1. 从上下文获取前一个过滤器存入的订单信息
2. 查询拼团信息
3. 校验支付时间必须在拼团结束时间之前
4. 将拼团信息存入上下文供后续使用

### 4.5 EndRuleFilter（结束过滤器）

**职责**：责任链的最后一个节点，组装返回结果

**核心逻辑**：
```java
@Override
public TradeSettlementRuleFilterBackEntity apply(
    TradeSettlementRuleCommandEntity requestParameter,
    TradeSettlementRuleFilterFactory.DynamicContext dynamicContext) throws Exception {

    // 从上下文获取拼团信息
    GroupBuyTeamEntity groupBuyTeamEntity = dynamicContext.getGroupBuyTeamEntity();

    // 组装返回结果
    return TradeSettlementRuleFilterBackEntity.builder()
        .teamId(groupBuyTeamEntity.getTeamId())
        .activityId(groupBuyTeamEntity.getActivityId())
        .targetCount(groupBuyTeamEntity.getTargetCount())
        .completeCount(groupBuyTeamEntity.getCompleteCount())
        .lockCount(groupBuyTeamEntity.getLockCount())
        .status(groupBuyTeamEntity.getStatus())
        .validStartTime(groupBuyTeamEntity.getValidStartTime())
        .validEndTime(groupBuyTeamEntity.getValidEndTime())
        .build();
}
```

**关键点**：
1. 从上下文获取所有过滤器收集的信息
2. 组装成TradeSettlementRuleFilterBackEntity返回
3. 不调用next()方法，责任链结束

### 4.6 DynamicContext（动态上下文）

**作用**：在责任链中传递数据

**字段说明**：
```java
public static class DynamicContext {
    private MarketPayOrderEntity marketPayOrderEntity;    // 订单营销实体
    private GroupBuyTeamEntity groupBuyTeamEntity;        // 拼团组队实体
}
```

**设计优势**：
1. 避免重复查询数据库
2. 实现过滤器间的数据共享
3. 解耦过滤器之间的依赖关系

## 五、核心业务流程

### 5.1 结算服务主流程

**TradeSettlementOrderService.settlementMarketPayOrder()**

```java
@Override
public TradePaySettlementEntity settlementMarketPayOrder(
    TradePaySuccessEntity tradePaySuccessEntity) throws Exception {

    // 步骤1：结算规则过滤（责任链）
    TradeSettlementRuleFilterBackEntity filterBackEntity = tradeSettlementRuleFilter.apply(
        TradeSettlementRuleCommandEntity.builder()
            .source(tradePaySuccessEntity.getSource())
            .channel(tradePaySuccessEntity.getChannel())
            .userId(tradePaySuccessEntity.getUserId())
            .outTradeNo(tradePaySuccessEntity.getOutTradeNo())
            .outTradeTime(tradePaySuccessEntity.getOutTradeTime())
            .build(),
        new TradeSettlementRuleFilterFactory.DynamicContext()
    );

    // 步骤2：构建拼团实体对象
    GroupBuyTeamEntity groupBuyTeamEntity = GroupBuyTeamEntity.builder()
        .teamId(filterBackEntity.getTeamId())
        .activityId(filterBackEntity.getActivityId())
        .targetCount(filterBackEntity.getTargetCount())
        .completeCount(filterBackEntity.getCompleteCount())
        .lockCount(filterBackEntity.getLockCount())
        .status(filterBackEntity.getStatus())
        .validStartTime(filterBackEntity.getValidStartTime())
        .validEndTime(filterBackEntity.getValidEndTime())
        .build();

    // 步骤3：构建聚合对象
    GroupBuyTeamSettlementAggregate aggregate = GroupBuyTeamSettlementAggregate.builder()
        .userEntity(UserEntity.builder().userId(tradePaySuccessEntity.getUserId()).build())
        .groupBuyTeamEntity(groupBuyTeamEntity)
        .tradePaySuccessEntity(tradePaySuccessEntity)
        .build();

    // 步骤4：执行结算（仓储层）
    repository.settlementMarketPayOrder(aggregate);

    // 步骤5：返回结算结果
    return TradePaySettlementEntity.builder()
        .source(tradePaySuccessEntity.getSource())
        .channel(tradePaySuccessEntity.getChannel())
        .userId(tradePaySuccessEntity.getUserId())
        .teamId(filterBackEntity.getTeamId())
        .activityId(groupBuyTeamEntity.getActivityId())
        .outTradeNo(tradePaySuccessEntity.getOutTradeNo())
        .build();
}
```

**流程说明**：

1. **规则过滤阶段**：通过责任链模式执行多个校验规则
   - 渠道黑名单校验
   - 订单存在性校验
   - 时间有效性校验

2. **数据准备阶段**：构建领域对象
   - 从过滤器返回结果中提取拼团信息
   - 构建GroupBuyTeamEntity
   - 构建聚合对象GroupBuyTeamSettlementAggregate

3. **结算执行阶段**：调用仓储层完成数据持久化
   - 更新订单状态
   - 更新拼团进度
   - 判断是否完成并写入回调任务

4. **结果返回阶段**：组装返回结果给调用方

### 5.2 仓储层结算流程

**TradeRepository.settlementMarketPayOrder()**

```java
@Transactional(timeout = 500)
@Override
public void settlementMarketPayOrder(GroupBuyTeamSettlementAggregate aggregate) {

    UserEntity userEntity = aggregate.getUserEntity();
    GroupBuyTeamEntity groupBuyTeamEntity = aggregate.getGroupBuyTeamEntity();
    TradePaySuccessEntity tradePaySuccessEntity = aggregate.getTradePaySuccessEntity();

    // 操作1：更新拼团订单明细状态为已完成
    GroupBuyOrderList orderListReq = new GroupBuyOrderList();
    orderListReq.setUserId(userEntity.getUserId());
    orderListReq.setOutTradeNo(tradePaySuccessEntity.getOutTradeNo());
    orderListReq.setOutTradeTime(tradePaySuccessEntity.getOutTradeTime());

    int updateCount = groupBuyOrderListDao.updateOrderStatus2COMPLETE(orderListReq);
    if (1 != updateCount) {
        throw new AppException(ResponseCode.UPDATE_ZERO);
    }

    // 操作2：更新拼团完成数量（completeCount + 1）
    int updateAddCount = groupBuyOrderDao.updateAddCompleteCount(groupBuyTeamEntity.getTeamId());
    if (1 != updateAddCount) {
        throw new AppException(ResponseCode.UPDATE_ZERO);
    }

    // 操作3：判断拼团是否达成
    if (groupBuyTeamEntity.getTargetCount() - groupBuyTeamEntity.getCompleteCount() == 1) {
        // 3.1 更新拼团状态为已完成
        int updateStatusCount = groupBuyOrderDao.updateOrderStatus2COMPLETE(groupBuyTeamEntity.getTeamId());
        if (1 != updateStatusCount) {
            throw new AppException(ResponseCode.UPDATE_ZERO);
        }

        // 3.2 查询拼团所有已完成订单的外部单号
        List<String> outTradeNoList = groupBuyOrderListDao
            .queryGroupBuyCompleteOrderOutTradeNoListByTeamId(groupBuyTeamEntity.getTeamId());

        // 3.3 写入回调任务记录
        NotifyTask notifyTask = new NotifyTask();
        notifyTask.setActivityId(groupBuyTeamEntity.getActivityId());
        notifyTask.setTeamId(groupBuyTeamEntity.getTeamId());
        notifyTask.setNotifyUrl("暂无");
        notifyTask.setNotifyCount(0);
        notifyTask.setNotifyStatus(0);
        notifyTask.setParameterJson(JSON.toJSONString(new HashMap<String, Object>() {{
            put("teamId", groupBuyTeamEntity.getTeamId());
            put("outTradeNoList", outTradeNoList);
        }}));

        notifyTaskDao.insert(notifyTask);
    }
}
```

**关键业务逻辑**：

1. **更新订单明细状态**
   - 将group_buy_order_list表中的订单状态从0（锁定）改为1（完成）
   - 记录外部交易时间（out_trade_time）

2. **更新拼团完成数量**
   - 将group_buy_order表中的complete_count字段加1
   - 表示又有一个人支付成功

3. **判断拼团是否达成**
   - 条件：`targetCount - completeCount == 1`
   - 含义：当前这笔订单结算后，拼团刚好达成目标人数
   - 达成后的操作：
     - 更新拼团状态为已完成（status = 1）
     - 查询该拼团所有已完成订单的外部单号
     - 写入notify_task表，用于后续回调通知

## 六、数据库设计变更

### 6.1 group_buy_order表（拼团主表）

**新增字段**：
- `status`：拼团状态（0-拼单中、1-完成、2-失败）

**核心字段说明**：
```sql
team_id VARCHAR(8)           -- 拼团ID（唯一索引）
activity_id BIGINT(8)        -- 活动ID
target_count INT(5)          -- 目标数量（需要几人成团）
complete_count INT(5)        -- 完成数量（已支付成功人数）
lock_count INT(5)            -- 锁定数量（已锁单人数）
status TINYINT(1)            -- 状态（0-拼单中、1-完成、2-失败）【新增】
valid_start_time DATETIME    -- 拼团开始时间
valid_end_time DATETIME      -- 拼团结束时间
```

**字段变化说明**：
- 原先没有status字段，无法区分拼团是否完成
- 新增status字段后，可以明确标识拼团的状态
- 状态流转：0（拼单中）→ 1（完成）或 2（失败）

### 6.2 group_buy_order_list表（拼团明细表）

**新增字段**：
- `out_trade_time`：外部交易时间（支付完成时间）

**核心字段说明**：
```sql
user_id VARCHAR(64)          -- 用户ID
team_id VARCHAR(8)           -- 拼团ID
order_id VARCHAR(12)         -- 订单ID（唯一索引）
activity_id BIGINT(8)        -- 活动ID
status TINYINT(1)            -- 状态（0-初始锁定、1-消费完成、2-用户退单）
out_trade_no VARCHAR(12)     -- 外部交易单号（幂等性保证）
out_trade_time DATETIME      -- 外部交易时间【新增】
biz_id VARCHAR(64)           -- 业务唯一ID
```

**字段变化说明**：
- 原先只有out_trade_no，没有out_trade_time
- 新增out_trade_time用于记录支付完成的时间
- 用于校验支付时间是否在拼团有效期内

### 6.3 notify_task表（回调任务表）【新增】

**表结构**：
```sql
CREATE TABLE `notify_task` (
  `id` INT(11) UNSIGNED NOT NULL AUTO_INCREMENT COMMENT '自增ID',
  `activity_id` BIGINT(8) NOT NULL COMMENT '活动ID',
  `team_id` VARCHAR(8) NOT NULL COMMENT '拼单组队ID',
  `notify_url` VARCHAR(128) NOT NULL COMMENT '回调接口',
  `notify_count` INT(8) NOT NULL COMMENT '回调次数',
  `notify_status` TINYINT(1) NOT NULL COMMENT '回调状态【0初始、1完成、2重试、3失败】',
  `parameter_json` VARCHAR(256) NOT NULL COMMENT '参数对象',
  `create_time` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  `update_time` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  PRIMARY KEY (`id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;
```

**字段说明**：
- `activity_id`：活动ID
- `team_id`：拼团ID
- `notify_url`：回调接口地址
- `notify_count`：回调次数（用于重试机制）
- `notify_status`：回调状态（0初始、1完成、2重试、3失败）
- `parameter_json`：回调参数（JSON格式，包含teamId和outTradeNoList）

**业务用途**：
- 拼团达成后，写入回调任务记录
- 后续由定时任务扫描并执行回调
- 支持重试机制，确保回调成功

## 七、DAO层实现

### 7.1 IGroupBuyOrderDao新增方法

```java
/**
 * 更新拼团完成数量
 * @param teamId 拼团ID
 * @return 更新记录数
 */
int updateAddCompleteCount(String teamId);

/**
 * 更新拼团状态为已完成
 * @param teamId 拼团ID
 * @return 更新记录数
 */
int updateOrderStatus2COMPLETE(String teamId);

/**
 * 查询拼团信息
 * @param teamId 拼团ID
 * @return 拼团对象
 */
GroupBuyOrder queryGroupBuyTeamByTeamId(String teamId);
```

**Mapper实现**：

```xml
<!-- 更新拼团完成数量 -->
<update id="updateAddCompleteCount" parameterType="java.lang.String">
    UPDATE group_buy_order
    SET complete_count = complete_count + 1
    WHERE team_id = #{teamId}
</update>

<!-- 更新拼团状态为已完成 -->
<update id="updateOrderStatus2COMPLETE" parameterType="java.lang.String">
    UPDATE group_buy_order
    SET status = 1
    WHERE team_id = #{teamId}
      AND target_count = complete_count + 1
</update>

<!-- 查询拼团信息 -->
<select id="queryGroupBuyTeamByTeamId" parameterType="java.lang.String"
        resultType="cn.byp.infrastructure.dao.po.GroupBuyOrder">
    SELECT team_id, activity_id, target_count, complete_count, lock_count,
           status, valid_start_time, valid_end_time
    FROM group_buy_order
    WHERE team_id = #{teamId}
</select>
```

### 7.2 IGroupBuyOrderListDao新增方法

```java
/**
 * 更新订单状态为已完成
 * @param groupBuyOrderList 订单对象
 * @return 更新记录数
 */
int updateOrderStatus2COMPLETE(GroupBuyOrderList groupBuyOrderList);

/**
 * 查询拼团已完成订单的外部单号列表
 * @param teamId 拼团ID
 * @return 外部单号列表
 */
List<String> queryGroupBuyCompleteOrderOutTradeNoListByTeamId(String teamId);
```

**Mapper实现**：

```xml
<!-- 更新订单状态为已完成 -->
<update id="updateOrderStatus2COMPLETE" parameterType="cn.byp.infrastructure.dao.po.GroupBuyOrderList">
    UPDATE group_buy_order_list
    SET status = 1,
        out_trade_time = #{outTradeTime}
    WHERE user_id = #{userId}
      AND out_trade_no = #{outTradeNo}
      AND status = 0
</update>

<!-- 查询拼团已完成订单的外部单号列表 -->
<select id="queryGroupBuyCompleteOrderOutTradeNoListByTeamId" parameterType="java.lang.String"
        resultType="java.lang.String">
    SELECT out_trade_no
    FROM group_buy_order_list
    WHERE team_id = #{teamId}
      AND status = 1
</select>
```

### 7.3 INotifyTaskDao（新增）

```java
public interface INotifyTaskDao {
    /**
     * 插入回调任务
     * @param notifyTask 回调任务对象
     */
    void insert(NotifyTask notifyTask);
}
```

**Mapper实现**：

```xml
<insert id="insert" parameterType="cn.byp.infrastructure.dao.po.NotifyTask">
    INSERT INTO notify_task (activity_id, team_id, notify_url, notify_count, notify_status, parameter_json)
    VALUES (#{activityId}, #{teamId}, #{notifyUrl}, #{notifyCount}, #{notifyStatus}, #{parameterJson})
</insert>
```

## 八、与锁单功能的对比

### 8.1 功能对比

| 维度 | 锁单功能 | 结算功能 |
|------|---------|---------|
| **触发时机** | 用户发起拼团/参与拼团 | 用户支付成功 |
| **核心职责** | 创建订单、锁定库存 | 完成结算、更新状态 |
| **数据操作** | INSERT订单明细、UPDATE锁定数量 | UPDATE订单状态、UPDATE完成数量 |
| **业务复杂度** | 中等（规则过滤+订单创建） | 高（规则过滤+状态更新+回调任务） |
| **事务要求** | 强一致性 | 强一致性 |
| **幂等性保证** | biz_id唯一索引 | out_trade_no唯一性校验 |

### 8.2 代码结构对比

**锁单功能**：
```
ITradeLockOrderService
└── TradeLockOrderService
    ├── factory
    │   └── TradeRuleFilterFactory
    └── filter
        ├── ActivityUsabilityRuleFilter
        └── UserTakeLimitRuleFilter
```

**结算功能**：
```
ITradeSettlementOrderService
└── TradeSettlementOrderService
    ├── factory
    │   └── TradeSettlementRuleFilterFactory
    └── filter
        ├── SCRuleFilter
        ├── OutTradeNoRuleFilter
        ├── SettableRuleFilter
        └── EndRuleFilter
```

**对比分析**：
1. 两者都采用责任链模式进行规则过滤
2. 锁单功能关注活动可用性和用户限制
3. 结算功能关注渠道黑名单、订单存在性、时间有效性
4. 结算功能的过滤器更多，业务逻辑更复杂

### 8.3 数据流对比

**锁单流程**：
```
用户请求 → 规则过滤 → 创建/更新拼团主表 → 创建订单明细 → 返回订单ID
```

**结算流程**：
```
支付成功 → 规则过滤 → 更新订单明细状态 → 更新拼团完成数量 → 判断是否达成 → 写入回调任务 → 返回结算结果
```

## 九、关键技术点

### 9.1 事务管理

**@Transactional注解**：
```java
@Transactional(timeout = 500)
public void settlementMarketPayOrder(GroupBuyTeamSettlementAggregate aggregate)
```

**关键点**：
1. 设置超时时间为500ms，防止长时间锁表
2. 确保订单状态更新、拼团数量更新、回调任务写入的原子性
3. 任何一步失败都会回滚，保证数据一致性

### 9.2 幂等性设计

**问题**：支付回调可能重复调用，如何保证不重复结算？

**解决方案**：
1. **订单状态校验**：updateOrderStatus2COMPLETE方法中增加`AND status = 0`条件
2. **更新记录数校验**：判断updateCount是否等于1，不等于则抛异常
3. **外部单号唯一性**：out_trade_no作为唯一标识

**代码体现**：
```xml
<update id="updateOrderStatus2COMPLETE">
    UPDATE group_buy_order_list
    SET status = 1, out_trade_time = #{outTradeTime}
    WHERE user_id = #{userId}
      AND out_trade_no = #{outTradeNo}
      AND status = 0  <!-- 只更新状态为0的订单 -->
</update>
```

```java
int updateCount = groupBuyOrderListDao.updateOrderStatus2COMPLETE(orderListReq);
if (1 != updateCount) {
    throw new AppException(ResponseCode.UPDATE_ZERO);  // 重复调用时updateCount=0
}
```

### 9.3 拼团达成判断

**核心逻辑**：
```java
if (groupBuyTeamEntity.getTargetCount() - groupBuyTeamEntity.getCompleteCount() == 1) {
    // 拼团达成
}
```

**为什么是减1？**
- `completeCount`是当前已完成的人数（不包括本次结算）
- 本次结算会让`completeCount + 1`
- 如果`targetCount - completeCount == 1`，说明本次结算后刚好达成目标

**示例**：
- 3人团，当前已完成2人（completeCount=2）
- 第3人支付成功，进入结算
- 判断：3 - 2 == 1，条件成立
- 更新completeCount为3，拼团达成

### 9.4 责任链上下文传递

**DynamicContext的作用**：
```java
public static class DynamicContext {
    private MarketPayOrderEntity marketPayOrderEntity;
    private GroupBuyTeamEntity groupBuyTeamEntity;
}
```

**数据流转**：
1. SCRuleFilter：不设置上下文数据
2. OutTradeNoRuleFilter：查询订单，设置`marketPayOrderEntity`
3. SettableRuleFilter：从上下文获取`marketPayOrderEntity`，查询拼团，设置`groupBuyTeamEntity`
4. EndRuleFilter：从上下文获取`groupBuyTeamEntity`，组装返回结果

**优势**：
- 避免重复查询数据库
- 过滤器之间解耦，通过上下文传递数据
- 符合单一职责原则

## 十、测试用例

### 10.1 单元测试示例

```java
@Test
public void test_settlementMarketPayOrder() throws Exception {
    // 构建支付成功实体
    TradePaySuccessEntity tradePaySuccessEntity = TradePaySuccessEntity.builder()
        .source("s01")
        .channel("c01")
        .userId("xfg01")
        .outTradeNo("514260871457")
        .outTradeTime(new Date())
        .build();

    // 执行结算
    TradePaySettlementEntity result = tradeSettlementOrderService
        .settlementMarketPayOrder(tradePaySuccessEntity);

    // 断言
    assertNotNull(result);
    assertNotNull(result.getTeamId());
    assertNotNull(result.getActivityId());
    log.info("结算结果：{}", JSON.toJSONString(result));
}
```

### 10.2 集成测试场景

**场景1：正常结算流程**
1. 用户A发起3人团
2. 用户B、C参与拼团
3. 用户A支付成功 → 结算 → completeCount=1
4. 用户B支付成功 → 结算 → completeCount=2
5. 用户C支付成功 → 结算 → completeCount=3，拼团达成，写入回调任务

**场景2：渠道黑名单拦截**
1. 用户支付成功，渠道为s02-c02
2. s02-c02在黑名单中
3. 结算时SCRuleFilter抛出异常E0105
4. 订单不结算

**场景3：订单不存在**
1. 用户支付成功，但订单号不存在
2. OutTradeNoRuleFilter查询订单为null
3. 抛出异常E0104
4. 订单不结算

**场景4：支付超时**
1. 用户支付成功，但支付时间超过拼团结束时间
2. SettableRuleFilter校验时间失败
3. 抛出异常E0106
4. 订单不结算

**场景5：重复结算（幂等性）**
1. 用户A支付成功，第一次结算成功
2. 支付回调重复调用，第二次结算
3. updateOrderStatus2COMPLETE方法中status=0条件不满足
4. updateCount=0，抛出异常UPDATE_ZERO
5. 防止重复结算

## 十一、总结

### 11.1 核心要点

1. **DDD架构**：清晰的分层设计，领域层、基础设施层职责明确
2. **责任链模式**：灵活的规则过滤机制，易于扩展新规则
3. **聚合根模式**：封装业务逻辑，保证数据一致性
4. **事务管理**：确保订单状态、拼团进度、回调任务的原子性
5. **幂等性设计**：防止重复结算，保证数据准确性

### 11.2 技术亮点

1. **责任链上下文传递**：通过DynamicContext实现过滤器间数据共享，避免重复查询
2. **拼团达成判断**：精准的数学逻辑，确保只在最后一人支付时触发回调
3. **数据库乐观锁**：通过WHERE条件中的status=0实现幂等性
4. **回调任务异步化**：拼团达成后写入任务表，由定时任务异步处理

### 11.3 扩展点

1. **新增过滤器**：在TradeSettlementRuleFilterFactory中添加新的过滤器
2. **回调机制**：实现定时任务扫描notify_task表，执行回调
3. **失败重试**：支持回调失败后的重试机制
4. **监控告警**：对结算失败、回调失败进行监控和告警

### 11.4 与锁单功能的协作

```
用户发起拼团
    ↓
锁单功能（ITradeLockOrderService）
    - 创建拼团主表（group_buy_order）
    - 创建订单明细（group_buy_order_list）
    - lockCount + 1
    ↓
用户支付成功
    ↓
结算功能（ITradeSettlementOrderService）
    - 更新订单明细状态（status=1）
    - 更新拼团完成数量（completeCount + 1）
    - 判断是否达成（targetCount == completeCount）
    - 写入回调任务（notify_task）
    ↓
拼团完成
```

### 11.5 学习建议

1. **理解DDD**：掌握领域驱动设计的核心思想，理解实体、聚合、仓储的概念
2. **掌握设计模式**：责任链模式在业务规则过滤中的应用
3. **事务管理**：Spring事务的传播机制、隔离级别、超时设置
4. **幂等性设计**：分布式系统中如何保证接口的幂等性
5. **数据库设计**：表结构设计、索引优化、SQL优化

### 11.6 常见问题

**Q1：为什么要用聚合对象？**
A：聚合对象封装了结算所需的所有实体，保证了业务逻辑的完整性和一致性，符合DDD的聚合根模式。

**Q2：责任链中的DynamicContext有什么作用？**
A：避免重复查询数据库，实现过滤器间的数据共享，提高性能。

**Q3：如何保证结算的幂等性？**
A：通过订单状态校验（status=0）和更新记录数校验（updateCount==1）实现幂等性。

**Q4：拼团达成的判断逻辑为什么是减1？**
A：因为completeCount是当前已完成人数，本次结算会让completeCount+1，所以判断条件是targetCount - completeCount == 1。

**Q5：为什么要单独设计notify_task表？**
A：实现回调任务的异步化处理，支持重试机制，避免阻塞主流程。

---

**文档版本**：v1.0
**编写日期**：2026-02-13
**适用版本**：GroupDeal v1.0+
