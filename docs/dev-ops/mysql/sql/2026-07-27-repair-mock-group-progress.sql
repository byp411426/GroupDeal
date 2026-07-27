-- 修复 2026-07-24 Mock 初始化脚本造成的拼团进度不一致：
-- 1. group_buy_order_list 已插入已付款 Mock 团员，但主表 complete_count 被写成 0；
-- 2. Mock 团的 notify_url 错误指向 GroupDeal 结算接口。
--
-- 本脚本可重复执行：
-- - complete_count 始终以 status=1 的参与明细为准，并限制在 target_count 内；
-- - notify_task 依赖 team_id 唯一键，使用 INSERT IGNORE 防止重复。

USE `group_buy_market`;

START TRANSACTION;

UPDATE `group_buy_order`
SET `notify_url` = 'http://127.0.0.1:8080/api/v1/groupbuy/notify',
    `update_time` = NOW()
WHERE `is_mock` = 1
  AND `notify_url` <> 'http://127.0.0.1:8080/api/v1/groupbuy/notify';

UPDATE `group_buy_order` g
JOIN (
    SELECT `team_id`, COUNT(*) AS `paid_count`
    FROM `group_buy_order_list`
    WHERE `status` = 1
    GROUP BY `team_id`
) paid ON paid.`team_id` = g.`team_id`
SET g.`complete_count` = LEAST(g.`target_count`, paid.`paid_count`),
    g.`update_time` = NOW()
WHERE g.`is_mock` = 1
  AND g.`status` = 0
  AND g.`complete_count` <> LEAST(g.`target_count`, paid.`paid_count`);

INSERT IGNORE INTO `notify_task`
    (`activity_id`, `team_id`, `notify_url`, `notify_count`, `notify_status`,
     `parameter_json`, `create_time`, `update_time`)
SELECT g.`activity_id`,
       g.`team_id`,
       g.`notify_url`,
       0,
       0,
       JSON_OBJECT(
           'teamId', g.`team_id`,
           'outTradeNoList', (
               SELECT JSON_ARRAYAGG(gol.`out_trade_no`)
               FROM `group_buy_order_list` gol
               WHERE gol.`team_id` = g.`team_id`
                 AND gol.`status` = 1
           )
       ),
       NOW(),
       NOW()
FROM `group_buy_order` g
WHERE g.`is_mock` = 1
  AND g.`status` = 0
  AND g.`complete_count` >= g.`target_count`;

UPDATE `group_buy_order`
SET `status` = 1,
    `update_time` = NOW()
WHERE `is_mock` = 1
  AND `status` = 0
  AND `complete_count` >= `target_count`;

COMMIT;

