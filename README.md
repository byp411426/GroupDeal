# GroupDeal 乐拼商城

GroupDeal 是一个由“拼团交易平台 + 独立支付商城”组成的电商实践项目。系统覆盖用户拼团、商品检索、优惠试算、支付宝沙箱支付、成团、发货、退款、消息通知、好友与排行榜，以及商家端和平台小二端的数据分析能力。

> 本仓库是拼团交易主系统。支付系统位于 [byp411426/s-pay-mall-ddd](https://github.com/byp411426/s-pay-mall-ddd)。两个仓库需要配合运行。

## 系统组成

| 系统 | 职责 | 默认端口 |
| --- | --- | --- |
| GroupDeal Web | 用户端、商家端、小二端统一 React 前端 | `3000` |
| GroupDeal Backend | 商品、营销、拼团、社交、搜索、看板、发货与退款 | `18093` |
| s-pay-mall-ddd | 支付单、支付宝下单/回调/主动查询、支付补偿与退款 | `8080` |
| MySQL | `group_buy_market` 与 `s-pay-mall` 两个数据库 | `3306` |
| Redis | 拼团锁、缓存与并发控制 | `6379` |
| RabbitMQ | 支付、成团、退款等跨系统领域消息 | `5672` |
| Kafka | 用户行为采集与经营看板聚合 | `9092` |
| Elasticsearch | 商品全文检索、中文关键词与相关词召回 | `9200` |

```mermaid
flowchart LR
    U["用户 / 商家 / 平台小二"] --> WEB["React + Vite :3000"]
    WEB --> GD["GroupDeal :18093"]
    WEB --> PAY["s-pay-mall-ddd :8080"]
    GD --> MYSQL[("MySQL")]
    GD --> REDIS[("Redis")]
    GD --> ES[("Elasticsearch")]
    GD --> KAFKA[["Kafka"]]
    PAY --> MYSQL
    PAY --> MQ[["RabbitMQ"]]
    MQ --> GD
    PAY <--> ALIPAY["支付宝沙箱"]
    ALIPAY --> TUNNEL["公网穿透地址"]
    TUNNEL --> PAY
```

## 主要功能

### 用户端

- 注册、登录、角色识别与个人中心。
- 商品分类、推荐、详情、SKU、商家信息和活动价格展示。
- Elasticsearch 商品搜索，支持商品名、品牌、型号、中文关键词及相关词召回。
- 单独购买、发起拼团、加入已有团、优惠券试算与锁单。
- 支付宝沙箱支付、主动支付核验、异步回调与失败补偿。
- 订单状态、拼团进度、发货、退款/售后。
- 支付成功、成团成功、发货、退款等消息通知；消息按时间倒序展示。
- 好友申请、好友列表、全站榜与好友榜。商家和平台小二不参与用户排行榜。

### 商家端

- 仅管理所属商家的商品。
- 创建商品、维护 SKU/价格、上下架和商品图片。
- 查看本商家全部商品及单品维度的浏览、锁单、支付和转化数据。
- 按日期、品类、商品筛选经营数据。

### 平台小二端

- 查看全平台经营概览。
- 按商家、品类和具体商品下钻分析。
- 查看浏览 → 锁单 → 支付转化漏斗、GMV、订单与成团数据。
- 商品治理、风险记录及平台运营入口。

### 交易与消息

- 拼团人数、订单、支付和团队状态采用独立状态机。
- RabbitMQ 传递支付成功、退款、库存回滚等跨系统消息。
- Kafka 接收用户浏览、锁单、支付等行为并聚合到经营看板。
- 定时任务处理超时订单、团过期、支付回调补偿、退款消息重试、模拟发货和每日 Mock 数据刷新。

## 技术栈

- 后端：Java 17、Spring Boot 3.4、DDD 分层、MyBatis、MySQL 8、Redisson。
- 前端：React 18、Vite 6、React Router、NutUI。
- 搜索：Elasticsearch 8。
- 消息：RabbitMQ、Kafka。
- 支付：支付宝开放平台沙箱、RSA2 验签、异步通知与主动查询。
- 构建与部署：Maven、npm、Docker Compose、Nginx。
- 支付项目：Java 8 兼容源码、Spring Boot 2.7、支付宝 Java SDK。

## 目录结构

```text
GroupDeal
├── GroupDeal-api             # 对外接口和 DTO
├── GroupDeal-domain          # 领域模型与业务服务
├── GroupDeal-infrastructure  # MyBatis、Redis、ES、外部适配
├── GroupDeal-trigger         # HTTP、MQ、Kafka、定时任务入口
├── GroupDeal-types           # 通用类型与消息模型
├── GroupDeal-app             # Spring Boot 启动与配置
└── docs
    ├── dev-ops               # Docker、MySQL、ES、消息中间件资料
    └── nginx/GroupDeal-frontend
                               # React 前端
```

## 本地环境要求

- JDK 17
- Maven 3.8+
- Node.js 18+、npm 9+
- MySQL 8
- Redis 6+
- RabbitMQ 3.12+
- Kafka 3.x
- Elasticsearch 8.x
- 支付宝开放平台沙箱账号
- 一个可接收公网 HTTP 请求的内网穿透工具，例如 Cloudflare Tunnel、ngrok、frp 或 natapp

## 1. 获取两个仓库

```bash
git clone git@github.com:byp411426/GroupDeal.git
git clone git@github.com:byp411426/s-pay-mall-ddd.git
```

建议保持为同级目录：

```text
java_project/
├── GroupDeal/
└── s-pay-mall-ddd/
```

## 2. 启动基础设施

GroupDeal 提供了拆分的 Compose 文件：

```bash
cd GroupDeal/docs/dev-ops

export MYSQL_ROOT_PASSWORD='请设置强密码'
export REDIS_ADMIN_PASSWORD='请设置强密码'

docker compose -f docker-compose-environment.yml up -d
docker compose -f docker-compose-rabbitmq.yml up -d
docker compose -f docker-compose-kafka.yml up -d
docker compose -f docker-compose-elasticsearch.yml up -d
```

也可以使用本机已安装的服务。两个 Java 系统可以共用一套 MySQL 和 RabbitMQ，但必须使用不同数据库。

> `docker-compose-environment.yml` 映射 MySQL 到宿主机 `13306`。若使用该 Compose，请将两个项目的 JDBC URL 端口改为 `13306`。

## 3. 初始化数据库

创建数据库：

```sql
CREATE DATABASE group_buy_market
  DEFAULT CHARACTER SET utf8mb4
  COLLATE utf8mb4_unicode_ci;

CREATE DATABASE `s-pay-mall`
  DEFAULT CHARACTER SET utf8mb4
  COLLATE utf8mb4_unicode_ci;
```

GroupDeal 的基础脚本和增量脚本位于 `docs/dev-ops/mysql/sql/`。建议先导入基础结构，再按文件日期顺序执行 `2026-*.sql`：

```bash
mysql -uroot -p group_buy_market < docs/dev-ops/mysql/sql/3-3-group_buy_market.sql
mysql -uroot -p group_buy_market < docs/dev-ops/mysql/sql/user-table.sql

for file in docs/dev-ops/mysql/sql/2026-*.sql; do
  mysql -uroot -p group_buy_market < "$file"
done
```

以下文件是演示、修复或测试用途，不建议在生产库自动执行：

- `test-settlement-data.sql`
- `update-dates-to-2027.sql`
- `insert_real_teams.sql`
- `insert_teams_correct.sql`

支付商城数据库请按其仓库 README 初始化。

## 4. 配置 GroupDeal

复制环境变量模板并按实际环境填写：

```bash
cp .env.example .env.local
set -a
source .env.local
set +a
```

关键变量：

| 变量 | 说明 |
| --- | --- |
| `GROUPDEAL_DB_URL` | `group_buy_market` JDBC URL |
| `GROUPDEAL_DB_USERNAME` / `GROUPDEAL_DB_PASSWORD` | 数据库账号 |
| `REDIS_HOST` / `REDIS_PORT` | Redis |
| `RABBITMQ_*` | RabbitMQ |
| `KAFKA_BOOTSTRAP_SERVERS` | Kafka 地址 |
| `ELASTICSEARCH_URIS` | Elasticsearch 地址 |

配置源位于 `GroupDeal-app/src/main/resources/application-dev.yml`，仓库中不保存真实密码和密钥。

## 5. 配置支付宝沙箱和公网回调

支付配置在支付仓库中完成，流程如下：

1. 登录支付宝开放平台，在沙箱应用中取得 `APP_ID`。
2. 使用支付宝密钥工具生成 RSA2 应用私钥和应用公钥。
3. 将应用公钥上传到支付宝，取得“支付宝公钥”。不要把应用私钥提交到 Git。
4. 启动支付服务 `8080`。
5. 使用穿透工具把公网 HTTPS/HTTP 地址转发到本机 `8080`。
6. 将异步通知地址设为：

```text
https://你的公网域名/api/v1/alipay/alipay_notify_url
```

7. 将同步返回地址设为：

```text
http://127.0.0.1:8080/api/v1/alipay/pay_result_redirect
```

8. 支付前端回跳固定使用 GroupDeal 的 `3000`，不要填写 Vite 默认的 `5173`。

支付宝异步通知可能因隧道或沙箱网络延迟。系统同时实现了同步返回核验、前端主动查询和定时补偿，最终支付状态必须以支付宝查询或验签通过的回调为准。

## 6. 启动后端

先启动支付商城，再启动 GroupDeal。

```bash
# 终端 1：支付商城
cd ../s-pay-mall-ddd
mvn clean package -DskipTests
java -jar s-pay-mall-ddd-app/target/s-pay-mall-ddd-app.jar \
  --spring.profiles.active=dev \
  --server.port=8080

# 终端 2：GroupDeal
cd ../GroupDeal
mvn clean package -DskipTests
java -jar GroupDeal-app/target/GroupDeal-app.jar \
  --spring.profiles.active=dev \
  --server.port=18093
```

不要在正在运行同一个可执行 JAR 时再次执行 Maven 打包；打包会覆盖 JAR，可能导致运行中的 Spring Boot 类加载失败。开发时建议使用 IDE 启动，或先停止旧进程再重新打包。

## 7. 启动前端

```bash
cd docs/nginx/GroupDeal-frontend
npm ci
npm run dev
```

打开 [http://localhost:3000](http://localhost:3000)。

Vite 代理关系：

- `/api` → `http://127.0.0.1:18093`
- `/mall-api` → `http://127.0.0.1:8080`

## 8. 初始化 Elasticsearch

```bash
curl http://127.0.0.1:9200
```

索引配置和说明位于 `docs/dev-ops/es/`。应用配置：

```yaml
goods:
  search:
    elasticsearch:
      enabled: true
```

ES 不可用时应先检查 `ELASTICSEARCH_URIS`、索引是否创建以及商品数据是否已同步；不要用前端假数据代替检索结果。

## 测试与构建

```bash
# GroupDeal 后端（完整测试需要先启动 MySQL，并配置上文环境变量）
mvn -DskipTests package
mvn test

# GroupDeal 前端
cd docs/nginx/GroupDeal-frontend
npm test
npm run build

# 支付系统（从 GroupDeal-frontend 目录进入同级仓库）
cd ../../../../s-pay-mall-ddd
mvn test
```

## 核心交易流程

```mermaid
sequenceDiagram
    participant U as 用户
    participant G as GroupDeal
    participant P as 支付商城
    participant A as 支付宝
    participant Q as RabbitMQ

    U->>G: 发起/加入拼团并锁单
    G->>P: 创建支付单
    P->>A: 创建支付宝交易
    A-->>U: 收银台支付
    A-->>P: 异步通知（公网回调）
    P->>P: 验签并更新 PAY_SUCCESS
    P->>Q: 发布支付成功消息
    Q->>G: 结算拼团订单
    G->>G: 成团则进入发货流程
    G-->>U: 支付/成团/发货消息
```

## 常见问题

### 支付宝已经支付，页面仍显示未支付

检查：

1. `ALIPAY_NOTIFY_URL` 是否能从公网访问。
2. 隧道是否转发到 `8080`。
3. 支付商城 `/api/v1/alipay/query_pay_result` 是否可用。
4. 支付商城数据库是否为 `PAY_SUCCESS`。
5. RabbitMQ 是否正常，支付成功消息是否已被 GroupDeal 消费。

关闭支付弹窗只应关闭界面，不能取消业务订单。

### 8080 端口存在但请求被 reset

检查是否在 Java 进程运行期间重新打包并覆盖了正在执行的 JAR。停止旧进程，完成构建后再干净启动。

### 首页与详情价格不一致

列表、详情、规格、团队和锁单必须使用同一营销试算/团队锁定价格。商品中心价格只能作为加载失败时的兜底展示。

### 看板没有数据

确认 Kafka 已启动，生产者和消费者使用同一 `KAFKA_BOOTSTRAP_SERVERS`，并检查浏览、锁单、支付事件是否已进入聚合表。

## 安全说明

- 不要提交数据库密码、支付宝应用私钥、微信密钥、隧道令牌或生产回调地址。
- 本项目已使用环境变量读取敏感配置。
- 曾经暴露过的支付宝/微信/隧道凭据必须在对应平台重新生成，删除代码里的值并不能使旧密钥失效。
- 生产环境必须使用 HTTPS、强密码、最小权限数据库账号和可靠的公网回调域名。
- 当前密码摘要保留了历史 MD5 兼容逻辑，学习和本地联调可用；生产部署前必须迁移到 BCrypt/Argon2，并为所有带 `userId` 的写接口统一启用服务端会话鉴权。

## License

项目基于 DDD 脚手架演进，依赖和原始脚手架许可见各模块 `pom.xml`。新增业务代码仅用于学习与交流，商用前请自行核对第三方数据、图片和依赖许可。
