USE `group_buy_market`;

INSERT INTO `user` (`user_id`, `password`, `nickname`, `status`)
VALUES ('lottery_tester', 'e10adc3949ba59abbe56e057f20f883e', '抽奖压测账号', 1)
ON DUPLICATE KEY UPDATE
    `password` = VALUES(`password`),
    `nickname` = VALUES(`nickname`),
    `status` = VALUES(`status`),
    `update_time` = NOW();

INSERT INTO `mk_point_account` (`user_id`, `total_earned_points`, `total_consume_points`, `available_points`, `frozen_points`, `status`)
VALUES ('lottery_tester', 500000, 0, 500000, 0, 1)
ON DUPLICATE KEY UPDATE
    `total_earned_points` = 500000,
    `total_consume_points` = 0,
    `available_points` = 500000,
    `frozen_points` = 0,
    `status` = 1,
    `update_time` = NOW();

INSERT INTO `mk_point_bill` (`biz_id`, `user_id`, `bill_type`, `change_points`, `before_available_points`, `after_available_points`, `remark`)
SELECT 'INIT_TEST_POINTS:lottery_tester:20260321', 'lottery_tester', 'CHECK_IN', 500000, 0, 500000, '初始化抽奖压测积分'
WHERE NOT EXISTS (
    SELECT 1 FROM `mk_point_bill` WHERE `biz_id` = 'INIT_TEST_POINTS:lottery_tester:20260321'
);
