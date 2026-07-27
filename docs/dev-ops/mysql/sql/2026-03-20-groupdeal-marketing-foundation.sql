CREATE TABLE IF NOT EXISTS mk_point_account (
    id BIGINT NOT NULL AUTO_INCREMENT COMMENT '自增ID',
    user_id VARCHAR(64) NOT NULL COMMENT '用户ID',
    total_earned_points INT NOT NULL DEFAULT 0 COMMENT '累计获得积分',
    total_consume_points INT NOT NULL DEFAULT 0 COMMENT '累计消耗积分',
    available_points INT NOT NULL DEFAULT 0 COMMENT '可用积分',
    frozen_points INT NOT NULL DEFAULT 0 COMMENT '冻结积分',
    status TINYINT NOT NULL DEFAULT 1 COMMENT '状态；0禁用、1启用',
    create_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    update_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    PRIMARY KEY (id),
    UNIQUE KEY uk_user_id (user_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='营销积分账户';

CREATE TABLE IF NOT EXISTS mk_point_bill (
    id BIGINT NOT NULL AUTO_INCREMENT COMMENT '自增ID',
    biz_id VARCHAR(128) NOT NULL COMMENT '幂等业务ID',
    user_id VARCHAR(64) NOT NULL COMMENT '用户ID',
    bill_type VARCHAR(32) NOT NULL COMMENT '流水类型',
    change_points INT NOT NULL COMMENT '变动积分，正数增加，负数减少',
    before_available_points INT NOT NULL DEFAULT 0 COMMENT '变更前可用积分',
    after_available_points INT NOT NULL DEFAULT 0 COMMENT '变更后可用积分',
    remark VARCHAR(255) DEFAULT NULL COMMENT '备注',
    create_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    PRIMARY KEY (id),
    UNIQUE KEY uk_biz_id (biz_id),
    KEY idx_user_type (user_id, bill_type)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='营销积分流水';

CREATE TABLE IF NOT EXISTS mk_coupon_template (
    id BIGINT NOT NULL AUTO_INCREMENT COMMENT '自增ID',
    template_code VARCHAR(64) NOT NULL COMMENT '模板编码',
    coupon_name VARCHAR(128) NOT NULL COMMENT '券名称',
    coupon_type VARCHAR(32) NOT NULL COMMENT '券类型',
    discount_rate DECIMAL(6,4) DEFAULT NULL COMMENT '折扣比例，例如0.9500',
    threshold_amount DECIMAL(10,2) NOT NULL DEFAULT 0.00 COMMENT '满减门槛金额',
    reduce_amount DECIMAL(10,2) DEFAULT NULL COMMENT '立减或满减金额',
    min_pay_amount DECIMAL(10,2) NOT NULL DEFAULT 0.01 COMMENT '最低实付金额',
    goods_amount_max DECIMAL(10,2) DEFAULT NULL COMMENT '商品金额上限，例如100元内可用',
    applicable_goods_ids VARCHAR(512) DEFAULT NULL COMMENT '适用商品ID列表，逗号分隔',
    tag_id VARCHAR(64) DEFAULT NULL COMMENT '适用用户标签ID',
    source_scope VARCHAR(32) DEFAULT NULL COMMENT '来源范围',
    channel_scope VARCHAR(32) DEFAULT NULL COMMENT '渠道范围',
    stock_total INT NOT NULL DEFAULT -1 COMMENT '总库存，-1表示不限量',
    issued_count INT NOT NULL DEFAULT 0 COMMENT '已发放数量',
    valid_type VARCHAR(16) NOT NULL DEFAULT 'DAYS' COMMENT '有效期类型；DAYS/FIXED',
    valid_days INT DEFAULT 15 COMMENT '领取后有效天数',
    valid_start_time DATETIME DEFAULT NULL COMMENT '固定生效开始时间',
    valid_end_time DATETIME DEFAULT NULL COMMENT '固定生效结束时间',
    status TINYINT NOT NULL DEFAULT 1 COMMENT '状态；0禁用、1启用',
    sort_order INT NOT NULL DEFAULT 0 COMMENT '排序值',
    create_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    update_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    PRIMARY KEY (id),
    UNIQUE KEY uk_template_code (template_code)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='优惠券模板';

CREATE TABLE IF NOT EXISTS mk_user_coupon (
    id BIGINT NOT NULL AUTO_INCREMENT COMMENT '自增ID',
    coupon_id VARCHAR(64) NOT NULL COMMENT '用户券ID',
    user_id VARCHAR(64) NOT NULL COMMENT '用户ID',
    template_id BIGINT NOT NULL COMMENT '模板ID',
    status VARCHAR(16) NOT NULL DEFAULT 'AVAILABLE' COMMENT '状态；AVAILABLE/LOCKED/USED/EXPIRED',
    lock_order_id VARCHAR(64) DEFAULT NULL COMMENT '锁定订单ID',
    used_order_id VARCHAR(64) DEFAULT NULL COMMENT '核销订单ID',
    grant_source VARCHAR(32) NOT NULL COMMENT '发放来源',
    grant_biz_id VARCHAR(128) NOT NULL COMMENT '发放业务幂等ID',
    valid_start_time DATETIME NOT NULL COMMENT '有效开始时间',
    valid_end_time DATETIME NOT NULL COMMENT '有效结束时间',
    use_time DATETIME DEFAULT NULL COMMENT '使用时间',
    create_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    update_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    PRIMARY KEY (id),
    UNIQUE KEY uk_coupon_id (coupon_id),
    UNIQUE KEY uk_grant_biz_id (grant_biz_id),
    KEY idx_user_status (user_id, status)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='用户优惠券';

CREATE TABLE IF NOT EXISTS mk_lottery_activity (
    id BIGINT NOT NULL AUTO_INCREMENT COMMENT '自增ID',
    activity_name VARCHAR(128) NOT NULL COMMENT '抽奖活动名称',
    draw_cost_points INT NOT NULL DEFAULT 20 COMMENT '单次抽奖消耗积分',
    status TINYINT NOT NULL DEFAULT 1 COMMENT '状态；0禁用、1启用',
    start_time DATETIME NOT NULL COMMENT '开始时间',
    end_time DATETIME NOT NULL COMMENT '结束时间',
    remark VARCHAR(255) DEFAULT NULL COMMENT '备注',
    create_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    update_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    PRIMARY KEY (id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='积分抽奖活动';

CREATE TABLE IF NOT EXISTS mk_lottery_award (
    id BIGINT NOT NULL AUTO_INCREMENT COMMENT '自增ID',
    activity_id BIGINT NOT NULL COMMENT '活动ID',
    award_name VARCHAR(128) NOT NULL COMMENT '奖品名称',
    award_desc VARCHAR(255) DEFAULT NULL COMMENT '奖品描述',
    award_type VARCHAR(16) NOT NULL COMMENT '奖品类型；POINT/COUPON',
    award_value INT DEFAULT NULL COMMENT '积分值',
    coupon_template_id BIGINT DEFAULT NULL COMMENT '优惠券模板ID',
    probability_weight INT NOT NULL DEFAULT 0 COMMENT '概率权重',
    stock_total INT NOT NULL DEFAULT -1 COMMENT '总库存，-1表示不限量',
    stock_used INT NOT NULL DEFAULT 0 COMMENT '已使用库存',
    fallback_award_id BIGINT DEFAULT NULL COMMENT '兜底奖品ID',
    tag_id VARCHAR(64) DEFAULT NULL COMMENT '适用用户标签ID',
    status TINYINT NOT NULL DEFAULT 1 COMMENT '状态；0禁用、1启用',
    sort_order INT NOT NULL DEFAULT 0 COMMENT '排序值',
    create_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    update_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    PRIMARY KEY (id),
    UNIQUE KEY uk_activity_award (activity_id, award_name)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='抽奖奖品池';

CREATE TABLE IF NOT EXISTS mk_lottery_draw_order (
    id BIGINT NOT NULL AUTO_INCREMENT COMMENT '自增ID',
    draw_order_id VARCHAR(64) NOT NULL COMMENT '抽奖单号',
    activity_id BIGINT NOT NULL COMMENT '活动ID',
    user_id VARCHAR(64) NOT NULL COMMENT '用户ID',
    source VARCHAR(32) DEFAULT NULL COMMENT '来源',
    channel VARCHAR(32) DEFAULT NULL COMMENT '渠道',
    cost_points INT NOT NULL DEFAULT 0 COMMENT '消耗积分',
    draw_count INT NOT NULL DEFAULT 0 COMMENT '抽奖累计次数快照',
    award_id BIGINT DEFAULT NULL COMMENT '命中主奖品ID',
    award_desc VARCHAR(255) DEFAULT NULL COMMENT '命中主奖品描述',
    granted_points INT NOT NULL DEFAULT 0 COMMENT '主奖品赠送积分',
    granted_coupon_id VARCHAR(64) DEFAULT NULL COMMENT '主奖品发放券ID',
    status VARCHAR(16) NOT NULL DEFAULT 'INIT' COMMENT '状态；INIT/SUCCESS/FAIL',
    create_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    update_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    PRIMARY KEY (id),
    UNIQUE KEY uk_draw_order_id (draw_order_id),
    KEY idx_user_activity (user_id, activity_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='抽奖订单';

CREATE TABLE IF NOT EXISTS mk_lottery_user_progress (
    id BIGINT NOT NULL AUTO_INCREMENT COMMENT '自增ID',
    activity_id BIGINT NOT NULL COMMENT '活动ID',
    user_id VARCHAR(64) NOT NULL COMMENT '用户ID',
    total_draw_count INT NOT NULL DEFAULT 0 COMMENT '累计抽奖次数',
    total_cost_points INT NOT NULL DEFAULT 0 COMMENT '累计消耗积分',
    last_draw_time DATETIME DEFAULT NULL COMMENT '最近抽奖时间',
    create_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    update_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    PRIMARY KEY (id),
    UNIQUE KEY uk_activity_user (activity_id, user_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='用户抽奖进度';

CREATE TABLE IF NOT EXISTS mk_lottery_milestone (
    id BIGINT NOT NULL AUTO_INCREMENT COMMENT '自增ID',
    activity_id BIGINT NOT NULL COMMENT '活动ID',
    milestone_count INT NOT NULL COMMENT '累计抽奖次数门槛',
    reward_type VARCHAR(16) NOT NULL DEFAULT 'COUPON' COMMENT '奖励类型；POINT/COUPON',
    coupon_template_id BIGINT DEFAULT NULL COMMENT '券模板ID',
    point_value INT DEFAULT NULL COMMENT '积分值',
    reward_desc VARCHAR(255) DEFAULT NULL COMMENT '奖励描述',
    status TINYINT NOT NULL DEFAULT 1 COMMENT '状态；0禁用、1启用',
    sort_order INT NOT NULL DEFAULT 0 COMMENT '排序值',
    create_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    update_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    PRIMARY KEY (id),
    UNIQUE KEY uk_activity_milestone (activity_id, milestone_count)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='抽奖里程碑奖励';

CREATE TABLE IF NOT EXISTS mk_lottery_user_milestone (
    id BIGINT NOT NULL AUTO_INCREMENT COMMENT '自增ID',
    activity_id BIGINT NOT NULL COMMENT '活动ID',
    milestone_id BIGINT NOT NULL COMMENT '里程碑ID',
    user_id VARCHAR(64) NOT NULL COMMENT '用户ID',
    draw_order_id VARCHAR(64) NOT NULL COMMENT '抽奖单号',
    reward_desc VARCHAR(255) DEFAULT NULL COMMENT '奖励描述',
    granted_coupon_id VARCHAR(64) DEFAULT NULL COMMENT '发放券ID',
    granted_points INT NOT NULL DEFAULT 0 COMMENT '发放积分',
    create_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    PRIMARY KEY (id),
    UNIQUE KEY uk_user_milestone (activity_id, milestone_id, user_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='用户里程碑领取记录';

CREATE TABLE IF NOT EXISTS mk_user_blacklist (
    id BIGINT NOT NULL AUTO_INCREMENT COMMENT '自增ID',
    user_id VARCHAR(64) NOT NULL COMMENT '用户ID',
    block_type VARCHAR(32) NOT NULL COMMENT '拦截类型；ALL/LOTTERY/COUPON',
    block_reason VARCHAR(255) DEFAULT NULL COMMENT '拦截原因',
    status TINYINT NOT NULL DEFAULT 1 COMMENT '状态；0禁用、1启用',
    create_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    update_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    PRIMARY KEY (id),
    UNIQUE KEY uk_user_block (user_id, block_type)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='用户营销黑名单';

INSERT INTO mk_lottery_activity (id, activity_name, draw_cost_points, status, start_time, end_time, remark)
SELECT 1, '鲸选书城积分大转盘', 20, 1, '2026-03-20 00:00:00', '2027-12-31 23:59:59', '登录送20积分，每次抽奖消耗20积分'
WHERE NOT EXISTS (SELECT 1 FROM mk_lottery_activity WHERE id = 1);

UPDATE mk_lottery_activity
SET activity_name = '鲸选书城积分大转盘',
    draw_cost_points = 20,
    status = 1,
    start_time = '2026-03-20 00:00:00',
    end_time = '2027-12-31 23:59:59',
    remark = '登录送20积分，每次抽奖消耗20积分'
WHERE id = 1;

INSERT INTO mk_coupon_template (template_code, coupon_name, coupon_type, discount_rate, threshold_amount, reduce_amount, min_pay_amount, goods_amount_max, stock_total, issued_count, valid_type, valid_days, status, sort_order)
VALUES
('CPN_95_OFF', '95折通用券', 'PERCENTAGE', 0.9500, 0.00, NULL, 0.01, NULL, -1, 0, 'DAYS', 15, 1, 10),
('CPN_FULL_50_MINUS_5', '满50减5元券', 'FULL_REDUCTION', NULL, 50.00, 5.00, 0.01, NULL, -1, 0, 'DAYS', 15, 1, 20),
('CPN_DIRECT_MINUS_5', '立减5元券', 'DIRECT_REDUCTION', NULL, 0.00, 5.00, 0.01, NULL, -1, 0, 'DAYS', 15, 1, 30),
('CPN_FREE_UNDER_100', '100元内免单券', 'FREE_ORDER', NULL, 0.00, NULL, 0.01, 100.00, -1, 0, 'DAYS', 7, 1, 40),
('CPN_FULL_100_MINUS_10', '满100减10元券', 'FULL_REDUCTION', NULL, 100.00, 10.00, 0.01, NULL, -1, 0, 'DAYS', 15, 1, 50),
('CPN_ALL_80_OFF', '全场8折券', 'PERCENTAGE', 0.8000, 0.00, NULL, 0.01, NULL, -1, 0, 'DAYS', 15, 1, 60),
('CPN_DIRECT_MINUS_20', '立减20元券', 'DIRECT_REDUCTION', NULL, 0.00, 20.00, 0.01, NULL, -1, 0, 'DAYS', 15, 1, 70),
('CPN_HALF_UNDER_100', '100元内5折券', 'PERCENTAGE', 0.5000, 0.00, NULL, 0.01, 100.00, -1, 0, 'DAYS', 10, 1, 80)
ON DUPLICATE KEY UPDATE
coupon_name = VALUES(coupon_name),
coupon_type = VALUES(coupon_type),
discount_rate = VALUES(discount_rate),
threshold_amount = VALUES(threshold_amount),
reduce_amount = VALUES(reduce_amount),
min_pay_amount = VALUES(min_pay_amount),
goods_amount_max = VALUES(goods_amount_max),
valid_type = VALUES(valid_type),
valid_days = VALUES(valid_days),
status = VALUES(status),
sort_order = VALUES(sort_order);

INSERT INTO mk_lottery_award (activity_id, award_name, award_desc, award_type, award_value, coupon_template_id, probability_weight, stock_total, stock_used, status, sort_order)
SELECT 1, '10积分', '命中后返还10积分，可继续攒积分抽奖', 'POINT', 10, NULL, 7000, -1, 0, 1, 10
WHERE NOT EXISTS (SELECT 1 FROM mk_lottery_award WHERE activity_id = 1 AND award_name = '10积分');

INSERT INTO mk_lottery_award (activity_id, award_name, award_desc, award_type, award_value, coupon_template_id, probability_weight, stock_total, stock_used, status, sort_order)
SELECT 1, '95折券', '适用于大多数商品的95折券', 'COUPON', NULL, id, 1200, -1, 0, 1, 20
FROM mk_coupon_template
WHERE template_code = 'CPN_95_OFF'
  AND NOT EXISTS (SELECT 1 FROM mk_lottery_award WHERE activity_id = 1 AND award_name = '95折券');

INSERT INTO mk_lottery_award (activity_id, award_name, award_desc, award_type, award_value, coupon_template_id, probability_weight, stock_total, stock_used, status, sort_order)
SELECT 1, '满50减5元券', '适合低客单商品凑单使用', 'COUPON', NULL, id, 1000, -1, 0, 1, 30
FROM mk_coupon_template
WHERE template_code = 'CPN_FULL_50_MINUS_5'
  AND NOT EXISTS (SELECT 1 FROM mk_lottery_award WHERE activity_id = 1 AND award_name = '满50减5元券');

INSERT INTO mk_lottery_award (activity_id, award_name, award_desc, award_type, award_value, coupon_template_id, probability_weight, stock_total, stock_used, status, sort_order)
SELECT 1, '立减5元券', '下单即可抵扣，最低支付0.01元', 'COUPON', NULL, id, 700, -1, 0, 1, 40
FROM mk_coupon_template
WHERE template_code = 'CPN_DIRECT_MINUS_5'
  AND NOT EXISTS (SELECT 1 FROM mk_lottery_award WHERE activity_id = 1 AND award_name = '立减5元券');

INSERT INTO mk_lottery_award (activity_id, award_name, award_desc, award_type, award_value, coupon_template_id, probability_weight, stock_total, stock_used, status, sort_order)
SELECT 1, '100元内免单券', '稀缺奖励，适用于100元以内商品', 'COUPON', NULL, id, 100, 10, 0, 1, 50
FROM mk_coupon_template
WHERE template_code = 'CPN_FREE_UNDER_100'
  AND NOT EXISTS (SELECT 1 FROM mk_lottery_award WHERE activity_id = 1 AND award_name = '100元内免单券');

UPDATE mk_lottery_award
SET award_desc = '命中后返还10积分，可继续攒积分抽奖', award_type = 'POINT', award_value = 10, coupon_template_id = NULL, probability_weight = 7000, stock_total = -1, status = 1, sort_order = 10
WHERE activity_id = 1 AND award_name = '10积分';

UPDATE mk_lottery_award a
JOIN mk_coupon_template t ON t.template_code = 'CPN_95_OFF'
SET a.award_desc = '适用于大多数商品的95折券', a.award_type = 'COUPON', a.award_value = NULL, a.coupon_template_id = t.id, a.probability_weight = 1200, a.stock_total = -1, a.status = 1, a.sort_order = 20
WHERE a.activity_id = 1 AND a.award_name = '95折券';

UPDATE mk_lottery_award a
JOIN mk_coupon_template t ON t.template_code = 'CPN_FULL_50_MINUS_5'
SET a.award_desc = '适合低客单商品凑单使用', a.award_type = 'COUPON', a.award_value = NULL, a.coupon_template_id = t.id, a.probability_weight = 1000, a.stock_total = -1, a.status = 1, a.sort_order = 30
WHERE a.activity_id = 1 AND a.award_name = '满50减5元券';

UPDATE mk_lottery_award a
JOIN mk_coupon_template t ON t.template_code = 'CPN_DIRECT_MINUS_5'
SET a.award_desc = '下单即可抵扣，最低支付0.01元', a.award_type = 'COUPON', a.award_value = NULL, a.coupon_template_id = t.id, a.probability_weight = 700, a.stock_total = -1, a.status = 1, a.sort_order = 40
WHERE a.activity_id = 1 AND a.award_name = '立减5元券';

UPDATE mk_lottery_award a
JOIN mk_coupon_template t ON t.template_code = 'CPN_FREE_UNDER_100'
SET a.award_desc = '稀缺奖励，适用于100元以内商品', a.award_type = 'COUPON', a.award_value = NULL, a.coupon_template_id = t.id, a.probability_weight = 100, a.stock_total = 10, a.status = 1, a.sort_order = 50
WHERE a.activity_id = 1 AND a.award_name = '100元内免单券';

INSERT INTO mk_lottery_milestone (activity_id, milestone_count, reward_type, coupon_template_id, point_value, reward_desc, status, sort_order)
SELECT 1, 5, 'COUPON', id, NULL, '累计抽奖5次，赠送满50减5元券', 1, 10
FROM mk_coupon_template
WHERE template_code = 'CPN_FULL_50_MINUS_5'
  AND NOT EXISTS (SELECT 1 FROM mk_lottery_milestone WHERE activity_id = 1 AND milestone_count = 5);

INSERT INTO mk_lottery_milestone (activity_id, milestone_count, reward_type, coupon_template_id, point_value, reward_desc, status, sort_order)
SELECT 1, 10, 'COUPON', id, NULL, '累计抽奖10次，赠送满100减10元券', 1, 20
FROM mk_coupon_template
WHERE template_code = 'CPN_FULL_100_MINUS_10'
  AND NOT EXISTS (SELECT 1 FROM mk_lottery_milestone WHERE activity_id = 1 AND milestone_count = 10);

INSERT INTO mk_lottery_milestone (activity_id, milestone_count, reward_type, coupon_template_id, point_value, reward_desc, status, sort_order)
SELECT 1, 20, 'COUPON', id, NULL, '累计抽奖20次，赠送全场8折券', 1, 30
FROM mk_coupon_template
WHERE template_code = 'CPN_ALL_80_OFF'
  AND NOT EXISTS (SELECT 1 FROM mk_lottery_milestone WHERE activity_id = 1 AND milestone_count = 20);

INSERT INTO mk_lottery_milestone (activity_id, milestone_count, reward_type, coupon_template_id, point_value, reward_desc, status, sort_order)
SELECT 1, 30, 'COUPON', id, NULL, '累计抽奖30次，赠送立减20元券', 1, 40
FROM mk_coupon_template
WHERE template_code = 'CPN_DIRECT_MINUS_20'
  AND NOT EXISTS (SELECT 1 FROM mk_lottery_milestone WHERE activity_id = 1 AND milestone_count = 30);

INSERT INTO mk_lottery_milestone (activity_id, milestone_count, reward_type, coupon_template_id, point_value, reward_desc, status, sort_order)
SELECT 1, 50, 'COUPON', id, NULL, '累计抽奖50次，赠送100元内5折券', 1, 50
FROM mk_coupon_template
WHERE template_code = 'CPN_HALF_UNDER_100'
  AND NOT EXISTS (SELECT 1 FROM mk_lottery_milestone WHERE activity_id = 1 AND milestone_count = 50);

INSERT INTO mk_lottery_milestone (activity_id, milestone_count, reward_type, coupon_template_id, point_value, reward_desc, status, sort_order)
SELECT 1, 66, 'COUPON', id, NULL, '累计抽奖66次，赠送100元内免单券', 1, 60
FROM mk_coupon_template
WHERE template_code = 'CPN_FREE_UNDER_100'
  AND NOT EXISTS (SELECT 1 FROM mk_lottery_milestone WHERE activity_id = 1 AND milestone_count = 66);

UPDATE mk_lottery_milestone m
JOIN mk_coupon_template t ON t.template_code = 'CPN_FULL_50_MINUS_5'
SET m.reward_type = 'COUPON', m.coupon_template_id = t.id, m.reward_desc = '累计抽奖5次，赠送满50减5元券', m.status = 1, m.sort_order = 10
WHERE m.activity_id = 1 AND m.milestone_count = 5;

UPDATE mk_lottery_milestone m
JOIN mk_coupon_template t ON t.template_code = 'CPN_FULL_100_MINUS_10'
SET m.reward_type = 'COUPON', m.coupon_template_id = t.id, m.reward_desc = '累计抽奖10次，赠送满100减10元券', m.status = 1, m.sort_order = 20
WHERE m.activity_id = 1 AND m.milestone_count = 10;

UPDATE mk_lottery_milestone m
JOIN mk_coupon_template t ON t.template_code = 'CPN_ALL_80_OFF'
SET m.reward_type = 'COUPON', m.coupon_template_id = t.id, m.reward_desc = '累计抽奖20次，赠送全场8折券', m.status = 1, m.sort_order = 30
WHERE m.activity_id = 1 AND m.milestone_count = 20;

UPDATE mk_lottery_milestone m
JOIN mk_coupon_template t ON t.template_code = 'CPN_DIRECT_MINUS_20'
SET m.reward_type = 'COUPON', m.coupon_template_id = t.id, m.reward_desc = '累计抽奖30次，赠送立减20元券', m.status = 1, m.sort_order = 40
WHERE m.activity_id = 1 AND m.milestone_count = 30;

UPDATE mk_lottery_milestone m
JOIN mk_coupon_template t ON t.template_code = 'CPN_HALF_UNDER_100'
SET m.reward_type = 'COUPON', m.coupon_template_id = t.id, m.reward_desc = '累计抽奖50次，赠送100元内5折券', m.status = 1, m.sort_order = 50
WHERE m.activity_id = 1 AND m.milestone_count = 50;

UPDATE mk_lottery_milestone m
JOIN mk_coupon_template t ON t.template_code = 'CPN_FREE_UNDER_100'
SET m.reward_type = 'COUPON', m.coupon_template_id = t.id, m.reward_desc = '累计抽奖66次，赠送100元内免单券', m.status = 1, m.sort_order = 60
WHERE m.activity_id = 1 AND m.milestone_count = 66;
