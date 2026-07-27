-- ************************************************************
-- Mock 拼团数据定时刷新 - 建表 + 初始数据
-- 生成时间: 2026-07-24
-- 说明: 为 group_buy_order / group_buy_order_list 增加 is_mock 字段，
--       插入初始 mock 拼团数据（进行中 + 已完成），配合 MockDataRefreshJob
--       每 24 小时刷新进行中 mock 数据的过期时间，防止被 TeamExpireJob 回收。
-- ************************************************************

USE `group_buy_market`;

-- 1. 增加 is_mock 字段
-- ------------------------------------------------------------
ALTER TABLE `group_buy_order`
    ADD COLUMN `is_mock` tinyint(1) NOT NULL DEFAULT 0 COMMENT '是否mock数据（0否、1是）';

ALTER TABLE `group_buy_order_list`
    ADD COLUMN `is_mock` tinyint(1) NOT NULL DEFAULT 0 COMMENT '是否mock数据（0否、1是）';

-- 2. 清理旧 mock 数据（MT_ 前缀的历史数据）
-- ------------------------------------------------------------
DELETE FROM `group_buy_order_list` WHERE team_id LIKE 'MT%';
DELETE FROM `group_buy_order` WHERE team_id LIKE 'MT%';
DELETE FROM `group_buy_order_list` WHERE team_id LIKE 'MK%';
DELETE FROM `group_buy_order` WHERE team_id LIKE 'MK%';

-- 3. 插入 mock 拼团数据（存储过程）
--    每个商品创建 2 个 mock 团：
--      - 进行中团 (status=0, lock=2, target=3, 25小时后过期)
--      - 已完成团 (status=1, complete=3, lock=3, 已结束)
--    覆盖全部上架商品。
-- ------------------------------------------------------------
DELIMITER $$

DROP PROCEDURE IF EXISTS insert_mock_groupbuy_data$$
CREATE PROCEDURE insert_mock_groupbuy_data()
BEGIN
  DECLARE v_done INT DEFAULT 0;
  DECLARE v_goods_id VARCHAR(16);
  DECLARE v_activity_id BIGINT;
  DECLARE v_original_price DECIMAL(10,2);
  DECLARE v_group_price DECIMAL(10,2);
  DECLARE v_deduction DECIMAL(10,2);
  DECLARE v_target INT;
  DECLARE v_idx INT DEFAULT 0;

  DECLARE v_team_ip VARCHAR(20);  -- 进行中团 team_id
  DECLARE v_team_cp VARCHAR(20);  -- 已完成团 team_id
  DECLARE v_oid_1 VARCHAR(20);
  DECLARE v_oid_2 VARCHAR(20);
  DECLARE v_oid_3 VARCHAR(20);
  DECLARE v_oid_4 VARCHAR(20);
  DECLARE v_oid_5 VARCHAR(20);
  DECLARE v_otn_1 VARCHAR(12);
  DECLARE v_otn_2 VARCHAR(12);
  DECLARE v_otn_3 VARCHAR(12);
  DECLARE v_otn_4 VARCHAR(12);
  DECLARE v_otn_5 VARCHAR(12);

  DECLARE cur CURSOR FOR
    SELECT sca.goods_id, sca.activity_id, gsk.original_price, gsk.group_price
    FROM sc_sku_activity sca
    JOIN goods_sku gsk ON sca.goods_id = gsk.sku_code
    JOIN group_buy_activity gba ON sca.activity_id = gba.activity_id
    WHERE sca.source = 's01' AND sca.channel = 'c01'
      AND gsk.status = 1 AND gba.status = 1;

  DECLARE CONTINUE HANDLER FOR NOT FOUND SET v_done = 1;

  OPEN cur;
  read_loop: LOOP
    FETCH cur INTO v_goods_id, v_activity_id, v_original_price, v_group_price;
    SET v_target = 3;  -- mock 团统一 target=3
    IF v_done THEN LEAVE read_loop; END IF;

    SET v_idx = v_idx + 1;
    SET v_deduction = v_original_price - v_group_price;

    -- team_id / order_id / out_trade_no 编码
    SET v_team_ip = CONCAT('MKIP', LPAD(v_idx, 3, '0'));  -- MKIP001
    SET v_team_cp = CONCAT('MKCP', LPAD(v_idx, 3, '0'));  -- MKCP001
    SET v_oid_1  = CONCAT('MKO1', LPAD(v_idx, 3, '0'));   -- MKO1001
    SET v_oid_2  = CONCAT('MKO2', LPAD(v_idx, 3, '0'));
    SET v_oid_3  = CONCAT('MKO3', LPAD(v_idx, 3, '0'));
    SET v_oid_4  = CONCAT('MKO4', LPAD(v_idx, 3, '0'));
    SET v_oid_5  = CONCAT('MKO5', LPAD(v_idx, 3, '0'));
    SET v_otn_1  = CONCAT('MKT1', LPAD(v_idx, 3, '0'));   -- MKT1001
    SET v_otn_2  = CONCAT('MKT2', LPAD(v_idx, 3, '0'));
    SET v_otn_3  = CONCAT('MKT3', LPAD(v_idx, 3, '0'));
    SET v_otn_4  = CONCAT('MKT4', LPAD(v_idx, 3, '0'));
    SET v_otn_5  = CONCAT('MKT5', LPAD(v_idx, 3, '0'));

    -- ========== 进行中团 (status=0) ==========
    INSERT IGNORE INTO `group_buy_order`
      (team_id, activity_id, source, channel, original_price, deduction_price, pay_price,
       target_count, complete_count, lock_count, status,
       valid_start_time, valid_end_time, notify_url, is_mock)
    VALUES
      (v_team_ip, v_activity_id, 's01', 'c01', v_original_price, v_deduction, v_group_price,
       v_target, v_target - 1, v_target - 1, 0,
       NOW(), DATE_ADD(NOW(), INTERVAL 25 HOUR),
       'http://127.0.0.1:8080/api/v1/groupbuy/notify', 1);

    -- 进行中团 - 2 个已支付用户
    INSERT IGNORE INTO `group_buy_order_list`
      (user_id, team_id, order_id, activity_id, start_time, end_time,
       goods_id, source, channel, original_price, deduction_price, pay_price,
       status, out_trade_no, out_trade_time, biz_id, is_mock)
    VALUES
      ('xfg01', v_team_ip, v_oid_1, v_activity_id, NOW(), DATE_ADD(NOW(), INTERVAL 25 HOUR),
       v_goods_id, 's01', 'c01', v_original_price, v_deduction, v_group_price,
       1, v_otn_1, NOW(), CONCAT('MOCK:', v_team_ip, ':xfg01'), 1),
      ('xfg02', v_team_ip, v_oid_2, v_activity_id, NOW(), DATE_ADD(NOW(), INTERVAL 25 HOUR),
       v_goods_id, 's01', 'c01', v_original_price, v_deduction, v_group_price,
       1, v_otn_2, NOW(), CONCAT('MOCK:', v_team_ip, ':xfg02'), 1);

    -- ========== 已完成团 (status=1) ==========
    INSERT IGNORE INTO `group_buy_order`
      (team_id, activity_id, source, channel, original_price, deduction_price, pay_price,
       target_count, complete_count, lock_count, status,
       valid_start_time, valid_end_time, notify_url, is_mock)
    VALUES
      (v_team_cp, v_activity_id, 's01', 'c01', v_original_price, v_deduction, v_group_price,
       v_target, v_target, v_target, 1,
       DATE_SUB(NOW(), INTERVAL 3 HOUR), DATE_SUB(NOW(), INTERVAL 1 HOUR),
       'http://127.0.0.1:8080/api/v1/groupbuy/notify', 1);

    -- 已完成团 - 3 个已支付用户 (xfg03, xfg04, xfg05)
    INSERT IGNORE INTO `group_buy_order_list`
      (user_id, team_id, order_id, activity_id, start_time, end_time,
       goods_id, source, channel, original_price, deduction_price, pay_price,
       status, out_trade_no, out_trade_time, biz_id, is_mock)
    VALUES
      ('xfg03', v_team_cp, v_oid_3, v_activity_id,
       DATE_SUB(NOW(), INTERVAL 3 HOUR), DATE_SUB(NOW(), INTERVAL 1 HOUR),
       v_goods_id, 's01', 'c01', v_original_price, v_deduction, v_group_price,
       1, v_otn_3, DATE_SUB(NOW(), INTERVAL 1 HOUR), CONCAT('MOCK:', v_team_cp, ':xfg03'), 1),
      ('xfg04', v_team_cp, v_oid_4, v_activity_id,
       DATE_SUB(NOW(), INTERVAL 3 HOUR), DATE_SUB(NOW(), INTERVAL 1 HOUR),
       v_goods_id, 's01', 'c01', v_original_price, v_deduction, v_group_price,
       1, v_otn_4, DATE_SUB(NOW(), INTERVAL 1 HOUR), CONCAT('MOCK:', v_team_cp, ':xfg04'), 1),
      ('xfg05', v_team_cp, v_oid_5, v_activity_id,
       DATE_SUB(NOW(), INTERVAL 3 HOUR), DATE_SUB(NOW(), INTERVAL 1 HOUR),
       v_goods_id, 's01', 'c01', v_original_price, v_deduction, v_group_price,
       1, v_otn_5, DATE_SUB(NOW(), INTERVAL 1 HOUR), CONCAT('MOCK:', v_team_cp, ':xfg05'), 1);

  END LOOP;
  CLOSE cur;
END$$

DELIMITER ;

CALL insert_mock_groupbuy_data();
DROP PROCEDURE IF EXISTS insert_mock_groupbuy_data;

-- 4. 验证结果
-- ------------------------------------------------------------
SELECT '=== Mock 拼团数据统计 ===' AS info;
SELECT '进行中团 (status=0)' AS type, COUNT(*) AS cnt FROM group_buy_order WHERE is_mock = 1 AND status = 0
UNION ALL
SELECT '已完成团 (status=1)' AS type, COUNT(*) FROM group_buy_order WHERE is_mock = 1 AND status = 1
UNION ALL
SELECT 'Mock 订单明细总数' AS type, COUNT(*) FROM group_buy_order_list WHERE is_mock = 1;

SELECT '=== Mock 进行中团 Top 10 ===' AS info;
SELECT team_id, activity_id, target_count, lock_count, status, valid_end_time
FROM group_buy_order WHERE is_mock = 1 AND status = 0 ORDER BY team_id LIMIT 10;
