-- ************************************************************
-- 生成结算测试数据
-- 说明: 为 team_id='35697265' 添加另外两个用户的订单，用于测试三人拼团结算
-- ************************************************************

USE `group_buy_market`;

-- 为 team_id='35697265' 添加 xfg02 的订单（如果不存在）
INSERT INTO `group_buy_order_list`
(`user_id`, `team_id`, `order_id`, `activity_id`, `start_time`, `end_time`, `goods_id`, `source`, `channel`, `original_price`, `deduction_price`, `status`, `out_trade_no`, `out_trade_time`, `biz_id`, `create_time`, `update_time`)
VALUES
('xfg02', '35697265', '888888888888', 100123, '2024-12-07 10:19:40', '2027-12-07 10:19:40', '9890001', 's01', 'c01', 100.00, 10.00, 0, '888888888888', NULL, '100123_xfg02_35697265', NOW(), NOW())
ON DUPLICATE KEY UPDATE `update_time` = NOW();

-- 为 team_id='35697265' 添加 xfg03 的订单（如果不存在）
INSERT INTO `group_buy_order_list`
(`user_id`, `team_id`, `order_id`, `activity_id`, `start_time`, `end_time`, `goods_id`, `source`, `channel`, `original_price`, `deduction_price`, `status`, `out_trade_no`, `out_trade_time`, `biz_id`, `create_time`, `update_time`)
VALUES
('xfg03', '35697265', '999999999999', 100123, '2024-12-07 10:19:40', '2027-12-07 10:19:40', '9890001', 's01', 'c01', 100.00, 10.00, 0, '999999999999', NULL, '100123_xfg03_35697265', NOW(), NOW())
ON DUPLICATE KEY UPDATE `update_time` = NOW();

-- 更新 group_buy_order 表，增加锁单数量
UPDATE `group_buy_order`
SET `lock_count` = 3
WHERE `team_id` = '35697265';

-- 查询验证
SELECT '验证 team_id=35697265 的订单列表:' as info;
SELECT user_id, team_id, order_id, out_trade_no, status, create_time
FROM `group_buy_order_list`
WHERE team_id = '35697265'
ORDER BY user_id;

SELECT '验证 team_id=35697265 的拼团状态:' as info;
SELECT team_id, activity_id, target_count, complete_count, lock_count, status
FROM `group_buy_order`
WHERE team_id = '35697265';
