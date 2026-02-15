# 拼团回调任务功能实现详解

## 一、功能概述

本功能实现了拼团完成后的异步回调通知机制。当拼团达成目标人数时，系统会自动创建回调任务，并通过定时任务将拼团结果通知到第三方系统。

### 核心特性
- 异步回调：拼团完成后异步通知第三方
- 失败重试：支持最多5次重试机制
- 分布式锁：避免多实例重复执行
- 定时补偿：15秒定时扫描未完成的回调任务

---

## 二、整体架构设计

### 2.1 分层架构

```
trigger层（触发层）
  └─ GroupBuyNotifyJob（定时任务）
  └─ TestApiClientController（模拟第三方接口）

domain层（领域层）
  └─ ITradeSettlementOrderService（结算服务接口）
  └─ TradeSettlementOrderService（结算服务实现）
  └─ ITradePort（外部端口接口）
  └─ ITradeRepository（仓储接口）

infrastructure层（基础设施层）
  └─ TradePort（端口实现）
  └─ TradeRepository（仓储实现）
  └─ GroupBuyNotifyService（HTTP回调服务）
  └─ INotifyTaskDao（数据访问层）
```

### 2.2 设计模式

1. **端口适配器模式（Hexagonal Architecture）**
   - `ITradePort`：定义外部调用的端口接口
   - `TradePort`：实现具体的HTTP调用逻辑
   - 优势：domain层不依赖具体的HTTP框架，易于测试和替换

2. **仓储模式（Repository Pattern）**
   - `ITradeRepository`：定义数据访问接口
   - `TradeRepository`：实现数据访问逻辑
   - 优势：domain层不依赖具体的数据库实现

---

## 三、核心流程详解

### 3.1 回调任务创建流程

**触发时机**：当拼团达成目标人数时

**代码位置**：`TradeRepository.settlementMarketPayOrder()` 第247-271行

```java
// 3. 更新拼团完成状态
if (groupBuyTeamEntity.getTargetCount() - groupBuyTeamEntity.getCompleteCount() == 1) {
    // 更新拼团订单状态为完成
    int updateOrderStatusCount = groupBuyOrderDao.updateOrderStatus2COMPLETE(groupBuyTeamEntity.getTeamId());

    // 查询拼团交易完成外部单号列表
    List<String> outTradeNoList = groupBuyOrderListDao.queryGroupBuyCompleteOrderOutTradeNoListByTeamId(groupBuyTeamEntity.getTeamId());

    // 拼团完成写入回调任务记录
    NotifyTask notifyTask = new NotifyTask();
    notifyTask.setActivityId(groupBuyTeamEntity.getActivityId());
    notifyTask.setTeamId(groupBuyTeamEntity.getTeamId());
    // 兼容旧数据：如果 notifyUrl 为空，使用默认值
    notifyTask.setNotifyUrl(StringUtils.isNotBlank(groupBuyTeamEntity.getNotifyUrl())
            ? groupBuyTeamEntity.getNotifyUrl()
            : "暂无");
    notifyTask.setNotifyCount(0);
    notifyTask.setNotifyStatus(0);
    notifyTask.setParameterJson(JSON.toJSONString(new HashMap<String, Object>() {{
        put("teamId", groupBuyTeamEntity.getTeamId());
        put("outTradeNoList", outTradeNoList);
    }}));

    notifyTaskDao.insert(notifyTask);
    return true;
}
```

**关键点**：
- 判断条件：`targetCount - completeCount == 1`，表示最后一个人支付完成
- 回调参数：包含 teamId 和所有订单的 outTradeNoList
- 初始状态：notifyCount=0, notifyStatus=0（待执行）

### 3.2 定时任务执行流程

**定时任务配置**：`GroupBuyNotifyJob`

```java
@Scheduled(cron = "0/15 * * * * ?")  // 每15秒执行一次
public void exec() {
    try {
        Map<String, Integer> result = tradeSettlementOrderService.execSettlementNotifyJob();
        log.info("定时任务，回调通知拼团完结任务 result:{}", JSON.toJSONString(result));
    } catch (Exception e) {
        log.error("定时任务，回调通知拼团完结任务失败", e);
    }
}
```

**执行流程**：

1. **查询待执行任务**（`TradeSettlementOrderService.execSettlementNotifyJob()`）
   ```java
   List<NotifyTaskEntity> notifyTaskEntityList = repository.queryUnExecutedNotifyTaskList();
   ```

2. **遍历执行回调**
   ```java
   for (NotifyTaskEntity notifyTask : notifyTaskEntityList) {
       // 回调处理 success 成功，error 失败
       String response = port.groupBuyNotify(notifyTask);

       // 根据返回结果更新状态
       if (NotifyTaskHTTPEnumVO.SUCCESS.getCode().equals(response)) {
           repository.updateNotifyTaskStatusSuccess(notifyTask.getTeamId());
           successCount += 1;
       } else if (NotifyTaskHTTPEnumVO.ERROR.getCode().equals(response)) {
           if (notifyTask.getNotifyCount() < 5) {
               repository.updateNotifyTaskStatusError(notifyTask.getTeamId());
               errorCount += 1;
           } else {
               repository.updateNotifyTaskStatusRetry(notifyTask.getTeamId());
               retryCount += 1;
           }
       }
   }
   ```

**重试机制**：
- 失败次数 < 5：继续重试（updateNotifyTaskStatusError）
- 失败次数 >= 5：标记为需要人工介入（updateNotifyTaskStatusRetry）

### 3.3 HTTP回调执行流程

**分布式锁保护**：`TradePort.groupBuyNotify()`

```java
@Override
public String groupBuyNotify(NotifyTaskEntity notifyTask) throws Exception {
    RLock lock = redisService.getLock(notifyTask.lockKey());
    try {
        // 尝试获取锁，等待3秒，获取后立即执行（不持有）
        if (lock.tryLock(3, 0, TimeUnit.SECONDS)) {
            try {
                // 无效的 notifyUrl 则直接返回成功
                if (StringUtils.isBlank(notifyTask.getNotifyUrl()) || "暂无".equals(notifyTask.getNotifyUrl())) {
                    return NotifyTaskHTTPEnumVO.SUCCESS.getCode();
                }
                return groupBuyNotifyService.groupBuyNotify(notifyTask.getNotifyUrl(), notifyTask.getParameterJson());
            } finally {
                if (lock.isLocked() && lock.isHeldByCurrentThread()) {
                    lock.unlock();
                }
            }
        }
        return NotifyTaskHTTPEnumVO.NULL.getCode();
    } catch (Exception e) {
        Thread.currentThread().interrupt();
        return NotifyTaskHTTPEnumVO.NULL.getCode();
    }
}
```

**关键点**：
- 锁的key：`notify_job_lock_key_{teamId}`
- 避免多实例重复执行同一个回调任务
- 兼容旧数据：notifyUrl为空或"暂无"时直接返回成功

---

## 四、仓储层接口详解

### 4.1 ITradeRepository 新增接口

**回调任务查询接口**：

```java
// 查询所有未执行的回调任务
List<NotifyTaskEntity> queryUnExecutedNotifyTaskList();

// 查询指定teamId的未执行回调任务
List<NotifyTaskEntity> queryUnExecutedNotifyTaskList(String teamId);
```

**回调任务状态更新接口**：

```java
// 更新任务状态为成功
int updateNotifyTaskStatusSuccess(String teamId);

// 更新任务状态为失败（增加失败次数）
int updateNotifyTaskStatusError(String teamId);

// 更新任务状态为需要重试（超过最大重试次数）
int updateNotifyTaskStatusRetry(String teamId);
```

**实现位置**：`TradeRepository` 第285-330行

```java
@Override
public List<NotifyTaskEntity> queryUnExecutedNotifyTaskList() {
    List<NotifyTask> notifyTaskList = notifyTaskDao.queryUnExecutedNotifyTaskList();
    if (notifyTaskList.isEmpty()) return new ArrayList<>();

    List<NotifyTaskEntity> notifyTaskEntities = new ArrayList<>();
    for (NotifyTask notifyTask : notifyTaskList) {
        NotifyTaskEntity notifyTaskEntity = NotifyTaskEntity.builder()
                    .teamId(notifyTask.getTeamId())
                    .notifyUrl(notifyTask.getNotifyUrl())
                    .notifyCount(notifyTask.getNotifyCount())
                    .parameterJson(notifyTask.getParameterJson())
                    .build();
        notifyTaskEntities.add(notifyTaskEntity);
    }
    return notifyTaskEntities;
}
```

**职责**：
- 将数据库PO对象（NotifyTask）转换为领域实体（NotifyTaskEntity）
- 封装数据访问逻辑，domain层不直接依赖DAO

### 4.2 ITradePort 接口

**接口定义**：

```java
public interface ITradePort {
    String groupBuyNotify(NotifyTaskEntity notifyTask) throws Exception;
}
```

**实现位置**：`TradePort`

**职责**：
- 定义外部HTTP调用的端口接口
- 实现分布式锁控制
- 调用底层HTTP服务（GroupBuyNotifyService）

**为什么需要ITradePort？**
- **依赖倒置原则**：domain层定义接口，infrastructure层实现
- **易于测试**：可以mock ITradePort进行单元测试
- **解耦**：domain层不依赖具体的HTTP框架（OkHttp）

### 4.3 INotifyTaskDao 数据访问接口

```java
@Mapper
public interface INotifyTaskDao {
    void insert(NotifyTask notifyTask);

    List<NotifyTask> queryUnExecutedNotifyTaskList();

    NotifyTask queryUnExecutedNotifyTaskByTeamId(String teamId);

    int updateNotifyTaskStatusSuccess(String teamId);

    int updateNotifyTaskStatusError(String teamId);

    int updateNotifyTaskStatusRetry(String teamId);
}
```

**职责**：
- 定义数据库操作接口
- 由MyBatis实现具体的SQL执行

---

## 五、OkHttp框架详解

### 5.1 什么是OkHttp？

OkHttp是Square公司开发的一个高效的HTTP客户端框架，具有以下特点：

- **连接池管理**：自动复用HTTP连接，减少延迟
- **GZIP压缩**：自动压缩请求和响应
- **缓存支持**：支持HTTP缓存机制
- **同步/异步**：支持同步和异步请求
- **拦截器**：支持请求和响应拦截器

### 5.2 OkHttp配置

**配置类**：`OKHttpClientConfig`

```java
@Configuration
public class OKHttpClientConfig {
    @Bean
    public OkHttpClient httpClient() {
        return new OkHttpClient();
    }
}
```

**说明**：
- 使用默认配置创建OkHttpClient
- 注册为Spring Bean，可以在其他服务中注入使用
- 生产环境可以配置超时时间、连接池大小等参数

### 5.3 GroupBuyNotifyService 详解

**核心代码**：

```java
@Service
public class GroupBuyNotifyService {

    @Resource
    private OkHttpClient okHttpClient;

    public String groupBuyNotify(String apiUrl, String notifyRequestDTOJSON) throws Exception {
        try {
            // 1. 构建请求参数
            MediaType mediaType = MediaType.parse("application/json");
            RequestBody body = RequestBody.create(mediaType, notifyRequestDTOJSON);
            Request request = new Request.Builder()
                    .url(apiUrl)
                    .post(body)
                    .addHeader("content-type", "application/json")
                    .build();

            // 2. 调用接口
            Response response = okHttpClient.newCall(request).execute();

            // 3. 返回结果
            return response.body().string();
        } catch (Exception e) {
            log.error("拼团回调 HTTP 接口服务异常 {}", apiUrl, e);
            throw new AppException(ResponseCode.HTTP_EXCEPTION);
        }
    }
}
```

**代码详解**：

1. **MediaType.parse("application/json")**
   - 指定请求体的内容类型为JSON
   - MediaType是OkHttp中表示MIME类型的类

2. **RequestBody.create(mediaType, notifyRequestDTOJSON)**
   - 创建请求体
   - 第一个参数：内容类型
   - 第二个参数：请求体内容（JSON字符串）

3. **Request.Builder()**
   - 使用建造者模式构建HTTP请求
   - `.url(apiUrl)`：设置请求URL
   - `.post(body)`：设置为POST请求，并传入请求体
   - `.addHeader("content-type", "application/json")`：添加请求头
   - `.build()`：构建Request对象

4. **okHttpClient.newCall(request).execute()**
   - `newCall(request)`：创建一个Call对象（表示一次HTTP请求）
   - `.execute()`：同步执行请求，阻塞直到收到响应
   - 返回Response对象

5. **response.body().string()**
   - 获取响应体
   - 转换为字符串返回

**为什么使用OkHttp而不是RestTemplate？**
- 更轻量级，性能更好
- 连接池管理更高效
- 支持HTTP/2
- 更灵活的拦截器机制

---

## 六、模拟外部回调接口

### 6.1 TestApiClientController

**代码**：

```java
@Slf4j
@RestController()
@CrossOrigin("*")
@RequestMapping("/api/v1/test/")
public class TestApiClientController {

    /**
     * 模拟回调案例
     *
     * @param notifyRequestDTO 通知回调参数
     * @return success 成功，error 失败
     */
    @RequestMapping(value = "group_buy_notify", method = RequestMethod.POST)
    public String groupBuyNotify(@RequestBody NotifyRequestDTO notifyRequestDTO) {
        log.info("模拟测试第三方服务接收拼团回调 {}", JSON.toJSONString(notifyRequestDTO));
        return "success";
    }
}
```

**说明**：
- 模拟第三方系统接收回调的接口
- 接收参数：NotifyRequestDTO（包含teamId和outTradeNoList）
- 返回"success"表示接收成功

### 6.2 NotifyRequestDTO

```java
@Data
public class NotifyRequestDTO {
    /** 组队ID */
    private String teamId;
    /** 外部单号 */
    private List<String> outTradeNoList;
}
```

**说明**：
- 回调参数对象
- teamId：拼团组队ID
- outTradeNoList：该拼团中所有订单的外部交易单号列表

### 6.3 测试流程

1. 在数据库中配置notifyUrl为：`http://localhost:8091/api/v1/test/group_buy_notify`
2. 当拼团完成时，系统会自动调用这个接口
3. 可以在日志中看到回调参数和返回结果

---

## 七、定时任务详解

### 7.1 Spring定时任务基础

**@Scheduled注解**：

```java
@Scheduled(cron = "0/15 * * * * ?")
public void exec() {
    // 定时任务逻辑
}
```

**Cron表达式解析**：`0/15 * * * * ?`

```
秒  分  时  日  月  周
0/15 *  *  *  *  ?

0/15：从0秒开始，每15秒执行一次
*：任意值
?：不指定值（日和周只能有一个指定值）
```

**常用Cron表达式**：
- `0/15 * * * * ?`：每15秒执行
- `0 0/5 * * * ?`：每5分钟执行
- `0 0 2 * * ?`：每天凌晨2点执行
- `0 0 0 1 * ?`：每月1号凌晨执行

### 7.2 为什么需要定时任务？

**场景1：实时回调失败**
- 拼团完成后会立即尝试回调（TradeSettlementOrderService第81-84行）
- 如果此时第三方系统不可用，回调会失败
- 定时任务会定期扫描失败的任务并重试

**场景2：补偿机制**
- 即使实时回调成功，定时任务也作为补偿机制
- 确保所有拼团完成的回调都能被执行

**场景3：分布式环境**
- 多实例部署时，通过分布式锁确保只有一个实例执行回调
- 定时任务提供了统一的调度入口

### 7.3 定时任务执行逻辑

```java
@Scheduled(cron = "0/15 * * * * ?")
public void exec() {
    try {
        // 调用结算服务的回调任务方法
        Map<String, Integer> result = tradeSettlementOrderService.execSettlementNotifyJob();

        // 记录执行结果
        log.info("定时任务，回调通知拼团完结任务 result:{}", JSON.toJSONString(result));
    } catch (Exception e) {
        log.error("定时任务，回调通知拼团完结任务失败", e);
    }
}
```

**返回结果示例**：
```json
{
  "waitCount": 10,      // 待执行任务数
  "successCount": 8,    // 成功数
  "errorCount": 1,      // 失败数（会重试）
  "retryCount": 1       // 需要人工介入数
}
```

---

## 八、完整调用链路

### 8.1 拼团完成触发回调

```
用户支付完成
  ↓
MarketTradeController.payOrderNotify()
  ↓
TradeSettlementOrderService.settlementMarketPayOrder()
  ↓
TradeRepository.settlementMarketPayOrder()
  ↓
[判断拼团是否完成]
  ↓
notifyTaskDao.insert(notifyTask)  // 创建回调任务
  ↓
TradeSettlementOrderService.execSettlementNotifyJob(teamId)  // 立即尝试回调
  ↓
TradePort.groupBuyNotify()  // 获取分布式锁
  ↓
GroupBuyNotifyService.groupBuyNotify()  // 发送HTTP请求
  ↓
TestApiClientController.groupBuyNotify()  // 第三方接收回调
  ↓
[根据返回结果更新任务状态]
```

### 8.2 定时任务补偿

```
定时任务触发（每15秒）
  ↓
GroupBuyNotifyJob.exec()
  ↓
TradeSettlementOrderService.execSettlementNotifyJob()
  ↓
TradeRepository.queryUnExecutedNotifyTaskList()  // 查询待执行任务
  ↓
[遍历任务列表]
  ↓
TradePort.groupBuyNotify()  // 获取分布式锁
  ↓
GroupBuyNotifyService.groupBuyNotify()  // 发送HTTP请求
  ↓
[根据返回结果更新任务状态]
  ↓
[返回执行统计结果]
```

---

## 九、关键技术点总结

### 9.1 架构设计

1. **端口适配器模式**
   - domain层定义接口（ITradePort）
   - infrastructure层实现接口（TradePort）
   - 解耦domain层和具体技术实现

2. **仓储模式**
   - domain层定义数据访问接口（ITradeRepository）
   - infrastructure层实现数据访问（TradeRepository）
   - PO对象和Entity对象分离

### 9.2 可靠性保障

1. **分布式锁**
   - 使用Redis分布式锁
   - 避免多实例重复执行
   - 锁key：`notify_job_lock_key_{teamId}`

2. **重试机制**
   - 失败自动重试，最多5次
   - 超过5次标记为需要人工介入
   - 定时任务定期扫描补偿

3. **异步处理**
   - 拼团完成后立即尝试回调（提高时效性）
   - 失败后由定时任务补偿（保证可靠性）

### 9.3 HTTP调用

1. **OkHttp框架**
   - 轻量级HTTP客户端
   - 连接池管理
   - 同步调用方式

2. **请求构建**
   - MediaType：指定内容类型
   - RequestBody：构建请求体
   - Request.Builder：建造者模式构建请求

### 9.4 定时任务

1. **Spring @Scheduled**
   - Cron表达式配置
   - 每15秒执行一次
   - 异常捕获和日志记录

2. **补偿机制**
   - 定期扫描未完成任务
   - 失败任务自动重试
   - 统计执行结果

---

## 十、数据库设计

### 10.1 notify_task表结构

```sql
CREATE TABLE notify_task (
    id BIGINT PRIMARY KEY AUTO_INCREMENT,
    activity_id BIGINT NOT NULL COMMENT '活动ID',
    team_id VARCHAR(64) NOT NULL COMMENT '拼团ID',
    notify_url VARCHAR(255) NOT NULL COMMENT '回调URL',
    notify_count INT DEFAULT 0 COMMENT '回调次数',
    notify_status INT DEFAULT 0 COMMENT '回调状态：0-待执行，1-成功，2-失败',
    parameter_json TEXT COMMENT '回调参数JSON',
    create_time DATETIME DEFAULT CURRENT_TIMESTAMP,
    update_time DATETIME DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    UNIQUE KEY uk_team_id (team_id)
);
```

### 10.2 状态流转

```
0（待执行）
  ↓
[定时任务执行]
  ↓
1（成功）或 2（失败，继续重试）或 3（失败次数>=5，需要人工介入）
```

---

## 十一、测试验证

### 11.1 本地测试步骤

1. **启动应用**
   ```bash
   mvn spring-boot:run
   ```

2. **配置回调URL**
   - 在数据库中设置notifyUrl为：`http://localhost:8091/api/v1/test/group_buy_notify`

3. **触发拼团完成**
   - 创建拼团订单
   - 完成支付流程
   - 达到目标人数

4. **观察日志**
   ```
   [INFO] 拼团交易-支付订单结算...
   [INFO] 回调通知拼团完结 result:{"waitCount":1,"successCount":1,"errorCount":0,"retryCount":0}
   [INFO] 模拟测试第三方服务接收拼团回调 {"teamId":"xxx","outTradeNoList":["xxx","xxx"]}
   [INFO] 定时任务，回调通知拼团完结任务 result:{"waitCount":0,"successCount":0,"errorCount":0,"retryCount":0}
   ```

### 11.2 异常场景测试

1. **第三方服务不可用**
   - 修改notifyUrl为不存在的地址
   - 观察重试机制是否生效

2. **分布式锁测试**
   - 启动多个应用实例
   - 观察是否只有一个实例执行回调

3. **重试次数测试**
   - 让回调持续失败
   - 观察是否在5次后标记为需要人工介入

---

## 十二、生产环境优化建议

### 12.1 性能优化

1. **批量处理**
   - 定时任务一次处理多个任务
   - 使用线程池并发执行

2. **数据清理**
   - 定期清理已完成的回调任务
   - 避免数据表过大影响查询性能

3. **超时配置**
   - 配置OkHttp的连接超时和读取超时
   - 避免长时间阻塞

### 12.2 监控告警

1. **失败告警**
   - 监控retryCount数量
   - 超过阈值时发送告警

2. **执行统计**
   - 记录每次定时任务的执行结果
   - 分析成功率和失败原因

3. **性能监控**
   - 监控回调接口的响应时间
   - 发现性能瓶颈

### 12.3 安全加固

1. **签名验证**
   - 回调请求添加签名
   - 第三方验证签名防止伪造

2. **HTTPS**
   - 生产环境使用HTTPS
   - 保证数据传输安全

3. **重放攻击防护**
   - 添加时间戳和nonce
   - 防止回调被重放

---

## 十三、常见问题FAQ

### Q1: 为什么需要分布式锁？
A: 在多实例部署时，定时任务会在每个实例上执行。如果不加锁，同一个回调任务可能被多个实例同时执行，导致重复回调。使用分布式锁可以确保同一时刻只有一个实例执行某个回调任务。

### Q2: 为什么拼团完成后要立即回调，还要定时任务？
A: 立即回调可以提高时效性，让第三方系统尽快收到通知。但如果此时第三方系统不可用，回调会失败。定时任务作为补偿机制，定期扫描失败的任务并重试，保证最终一致性。

### Q3: 为什么使用端口适配器模式？
A: 端口适配器模式（六边形架构）可以让domain层不依赖具体的技术实现。例如，domain层只定义ITradePort接口，不关心底层是用OkHttp还是RestTemplate实现。这样可以：
- 易于测试：可以mock接口进行单元测试
- 易于替换：可以随时更换HTTP框架而不影响domain层
- 符合依赖倒置原则：高层模块不依赖低层模块

### Q4: OkHttp和RestTemplate有什么区别？
A:
- OkHttp：Square公司开发，轻量级，性能更好，支持HTTP/2，连接池管理更高效
- RestTemplate：Spring提供，功能更丰富，与Spring生态集成更好，但性能略逊
- 本项目选择OkHttp是因为回调场景对性能要求较高，且不需要RestTemplate的复杂功能

### Q5: 为什么重试次数限制为5次？
A: 5次是一个经验值，可以根据实际情况调整。如果一直重试失败，说明可能是第三方系统长期不可用或配置错误，此时应该标记为需要人工介入，避免无限重试浪费资源。

### Q6: 定时任务的执行频率如何选择？
A: 15秒是一个平衡值：
- 太频繁（如1秒）：增加系统负担，大部分时候都查不到待执行任务
- 太慢（如5分钟）：回调延迟太大，影响用户体验
- 15秒：既能保证及时性，又不会给系统带来太大压力
- 生产环境可以根据实际业务需求调整

---

## 十四、总结

本功能通过以下技术实现了可靠的拼团回调机制：

1. **架构设计**：采用端口适配器模式和仓储模式，实现了domain层和infrastructure层的解耦
2. **可靠性保障**：通过分布式锁、重试机制、定时任务补偿，确保回调最终成功
3. **HTTP调用**：使用OkHttp框架实现高效的HTTP调用
4. **定时任务**：使用Spring @Scheduled实现定期扫描和补偿

整个流程清晰、可靠、易于维护，是一个典型的异步回调实现方案。
