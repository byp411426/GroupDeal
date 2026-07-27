# GroupDeal 领域边界说明

## 原则

按业务能力切分领域，不要按「页面菜单」或「看起来像一块」合并。一个领域只拥有一类聚合与不变式；跨域协作用端口 / 事件 / 应用层编排，不互相直接写对方表。

## 领域一览

| 领域 | 判定 | 职责 | 不负责 |
|------|------|------|--------|
| **activity** | Keep | 拼团活动试算、折扣策略、规则树试算 | 锁单落库、支付结算 |
| **trade** | Keep | 锁单 / 结算 / 退单 / 团到期 / 发货 | 券模板定义、好友关系 |
| **marketing** | Keep | 积分、抽奖、优惠券生命周期与核算 | 拼团成团规则 |
| **goods** | Keep | 商品主数据（MySQL）+ 搜索读模型（ES） | 拼团营销配置 |
| **social** | Keep | 好友关系、排行榜、**站内信内容**（好友申请等） | 运营看板、短信/邮件通道 |
| **invite** | Keep | 邀请助力规则树（新/老/VIP），属增长营销 | 好友 CRUD |
| **risk** | Keep | 黑名单 / 频控 / 设备指纹 / 行为风控（block） | 业务成团逻辑 |
| **notification** | Keep | **多通道投递**（InApp / SMS / Email / WebSocket） | 好友业务语义 |
| **dashboard** | Keep 且独立 | 运营行为看板（VIEW / LOCK / SETTLEMENT PV·UV） | 社交关系、站内信 |
| **tag** | Keep | 人群标签批次 | 实时社交 |

## 关键澄清

### 1. dashboard 不是社交

`dashboard` 消费/统计用户行为（Kafka），服务运营看转化，和「加好友 / 排行榜」无关。  
前端与文档不要挂在「社交」菜单下讲述。**禁止**把 dashboard 并入 social。

### 2. social 与 notification 的分工

- **social**：决定「发生了什么社交事实」以及站内信**业务内容**（谁申请加好友、文案、跳转业务 ID）。
- **notification**：决定「怎么送到用户」——通道选择、重试、模板投递。

当前代码中 `SocialService` 仍会直接写入站内信实体，这是历史耦合。目标形态：

```text
SocialService 产生社交事件
        ↓
NotificationDispatchService（InApp 通道）落库 / 推送
```

本阶段保持包结构不变；social 侧仅通过注释标明边界，后续再做事件解耦。

### 3. invite 不并入 social

邀请助力是营销规则树（与 activity 试算同类），不是好友图。继续独立在 `invite`。

### 4. risk 即「block」能力

账号/设备拦截、频控放在 `risk`，不要散落到 trade / marketing 各写一套（marketing 黑名单可逐步收敛到 risk）。

## 与支付商城的边界

- **GroupDeal**：拼团、营销、券、商品搜索、社交与风控。
- **s-pay-mall-ddd**：下单收银、支付宝、支付成功 MQ。  
拼团规则不进支付商城；支付通道不进 GroupDeal。
