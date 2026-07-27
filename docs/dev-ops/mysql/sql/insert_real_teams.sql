-- 批量插入真实拼团队伍到数据库
-- "还差X人" = target_count - lock_count，从数据库算

-- 1. 获取所有商品并插入队伍
-- 为每个商品插入2个队伍：一个还差1人，一个还差2人

-- 先清理旧的mock队伍（TEAM001-TEAM005已过期）
DELETE FROM group_buy_order_list WHERE team_id LIKE 'TEAM00_%';
DELETE FROM group_buy_order WHERE team_id LIKE 'TEAM00_%';

-- 用存储过程批量插入
DELIMITER $$
DROP PROCEDURE IF EXISTS insert_mock_teams$$
CREATE PROCEDURE insert_mock_teams()
BEGIN
  DECLARE done INT DEFAULT 0;
  DECLARE v_goods_id VARCHAR(16);
  DECLARE v_original_price DECIMAL(10,2);
  DECLARE v_group_price DECIMAL(10,2);
  DECLARE v_team_id_1 VARCHAR(32);
  DECLARE v_team_id_2 VARCHAR(32);
  DECLARE v_order_id_1 VARCHAR(32);
  DECLARE v_order_id_2 VARCHAR(32);
  DECLARE v_order_id_3 VARCHAR(32);
  DECLARE v_deduction DECIMAL(10,2);
  DECLARE cur CURSOR FOR
    SELECT sku_code, original_price, group_price
    FROM goods_sku
    WHERE status = 1
    LIMIT 20;
  DECLARE CONTINUE HANDLER FOR NOT FOUND SET done = 1;

  OPEN cur;
  read_loop: LOOP
    FETCH cur INTO v_goods_id, v_original_price, v_group_price;
    IF done THEN LEAVE read_loop; END IF;

    SET v_deduction = v_original_price - v_group_price;
    SET v_team_id_1 = CONCAT('MT1_', v_goods_id);
    SET v_team_id_2 = CONCAT('MT2_', v_goods_id);
    SET v_order_id_1 = CONCAT('MO1_', v_goods_id);
    SET v_order_id_2 = CONCAT('MO2_', v_goods_id);
    SET v_order_id_3 = CONCAT('MO3_', v_goods_id);

    -- 队伍1: target=3, lock=2, 还差1人
    INSERT IGNORE INTO group_buy_order
      (team_id, activity_id, source, channel, original_price, deduction_price, pay_price,
       target_count, complete_count, lock_count, status, valid_start_time, valid_end_time, notify_url)
    VALUES
      (v_team_id_1, 1001001, 's01', 'c01', v_original_price, v_deduction, v_group_price,
       3, 0, 2, 0, NOW(), DATE_ADD(NOW(), INTERVAL 24 HOUR), 'http://byp.nat100.top/api/v1/gbm/trade/settlement_market_pay_order');

    -- 队伍1的两个成员（xfg01, xfg02）
    INSERT IGNORE INTO group_buy_order_list
      (user_id, team_id, order_id, activity_id, start_time, end_time, goods_id, source, channel,
       original_price, deduction_price, pay_price, status, out_trade_no, biz_id)
    VALUES
      ('xfg01', v_team_id_1, v_order_id_1, 1001001, NOW(), DATE_ADD(NOW(), INTERVAL 24 HOUR),
       v_goods_id, 's01', 'c01', v_original_price, v_deduction, v_group_price, 1, CONCAT('OT1_', v_goods_id), ''),
      ('xfg02', v_team_id_1, v_order_id_2, 1001001, NOW(), DATE_ADD(NOW(), INTERVAL 24 HOUR),
       v_goods_id, 's01', 'c01', v_original_price, v_deduction, v_group_price, 1, CONCAT('OT2_', v_goods_id), '');

    -- 队伍2: target=3, lock=1, 还差2人
    INSERT IGNORE INTO group_buy_order
      (team_id, activity_id, source, channel, original_price, deduction_price, pay_price,
       target_count, complete_count, lock_count, status, valid_start_time, valid_end_time, notify_url)
    VALUES
      (v_team_id_2, 1001001, 's01', 'c01', v_original_price, v_deduction, v_group_price,
       3, 0, 1, 0, NOW(), DATE_ADD(NOW(), INTERVAL 12 HOUR), 'http://byp.nat100.top/api/v1/gbm/trade/settlement_market_pay_order');

    -- 队伍2的一个成员（xfg03）
    INSERT IGNORE INTO group_buy_order_list
      (user_id, team_id, order_id, activity_id, start_time, end_time, goods_id, source, channel,
       original_price, deduction_price, pay_price, status, out_trade_no, biz_id)
    VALUES
      ('xfg03', v_team_id_2, v_order_id_3, 1001001, NOW(), DATE_ADD(NOW(), INTERVAL 12 HOUR),
       v_goods_id, 's01', 'c01', v_original_price, v_deduction, v_group_price, 1, CONCAT('OT3_', v_goods_id), '');

  END LOOP;
  CLOSE cur;
END$$
DELIMITER ;

CALL insert_mock_teams();
DROP PROCEDURE IF EXISTS insert_mock_teams;

-- 验证结果
SELECT COUNT(*) AS total_teams FROM group_buy_order WHERE team_id LIKE 'MT_%';
SELECT COUNT(*) AS total_orders FROM group_buy_order_list WHERE team_id LIKE 'MT_%';
