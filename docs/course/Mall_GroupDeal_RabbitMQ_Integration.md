# 商城与拼团 RabbitMQ 对接说明

## 链路

1. 商城创建支付单时，先调用 GroupDeal `lock_market_pay_order`
2. 商城把自己的 `orderId` 直接作为 GroupDeal 的 `outTradeNo`
3. 支付宝回调成功后，商城更新 `pay_order`
4. 商城向 RabbitMQ 发送支付成功消息
5. GroupDeal 消费消息后调用既有结算链路，更新拼团订单为已支付
6. GroupDeal 写入模拟发货任务，定时任务更新发货状态
7. 如果拼团满员，继续复用 `notify_task` 回调商城

## MQ 契约

- `exchange`: `groupdeal.pay.exchange`
- `queue`: `groupdeal.pay.success.queue`
- `routingKey`: `groupdeal.pay.success`

消息体示例：

```json
{
  "messageId": "8d8c8d66-8a8e-4d00-a01a-d53f6d4ef1c8",
  "orderId": "53461720837291",
  "userId": "xfg01",
  "teamId": "83992827",
  "activityId": 100123,
  "groupBuyOrderId": "906642271181",
  "goodsId": "9890001",
  "source": "s01",
  "channel": "c01",
  "outTradeNo": "53461720837291",
  "alipayTradeNo": "2026032022001499999999999999",
  "outTradeTime": "2026-03-20 20:01:02",
  "totalAmount": 90.00
}
```

## 本地启动

### 1. 启动 RabbitMQ

```bash
cd /Users/linnuo/IdeaProjects/java_project/GroupDeal/docs/dev-ops
docker compose -f docker-compose-rabbitmq.yml up -d
```

RabbitMQ 管理台：

- URL: `http://127.0.0.1:15672`
- 用户名: `guest`
- 密码: `guest`

### 2. 启动应用

- 商城：`http://127.0.0.1:8080`
- 拼团：`http://127.0.0.1:8092`

## 创建支付单请求

商城 `create_pay_order` 现在支持直接带拼团参数：

```json
{
  "userId": "xfg01",
  "productId": "100001",
  "teamId": "",
  "activityId": 100123,
  "goodsId": "9890001",
  "source": "s01",
  "channel": "c01"
}
```

说明：

- `activityId/goodsId` 有值时会触发 GroupDeal 锁单
- `goodsId/source/channel` 为空时，商城会回退到 `productId/s01/c01`
- `teamId` 为空表示开新团，不为空表示参团

## SQL

- 商城增量 SQL：`/Users/linnuo/IdeaProjects/java_project/s-pay-mall-ddd/docs/dev-ops/mysql/sql/2026-03-20-s-pay-mall-groupdeal-integration.sql`
- 拼团增量 SQL：`/Users/linnuo/IdeaProjects/java_project/GroupDeal/docs/dev-ops/mysql/sql/2026-03-20-groupdeal-pay-integration.sql`
- 拼团演示商品/活动/订单 SQL：`/Users/linnuo/IdeaProjects/java_project/GroupDeal/docs/dev-ops/mysql/sql/2026-03-20-demo-groupbuy-catalog.sql`

建议执行顺序：

1. `3-3-group_buy_market.sql`
2. `2026-03-20-groupdeal-pay-integration.sql`
3. `2026-03-20-demo-groupbuy-catalog.sql`
4. `2026-03-20-s-pay-mall-groupdeal-integration.sql`

执行完成后，默认会有 6 个演示商品、6 个营销活动，以及一批演示中的拼团订单：

- `demo-user-10001` 可直接看到 `未支付 / 拼团中 / 待发货 / 已发货` 四种状态
- `9890001` 到 `9890006` 都能在商城主界面展示
- 部分活动带有正在进行中的队伍，方便直接点“参团支付”

## 前端

- 商城主界面前端：`/Users/linnuo/IdeaProjects/java_project/s-pay-mall-ddd/docs/dev-ops/nginx/pay-mall-frontend`
- 环境变量：
  - `VITE_API_BASE_URL=http://127.0.0.1:8080`
  - `VITE_GROUP_DEAL_BASE_URL=http://127.0.0.1:8092/api/v1/gbm`

本地运行：

```bash
cd /Users/linnuo/IdeaProjects/java_project/s-pay-mall-ddd/docs/dev-ops/nginx/pay-mall-frontend
npm install
npm run dev
```

构建静态资源：

```bash
cd /Users/linnuo/IdeaProjects/java_project/s-pay-mall-ddd/docs/dev-ops/nginx/pay-mall-frontend
npm run build
```

## 关键实现位置

- 商城锁单与支付回调：`/Users/linnuo/IdeaProjects/java_project/s-pay-mall-ddd/s-pay-mall-ddd-trigger/src/main/java/cn/bugstack/trigger/http/AliPayController.java`
- 商城发 MQ：`/Users/linnuo/IdeaProjects/java_project/s-pay-mall-ddd/s-pay-mall-ddd-infrastructure/src/main/java/cn/bugstack/infrastructure/adapter/repository/OrderRepository.java`
- 拼团消费 MQ：`/Users/linnuo/IdeaProjects/java_project/GroupDeal/GroupDeal-trigger/src/main/java/cn/byp/trigger/listener/PaySuccessMessageListener.java`
- 拼团结算：`/Users/linnuo/IdeaProjects/java_project/GroupDeal/GroupDeal-domain/src/main/java/cn/byp/domain/trade/service/settlement/TradeSettlementOrderService.java`
- 拼团模拟发货：`/Users/linnuo/IdeaProjects/java_project/GroupDeal/GroupDeal-trigger/src/main/java/cn/byp/trigger/job/GroupBuyDeliveryJob.java`
- 拼团完成回调商城：`/Users/linnuo/IdeaProjects/java_project/s-pay-mall-ddd/s-pay-mall-ddd-trigger/src/main/java/cn/bugstack/trigger/http/GroupBuyNotifyController.java`
