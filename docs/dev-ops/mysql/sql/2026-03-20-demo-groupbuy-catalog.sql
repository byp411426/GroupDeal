USE `group_buy_market`;

-- prerequisite:
-- 1) run 3-3-group_buy_market.sql
-- 2) run 2026-03-20-groupdeal-pay-integration.sql

INSERT INTO `group_buy_discount` (`discount_id`, `discount_name`, `discount_desc`, `discount_type`, `market_plan`, `market_expr`, `tag_id`)
VALUES
    ('26030101', '技术图书直降12元', '拼团技术图书直降12元', 0, 'MJ', '100,12', NULL),
    ('26030102', '微服务专场直降20元', '微服务主题商品直降20元', 0, 'ZJ', '20', NULL),
    ('26030103', '缓存专场直降18元', '缓存高并发商品直降18元', 0, 'ZJ', '18', NULL),
    ('26030104', '消息中间件直降30元', '消息驱动联调商品直降30元', 0, 'ZJ', '30', NULL),
    ('26030105', '架构专题直降50元', '架构与支付案例专题直降50元', 0, 'ZJ', '50', NULL),
    ('26030106', '实时流新品直降10元', '实时流处理专题直降10元', 0, 'ZJ', '10', NULL)
ON DUPLICATE KEY UPDATE
    `discount_name` = VALUES(`discount_name`),
    `discount_desc` = VALUES(`discount_desc`),
    `discount_type` = VALUES(`discount_type`),
    `market_plan` = VALUES(`market_plan`),
    `market_expr` = VALUES(`market_expr`),
    `tag_id` = VALUES(`tag_id`),
    `update_time` = NOW();

INSERT INTO `sku` (`source`, `channel`, `goods_id`, `goods_name`, `original_price`)
VALUES
    ('s01', 'c01', '9890001', '手写MyBatis渐进式源码实践', 100.00),
    ('s01', 'c01', '9890002', 'Spring Boot微服务实战手册', 129.00),
    ('s01', 'c01', '9890003', 'Redis高性能缓存设计', 88.00),
    ('s01', 'c01', '9890004', 'RabbitMQ消息驱动开发', 159.00),
    ('s01', 'c01', '9890005', 'DDD支付架构落地指南', 199.00),
    ('s01', 'c01', '9890006', 'Kafka实时数据流实践', 69.00)
ON DUPLICATE KEY UPDATE
    `source` = VALUES(`source`),
    `channel` = VALUES(`channel`),
    `goods_name` = VALUES(`goods_name`),
    `original_price` = VALUES(`original_price`),
    `update_time` = NOW();

INSERT INTO `group_buy_activity`
(`activity_id`, `activity_name`, `discount_id`, `group_type`, `take_limit_count`, `target`, `valid_time`, `status`, `start_time`, `end_time`, `tag_id`, `tag_scope`)
VALUES
    (100201, 'MyBatis源码拼团专场', '26030101', 1, 5, 3, 360, 1, DATE_SUB(NOW(), INTERVAL 1 DAY), DATE_ADD(NOW(), INTERVAL 90 DAY), NULL, NULL),
    (100202, '微服务开团专区', '26030102', 1, 5, 2, 240, 1, DATE_SUB(NOW(), INTERVAL 1 DAY), DATE_ADD(NOW(), INTERVAL 90 DAY), NULL, NULL),
    (100203, 'Redis性能调优团', '26030103', 1, 5, 3, 300, 1, DATE_SUB(NOW(), INTERVAL 1 DAY), DATE_ADD(NOW(), INTERVAL 90 DAY), NULL, NULL),
    (100204, 'RabbitMQ异步联调团', '26030104', 1, 5, 3, 180, 1, DATE_SUB(NOW(), INTERVAL 1 DAY), DATE_ADD(NOW(), INTERVAL 90 DAY), NULL, NULL),
    (100205, 'DDD支付专题团', '26030105', 1, 5, 4, 480, 1, DATE_SUB(NOW(), INTERVAL 1 DAY), DATE_ADD(NOW(), INTERVAL 90 DAY), NULL, NULL),
    (100206, 'Kafka实时链路新品团', '26030106', 1, 5, 2, 180, 1, DATE_SUB(NOW(), INTERVAL 1 DAY), DATE_ADD(NOW(), INTERVAL 90 DAY), NULL, NULL)
ON DUPLICATE KEY UPDATE
    `activity_name` = VALUES(`activity_name`),
    `discount_id` = VALUES(`discount_id`),
    `group_type` = VALUES(`group_type`),
    `take_limit_count` = VALUES(`take_limit_count`),
    `target` = VALUES(`target`),
    `valid_time` = VALUES(`valid_time`),
    `status` = VALUES(`status`),
    `start_time` = VALUES(`start_time`),
    `end_time` = VALUES(`end_time`),
    `tag_id` = VALUES(`tag_id`),
    `tag_scope` = VALUES(`tag_scope`),
    `update_time` = NOW();

INSERT INTO `sc_sku_activity` (`source`, `channel`, `activity_id`, `goods_id`)
VALUES
    ('s01', 'c01', 100201, '9890001'),
    ('s01', 'c01', 100202, '9890002'),
    ('s01', 'c01', 100203, '9890003'),
    ('s01', 'c01', 100204, '9890004'),
    ('s01', 'c01', 100205, '9890005'),
    ('s01', 'c01', 100206, '9890006')
ON DUPLICATE KEY UPDATE
    `activity_id` = VALUES(`activity_id`),
    `update_time` = NOW();

INSERT INTO `group_buy_order`
(`team_id`, `activity_id`, `source`, `channel`, `original_price`, `deduction_price`, `pay_price`, `target_count`, `complete_count`, `lock_count`, `status`, `valid_start_time`, `valid_end_time`, `notify_url`)
VALUES
    ('DG200101', 100201, 's01', 'c01', 100.00, 12.00, 88.00, 3, 2, 2, 0, DATE_SUB(NOW(), INTERVAL 2 HOUR), DATE_ADD(NOW(), INTERVAL 6 HOUR), 'http://127.0.0.1:8080/api/v1/test/group_buy_notify'),
    ('DG200102', 100202, 's01', 'c01', 129.00, 20.00, 109.00, 2, 2, 2, 1, DATE_SUB(NOW(), INTERVAL 5 HOUR), DATE_ADD(NOW(), INTERVAL 4 HOUR), 'http://127.0.0.1:8080/api/v1/test/group_buy_notify'),
    ('DG200103', 100203, 's01', 'c01', 88.00, 18.00, 70.00, 3, 3, 3, 1, DATE_SUB(NOW(), INTERVAL 10 HOUR), DATE_ADD(NOW(), INTERVAL 2 HOUR), 'http://127.0.0.1:8080/api/v1/test/group_buy_notify'),
    ('DG200104', 100204, 's01', 'c01', 159.00, 30.00, 129.00, 3, 1, 2, 0, DATE_SUB(NOW(), INTERVAL 1 HOUR), DATE_ADD(NOW(), INTERVAL 5 HOUR), 'http://127.0.0.1:8080/api/v1/test/group_buy_notify'),
    ('DG200105', 100205, 's01', 'c01', 199.00, 50.00, 149.00, 4, 2, 3, 0, DATE_SUB(NOW(), INTERVAL 3 HOUR), DATE_ADD(NOW(), INTERVAL 8 HOUR), 'http://127.0.0.1:8080/api/v1/test/group_buy_notify'),
    ('DG200106', 100206, 's01', 'c01', 69.00, 10.00, 59.00, 2, 1, 1, 0, DATE_SUB(NOW(), INTERVAL 40 MINUTE), DATE_ADD(NOW(), INTERVAL 2 HOUR), 'http://127.0.0.1:8080/api/v1/test/group_buy_notify')
ON DUPLICATE KEY UPDATE
    `activity_id` = VALUES(`activity_id`),
    `source` = VALUES(`source`),
    `channel` = VALUES(`channel`),
    `original_price` = VALUES(`original_price`),
    `deduction_price` = VALUES(`deduction_price`),
    `pay_price` = VALUES(`pay_price`),
    `target_count` = VALUES(`target_count`),
    `complete_count` = VALUES(`complete_count`),
    `lock_count` = VALUES(`lock_count`),
    `status` = VALUES(`status`),
    `valid_start_time` = VALUES(`valid_start_time`),
    `valid_end_time` = VALUES(`valid_end_time`),
    `notify_url` = VALUES(`notify_url`),
    `update_time` = NOW();

INSERT INTO `group_buy_order_list`
(`user_id`, `team_id`, `order_id`, `activity_id`, `start_time`, `end_time`, `goods_id`, `source`, `channel`, `original_price`, `deduction_price`, `pay_price`, `status`, `out_trade_no`, `out_trade_time`, `delivery_status`, `delivery_time`, `delivery_msg`, `biz_id`)
VALUES
    ('demo-user-10001', 'DG200101', '2203001001', 100201, DATE_SUB(NOW(), INTERVAL 2 HOUR), DATE_ADD(NOW(), INTERVAL 6 HOUR), '9890001', 's01', 'c01', 100.00, 12.00, 88.00, 1, '3203001001', DATE_SUB(NOW(), INTERVAL 110 MINUTE), 0, NULL, NULL, 'demo-biz-1001'),
    ('xfg01',           'DG200101', '2203001002', 100201, DATE_SUB(NOW(), INTERVAL 2 HOUR), DATE_ADD(NOW(), INTERVAL 6 HOUR), '9890001', 's01', 'c01', 100.00, 12.00, 88.00, 1, '3203001002', DATE_SUB(NOW(), INTERVAL 90 MINUTE), 0, NULL, NULL, 'demo-biz-1002'),

    ('demo-user-10001', 'DG200102', '2203001003', 100202, DATE_SUB(NOW(), INTERVAL 5 HOUR), DATE_ADD(NOW(), INTERVAL 4 HOUR), '9890002', 's01', 'c01', 129.00, 20.00, 109.00, 1, '3203001003', DATE_SUB(NOW(), INTERVAL 4 HOUR), 0, NULL, NULL, 'demo-biz-1003'),
    ('xfg02',           'DG200102', '2203001004', 100202, DATE_SUB(NOW(), INTERVAL 5 HOUR), DATE_ADD(NOW(), INTERVAL 4 HOUR), '9890002', 's01', 'c01', 129.00, 20.00, 109.00, 1, '3203001004', DATE_SUB(NOW(), INTERVAL 220 MINUTE), 0, NULL, NULL, 'demo-biz-1004'),

    ('demo-user-10001', 'DG200103', '2203001005', 100203, DATE_SUB(NOW(), INTERVAL 10 HOUR), DATE_ADD(NOW(), INTERVAL 2 HOUR), '9890003', 's01', 'c01', 88.00, 18.00, 70.00, 1, '3203001005', DATE_SUB(NOW(), INTERVAL 9 HOUR), 1, DATE_SUB(NOW(), INTERVAL 7 HOUR), '系统模拟发货完成', 'demo-biz-1005'),
    ('xfg03',           'DG200103', '2203001006', 100203, DATE_SUB(NOW(), INTERVAL 10 HOUR), DATE_ADD(NOW(), INTERVAL 2 HOUR), '9890003', 's01', 'c01', 88.00, 18.00, 70.00, 1, '3203001006', DATE_SUB(NOW(), INTERVAL 8 HOUR), 1, DATE_SUB(NOW(), INTERVAL 6 HOUR), '系统模拟发货完成', 'demo-biz-1006'),
    ('xfg04',           'DG200103', '2203001007', 100203, DATE_SUB(NOW(), INTERVAL 10 HOUR), DATE_ADD(NOW(), INTERVAL 2 HOUR), '9890003', 's01', 'c01', 88.00, 18.00, 70.00, 1, '3203001007', DATE_SUB(NOW(), INTERVAL 8 HOUR), 1, DATE_SUB(NOW(), INTERVAL 6 HOUR), '系统模拟发货完成', 'demo-biz-1007'),

    ('demo-user-10001', 'DG200104', '2203001008', 100204, DATE_SUB(NOW(), INTERVAL 1 HOUR), DATE_ADD(NOW(), INTERVAL 5 HOUR), '9890004', 's01', 'c01', 159.00, 30.00, 129.00, 0, '3203001008', NULL, 0, NULL, NULL, 'demo-biz-1008'),
    ('xfg05',           'DG200104', '2203001009', 100204, DATE_SUB(NOW(), INTERVAL 1 HOUR), DATE_ADD(NOW(), INTERVAL 5 HOUR), '9890004', 's01', 'c01', 159.00, 30.00, 129.00, 1, '3203001009', DATE_SUB(NOW(), INTERVAL 50 MINUTE), 0, NULL, NULL, 'demo-biz-1009'),

    ('xfg06',           'DG200105', '2203001010', 100205, DATE_SUB(NOW(), INTERVAL 3 HOUR), DATE_ADD(NOW(), INTERVAL 8 HOUR), '9890005', 's01', 'c01', 199.00, 50.00, 149.00, 1, '3203001010', DATE_SUB(NOW(), INTERVAL 170 MINUTE), 0, NULL, NULL, 'demo-biz-1010'),
    ('xfg07',           'DG200105', '2203001011', 100205, DATE_SUB(NOW(), INTERVAL 3 HOUR), DATE_ADD(NOW(), INTERVAL 8 HOUR), '9890005', 's01', 'c01', 199.00, 50.00, 149.00, 1, '3203001011', DATE_SUB(NOW(), INTERVAL 2 HOUR), 0, NULL, NULL, 'demo-biz-1011'),
    ('demo-user-10003', 'DG200105', '2203001012', 100205, DATE_SUB(NOW(), INTERVAL 3 HOUR), DATE_ADD(NOW(), INTERVAL 8 HOUR), '9890005', 's01', 'c01', 199.00, 50.00, 149.00, 0, '3203001012', NULL, 0, NULL, NULL, 'demo-biz-1012'),

    ('xfg08',           'DG200106', '2203001013', 100206, DATE_SUB(NOW(), INTERVAL 40 MINUTE), DATE_ADD(NOW(), INTERVAL 2 HOUR), '9890006', 's01', 'c01', 69.00, 10.00, 59.00, 1, '3203001013', DATE_SUB(NOW(), INTERVAL 30 MINUTE), 0, NULL, NULL, 'demo-biz-1013')
ON DUPLICATE KEY UPDATE
    `user_id` = VALUES(`user_id`),
    `team_id` = VALUES(`team_id`),
    `activity_id` = VALUES(`activity_id`),
    `start_time` = VALUES(`start_time`),
    `end_time` = VALUES(`end_time`),
    `goods_id` = VALUES(`goods_id`),
    `source` = VALUES(`source`),
    `channel` = VALUES(`channel`),
    `original_price` = VALUES(`original_price`),
    `deduction_price` = VALUES(`deduction_price`),
    `pay_price` = VALUES(`pay_price`),
    `status` = VALUES(`status`),
    `out_trade_no` = VALUES(`out_trade_no`),
    `out_trade_time` = VALUES(`out_trade_time`),
    `delivery_status` = VALUES(`delivery_status`),
    `delivery_time` = VALUES(`delivery_time`),
    `delivery_msg` = VALUES(`delivery_msg`),
    `biz_id` = VALUES(`biz_id`),
    `update_time` = NOW();

INSERT INTO `notify_task` (`activity_id`, `team_id`, `notify_url`, `notify_count`, `notify_status`, `parameter_json`)
VALUES
    (100202, 'DG200102', 'http://127.0.0.1:8080/api/v1/test/group_buy_notify', 1, 1, '{"teamId":"DG200102","outTradeNoList":["3203001003","3203001004"]}'),
    (100203, 'DG200103', 'http://127.0.0.1:8080/api/v1/test/group_buy_notify', 1, 1, '{"teamId":"DG200103","outTradeNoList":["3203001005","3203001006","3203001007"]}')
ON DUPLICATE KEY UPDATE
    `activity_id` = VALUES(`activity_id`),
    `notify_url` = VALUES(`notify_url`),
    `notify_count` = VALUES(`notify_count`),
    `notify_status` = VALUES(`notify_status`),
    `parameter_json` = VALUES(`parameter_json`),
    `update_time` = NOW();
