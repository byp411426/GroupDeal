-- 用正确的goods_id（来自sc_sku_activity表）插入队伍
DELETE FROM group_buy_order_list WHERE team_id LIKE 'MT_%';
DELETE FROM group_buy_order WHERE team_id LIKE 'MT_%';

-- 为每个goods_id插入2个队伍
-- 队伍1: target=3, lock=2, 还差1人, 成员xfg01+xfg02
-- 队伍2: target=3, lock=1, 还差2人, 成员xfg03

INSERT INTO group_buy_order (team_id, activity_id, source, channel, original_price, deduction_price, pay_price, target_count, complete_count, lock_count, status, valid_start_time, valid_end_time, notify_url)
SELECT CONCAT('MT1_', goods_id), 1001001, 's01', 'c01', 49.90, 5.00, 44.90, 3, 0, 2, 0, NOW(), DATE_ADD(NOW(), INTERVAL 24 HOUR), 'http://byp.nat100.top/api/v1/gbm/trade/settlement_market_pay_order'
FROM sc_sku_activity WHERE activity_id = 1001001;

INSERT INTO group_buy_order (team_id, activity_id, source, channel, original_price, deduction_price, pay_price, target_count, complete_count, lock_count, status, valid_start_time, valid_end_time, notify_url)
SELECT CONCAT('MT2_', goods_id), 1001001, 's01', 'c01', 49.90, 5.00, 44.90, 3, 0, 1, 0, NOW(), DATE_ADD(NOW(), INTERVAL 12 HOUR), 'http://byp.nat100.top/api/v1/gbm/trade/settlement_market_pay_order'
FROM sc_sku_activity WHERE activity_id = 1001001;

-- 队伍1的成员（xfg01, xfg02）
INSERT INTO group_buy_order_list (user_id, team_id, order_id, activity_id, start_time, end_time, goods_id, source, channel, original_price, deduction_price, pay_price, status, out_trade_no, biz_id)
SELECT 'xfg01', CONCAT('MT1_', goods_id), CONCAT('MO1_', goods_id), 1001001, NOW(), DATE_ADD(NOW(), INTERVAL 24 HOUR), goods_id, 's01', 'c01', 49.90, 5.00, 44.90, 1, CONCAT('OT1_', goods_id), ''
FROM sc_sku_activity WHERE activity_id = 1001001;

INSERT INTO group_buy_order_list (user_id, team_id, order_id, activity_id, start_time, end_time, goods_id, source, channel, original_price, deduction_price, pay_price, status, out_trade_no, biz_id)
SELECT 'xfg02', CONCAT('MT1_', goods_id), CONCAT('MO2_', goods_id), 1001001, NOW(), DATE_ADD(NOW(), INTERVAL 24 HOUR), goods_id, 's01', 'c01', 49.90, 5.00, 44.90, 1, CONCAT('OT2_', goods_id), ''
FROM sc_sku_activity WHERE activity_id = 1001001;

-- 队伍2的成员（xfg03）
INSERT INTO group_buy_order_list (user_id, team_id, order_id, activity_id, start_time, end_time, goods_id, source, channel, original_price, deduction_price, pay_price, status, out_trade_no, biz_id)
SELECT 'xfg03', CONCAT('MT2_', goods_id), CONCAT('MO3_', goods_id), 1001001, NOW(), DATE_ADD(NOW(), INTERVAL 12 HOUR), goods_id, 's01', 'c01', 49.90, 5.00, 44.90, 1, CONCAT('OT3_', goods_id), ''
FROM sc_sku_activity WHERE activity_id = 1001001;

SELECT COUNT(*) AS total_teams FROM group_buy_order WHERE team_id LIKE 'MT_%';
SELECT COUNT(*) AS total_orders FROM group_buy_order_list WHERE team_id LIKE 'MT_%';
