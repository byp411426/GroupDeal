-- ************************************************************
-- 更新日期字段到 2027 年
-- 生成时间: 2026-02-19
-- 说明: 将活动结束时间、拼团结束时间等字段从 2025/2026 年更新到 2027 年
-- ************************************************************

USE `group_buy_market`;

-- 更新 group_buy_activity 表的活动结束时间
UPDATE `group_buy_activity`
SET `end_time` = '2027-12-07 10:19:40'
WHERE `activity_id` = 100123 AND `end_time` = '2026-12-07 10:19:40';

-- 更新 group_buy_order 表的拼团结束时间
UPDATE `group_buy_order`
SET `valid_end_time` = DATE_ADD(`valid_end_time`, INTERVAL 1 YEAR)
WHERE `valid_end_time` < '2027-01-01 00:00:00';

-- 更新 group_buy_order_list 表的活动结束时间
UPDATE `group_buy_order_list`
SET `end_time` = '2027-12-07 10:19:40'
WHERE `activity_id` = 100123 AND `end_time` = '2026-12-07 10:19:40';

-- 更新 group_buy_order_list 表中其他结束时间字段
UPDATE `group_buy_order_list`
SET `end_time` = DATE_ADD(`end_time`, INTERVAL 1 YEAR)
WHERE `end_time` < '2027-01-01 00:00:00' AND `end_time` != '2027-12-07 10:19:40';

-- 查询验证更新结果
SELECT 'group_buy_activity 表更新结果:' as info;
SELECT activity_id, activity_name, start_time, end_time
FROM `group_buy_activity`
WHERE activity_id = 100123;

SELECT 'group_buy_order 表更新结果 (前5条):' as info;
SELECT team_id, activity_id, valid_start_time, valid_end_time, status
FROM `group_buy_order`
ORDER BY id
LIMIT 5;

SELECT 'group_buy_order_list 表更新结果 (前5条):' as info;
SELECT user_id, team_id, activity_id, start_time, end_time
FROM `group_buy_order_list`
ORDER BY id
LIMIT 5;