-- ======================================================================
-- 商品中心 2.0 DDL：SPU/SKU 分层 + 第三方来源映射 + 商家/店铺 + 导入 staging
-- 日期：2026-07-24
-- 说明：
--   1) legacy `sku` 表保持原样不动（拼团链路桥接：goods_sku.sku_code = sku.goods_id）
--   2) 真实爬取数据经 goods_import_raw 清洗后生成 SPU/SKU，见 crawl_goods.py 与导入器
--   3) 阶段三 RBAC 表、阶段四 outbox/推荐位/搜索词干预表在各自阶段的 SQL 文件中
-- ======================================================================
USE `group_buy_market`;
SET NAMES utf8mb4;

-- ----------------------------------------------------------------------
-- 1. 商品主表 goods_spu（商品公共信息）
-- ----------------------------------------------------------------------
CREATE TABLE IF NOT EXISTS `goods_spu` (
    `id`               BIGINT UNSIGNED NOT NULL AUTO_INCREMENT COMMENT '自增ID',
    `spu_id`           BIGINT        NOT NULL COMMENT '平台商品ID（业务主键）',
    `merchant_id`      BIGINT        NOT NULL COMMENT '所属商家',
    `shop_id`          BIGINT        NOT NULL COMMENT '所属店铺',
    `category_id`      BIGINT        NOT NULL COMMENT '平台主分类',
    `brand_name`       VARCHAR(64)   DEFAULT NULL COMMENT '品牌名',
    `goods_name`       VARCHAR(255)  NOT NULL COMMENT '商品名称',
    `sub_title`        VARCHAR(255)  DEFAULT NULL COMMENT '副标题',
    `main_image`       VARCHAR(1000) DEFAULT NULL COMMENT '主图URL',
    `description`      TEXT          DEFAULT NULL COMMENT '商品详情',
    `source_type`      VARCHAR(16)   NOT NULL DEFAULT 'MANUAL' COMMENT '来源：MANUAL/CRAWL/PDD/JD/FILE',
    `status`           VARCHAR(16)   NOT NULL DEFAULT 'DRAFT' COMMENT '状态：DRAFT/PENDING_AUDIT/ON_SALE/OFF_SALE/REJECTED',
    `audit_status`     VARCHAR(16)   NOT NULL DEFAULT 'NONE' COMMENT '审核状态：NONE/PENDING/APPROVED/REJECTED',
    `audit_remark`     VARCHAR(255)  DEFAULT NULL COMMENT '审核备注',
    `recommend_weight` INT           NOT NULL DEFAULT 0 COMMENT '平台运营权重（人工干预，搜索加权设上限）',
    `version`          INT           NOT NULL DEFAULT 0 COMMENT '乐观锁版本',
    `create_time`      DATETIME      NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    `update_time`      DATETIME      NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    PRIMARY KEY (`id`),
    UNIQUE KEY `uq_spu_id` (`spu_id`),
    KEY `idx_merchant` (`merchant_id`),
    KEY `idx_shop` (`shop_id`),
    KEY `idx_category` (`category_id`),
    KEY `idx_status` (`status`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='商品SPU主表';

-- ----------------------------------------------------------------------
-- 2. 商品规格表 goods_sku（可销售单元）
-- ----------------------------------------------------------------------
CREATE TABLE IF NOT EXISTS `goods_sku` (
    `id`             BIGINT UNSIGNED NOT NULL AUTO_INCREMENT COMMENT '自增ID',
    `sku_id`         BIGINT        NOT NULL COMMENT '平台SKU ID（业务主键）',
    `spu_id`         BIGINT        NOT NULL COMMENT '所属SPU',
    `sku_code`       VARCHAR(16)   NOT NULL COMMENT '平台SKU编码（=legacy sku.goods_id，拼团链路桥接）',
    `sku_name`       VARCHAR(255)  DEFAULT NULL COMMENT '规格名称',
    `spec_json`      VARCHAR(500)  DEFAULT NULL COMMENT '规格JSON（颜色/尺寸/容量等）',
    `original_price` DECIMAL(10,2) NOT NULL COMMENT '原价',
    `sale_price`     DECIMAL(10,2) NOT NULL COMMENT '售价',
    `group_price`    DECIMAL(10,2) NOT NULL COMMENT '拼团价',
    `stock`          INT           NOT NULL DEFAULT 0 COMMENT '可用库存',
    `locked_stock`   INT           NOT NULL DEFAULT 0 COMMENT '已锁定库存',
    `sales_count`    INT           NOT NULL DEFAULT 0 COMMENT '销量',
    `is_default`     TINYINT       NOT NULL DEFAULT 0 COMMENT '是否默认SKU（1=拼团桥接SKU）',
    `status`         TINYINT       NOT NULL DEFAULT 1 COMMENT '状态（0下架、1上架）',
    `create_time`    DATETIME      NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    `update_time`    DATETIME      NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    PRIMARY KEY (`id`),
    UNIQUE KEY `uq_sku_id` (`sku_id`),
    UNIQUE KEY `uq_sku_code` (`sku_code`),
    KEY `idx_spu` (`spu_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='商品SKU规格表';

-- ----------------------------------------------------------------------
-- 3. 商品图片表 goods_image
-- ----------------------------------------------------------------------
CREATE TABLE IF NOT EXISTS `goods_image` (
    `id`          BIGINT UNSIGNED NOT NULL AUTO_INCREMENT COMMENT '自增ID',
    `spu_id`      BIGINT        NOT NULL COMMENT '所属SPU',
    `sku_id`      BIGINT        DEFAULT NULL COMMENT '所属SKU（可空）',
    `image_url`   VARCHAR(1000) NOT NULL COMMENT '图片URL',
    `image_type`  VARCHAR(16)   NOT NULL DEFAULT 'MAIN' COMMENT '类型：MAIN/DETAIL/SKU',
    `sort_order`  INT           NOT NULL DEFAULT 0 COMMENT '排序',
    `status`      TINYINT       NOT NULL DEFAULT 1 COMMENT '状态（0禁用、1启用）',
    `create_time` DATETIME      NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    PRIMARY KEY (`id`),
    KEY `idx_spu` (`spu_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='商品图片表';

-- ----------------------------------------------------------------------
-- 4. 第三方商品来源映射表 goods_source_mapping
-- ----------------------------------------------------------------------
CREATE TABLE IF NOT EXISTS `goods_source_mapping` (
    `id`               BIGINT UNSIGNED NOT NULL AUTO_INCREMENT COMMENT '映射ID',
    `source_platform`  VARCHAR(16)   NOT NULL COMMENT '来源平台：PDD/JD/CRAWL/FILE',
    `external_spu_id`  VARCHAR(64)   NOT NULL COMMENT '第三方商品ID',
    `external_sku_id`  VARCHAR(64)   NOT NULL DEFAULT '' COMMENT '第三方SKU ID（无则空串）',
    `spu_id`           BIGINT        NOT NULL COMMENT '平台SPU',
    `sku_id`           BIGINT        DEFAULT NULL COMMENT '平台SKU',
    `external_url`     VARCHAR(1000) DEFAULT NULL COMMENT '来源页面URL',
    `raw_data`         TEXT          DEFAULT NULL COMMENT '原始数据JSON',
    `sync_status`      VARCHAR(16)   NOT NULL DEFAULT 'SYNCED' COMMENT '同步状态：SYNCED/PENDING/FAILED',
    `last_sync_time`   DATETIME      DEFAULT NULL COMMENT '最近同步时间',
    `create_time`      DATETIME      NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    `update_time`      DATETIME      NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    PRIMARY KEY (`id`),
    UNIQUE KEY `uk_source_goods` (`source_platform`, `external_spu_id`, `external_sku_id`),
    KEY `idx_spu` (`spu_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='第三方商品来源映射表';

-- ----------------------------------------------------------------------
-- 5. 平台分类表 goods_category（树形，含 category_path 避免递归查询）
-- ----------------------------------------------------------------------
CREATE TABLE IF NOT EXISTS `goods_category` (
    `id`             BIGINT UNSIGNED NOT NULL AUTO_INCREMENT COMMENT '自增ID',
    `category_id`    BIGINT       NOT NULL COMMENT '分类ID（业务主键）',
    `parent_id`      BIGINT       NOT NULL DEFAULT 0 COMMENT '父分类ID（0=根）',
    `category_name`  VARCHAR(64)  NOT NULL COMMENT '分类名称',
    `category_path`  VARCHAR(255) NOT NULL COMMENT '分类路径，如 /10/1001/',
    `category_level` TINYINT      NOT NULL DEFAULT 1 COMMENT '层级（1一级、2二级）',
    `sort_order`     INT          NOT NULL DEFAULT 0 COMMENT '排序',
    `icon`           VARCHAR(255) DEFAULT NULL COMMENT '图标URL',
    `status`         TINYINT      NOT NULL DEFAULT 1 COMMENT '状态（0禁用、1启用）',
    `create_time`    DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    `update_time`    DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    PRIMARY KEY (`id`),
    UNIQUE KEY `uq_category_id` (`category_id`),
    KEY `idx_parent` (`parent_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='平台商品分类树';

-- ----------------------------------------------------------------------
-- 6. 第三方分类映射表 category_source_mapping
-- ----------------------------------------------------------------------
CREATE TABLE IF NOT EXISTS `category_source_mapping` (
    `id`                     BIGINT UNSIGNED NOT NULL AUTO_INCREMENT COMMENT '自增ID',
    `source_platform`        VARCHAR(16)  NOT NULL COMMENT '来源平台',
    `external_category_id`   VARCHAR(64)  NOT NULL COMMENT '第三方分类ID/名称标识',
    `external_category_name` VARCHAR(128) DEFAULT NULL COMMENT '第三方分类名称',
    `platform_category_id`   BIGINT       NOT NULL COMMENT '平台分类ID',
    `mapping_status`         VARCHAR(16)  NOT NULL DEFAULT 'MAPPED' COMMENT '映射状态：MAPPED/PENDING',
    `create_time`            DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    PRIMARY KEY (`id`),
    UNIQUE KEY `uk_source_category` (`source_platform`, `external_category_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='第三方分类映射表';

-- ----------------------------------------------------------------------
-- 7. 商家主体表 merchant
-- ----------------------------------------------------------------------
CREATE TABLE IF NOT EXISTS `merchant` (
    `id`            BIGINT UNSIGNED NOT NULL AUTO_INCREMENT COMMENT '自增ID',
    `merchant_id`   BIGINT       NOT NULL COMMENT '商家ID（业务主键）',
    `merchant_name` VARCHAR(128) NOT NULL COMMENT '商家名称',
    `contact_name`  VARCHAR(64)  DEFAULT NULL COMMENT '联系人',
    `contact_phone` VARCHAR(32)  DEFAULT NULL COMMENT '联系电话',
    `status`        TINYINT      NOT NULL DEFAULT 1 COMMENT '状态（0禁用、1启用）',
    `create_time`   DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    `update_time`   DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    PRIMARY KEY (`id`),
    UNIQUE KEY `uq_merchant_id` (`merchant_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='商家主体表';

-- ----------------------------------------------------------------------
-- 8. 店铺表 shop
-- ----------------------------------------------------------------------
CREATE TABLE IF NOT EXISTS `shop` (
    `id`          BIGINT UNSIGNED NOT NULL AUTO_INCREMENT COMMENT '自增ID',
    `shop_id`     BIGINT       NOT NULL COMMENT '店铺ID（业务主键）',
    `merchant_id` BIGINT       NOT NULL COMMENT '所属商家',
    `shop_name`   VARCHAR(128) NOT NULL COMMENT '店铺名称',
    `logo`        VARCHAR(500) DEFAULT NULL COMMENT '店铺Logo',
    `description` VARCHAR(255) DEFAULT NULL COMMENT '店铺简介',
    `status`      TINYINT      NOT NULL DEFAULT 1 COMMENT '状态（0禁用、1启用）',
    `create_time` DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    `update_time` DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    PRIMARY KEY (`id`),
    UNIQUE KEY `uq_shop_id` (`shop_id`),
    KEY `idx_merchant` (`merchant_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='店铺表';

-- ----------------------------------------------------------------------
-- 9. 商家用户关联表 merchant_user（一个用户可管理多店铺、一店铺可多员工）
-- ----------------------------------------------------------------------
CREATE TABLE IF NOT EXISTS `merchant_user` (
    `id`            BIGINT UNSIGNED NOT NULL AUTO_INCREMENT COMMENT '自增ID',
    `merchant_id`   BIGINT      NOT NULL COMMENT '商家ID',
    `shop_id`       BIGINT      DEFAULT NULL COMMENT '店铺ID（空=商家全部店铺）',
    `user_id`       VARCHAR(64) NOT NULL COMMENT '用户ID（关联user表）',
    `merchant_role` VARCHAR(16) NOT NULL DEFAULT 'OWNER' COMMENT '商家内角色：OWNER/STAFF',
    `status`        TINYINT     NOT NULL DEFAULT 1 COMMENT '状态（0禁用、1启用）',
    `create_time`   DATETIME    NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    PRIMARY KEY (`id`),
    UNIQUE KEY `uk_merchant_user` (`merchant_id`, `user_id`),
    KEY `idx_user` (`user_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='商家用户关联表';

-- ----------------------------------------------------------------------
-- 10. 导入任务表 goods_import_task
-- ----------------------------------------------------------------------
CREATE TABLE IF NOT EXISTS `goods_import_task` (
    `id`              BIGINT UNSIGNED NOT NULL AUTO_INCREMENT COMMENT '自增ID',
    `task_id`         VARCHAR(64)  NOT NULL COMMENT '任务ID',
    `source_platform` VARCHAR(16)  NOT NULL COMMENT '来源平台',
    `task_type`       VARCHAR(16)  NOT NULL DEFAULT 'CRAWL' COMMENT '任务类型：CRAWL/FILE',
    `total_count`     INT          NOT NULL DEFAULT 0 COMMENT '总条数',
    `success_count`   INT          NOT NULL DEFAULT 0 COMMENT '成功条数',
    `error_count`     INT          NOT NULL DEFAULT 0 COMMENT '失败条数',
    `status`          VARCHAR(16)  NOT NULL DEFAULT 'INIT' COMMENT '状态：INIT/RUNNING/DONE/FAILED',
    `remark`          VARCHAR(255) DEFAULT NULL COMMENT '备注',
    `create_time`     DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    `update_time`     DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    PRIMARY KEY (`id`),
    UNIQUE KEY `uq_task_id` (`task_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='商品导入任务表';

-- ----------------------------------------------------------------------
-- 11. 导入原始数据表 goods_import_raw（staging）
-- ----------------------------------------------------------------------
CREATE TABLE IF NOT EXISTS `goods_import_raw` (
    `id`              BIGINT UNSIGNED NOT NULL AUTO_INCREMENT COMMENT '自增ID',
    `task_id`         VARCHAR(64)  NOT NULL COMMENT '任务ID',
    `source_platform` VARCHAR(16)  NOT NULL COMMENT '来源平台',
    `external_id`     VARCHAR(64)  DEFAULT NULL COMMENT '第三方商品ID',
    `raw_json`        TEXT         NOT NULL COMMENT '原始数据JSON',
    `process_status`  VARCHAR(16)  NOT NULL DEFAULT 'PENDING' COMMENT '处理状态：PENDING/SUCCESS/ERROR/DUPLICATE',
    `process_msg`     VARCHAR(255) DEFAULT NULL COMMENT '处理信息',
    `create_time`     DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    `update_time`     DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    PRIMARY KEY (`id`),
    KEY `idx_task` (`task_id`),
    KEY `idx_status` (`process_status`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='商品导入原始数据表';

-- ----------------------------------------------------------------------
-- 12. 导入错误表 goods_import_error
-- ----------------------------------------------------------------------
CREATE TABLE IF NOT EXISTS `goods_import_error` (
    `id`          BIGINT UNSIGNED NOT NULL AUTO_INCREMENT COMMENT '自增ID',
    `task_id`     VARCHAR(64)  DEFAULT NULL COMMENT '任务ID',
    `raw_id`      BIGINT       DEFAULT NULL COMMENT '原始数据ID',
    `error_type`  VARCHAR(32)  DEFAULT NULL COMMENT '错误类型',
    `error_msg`   VARCHAR(500) DEFAULT NULL COMMENT '错误信息',
    `create_time` DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    PRIMARY KEY (`id`),
    KEY `idx_task` (`task_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='商品导入错误表';

-- ======================================================================
-- 种子：商家 / 店铺 / 商家账号关联（8 商家，1商家:1店铺:1管理员）
-- 商家账号 user 记录在阶段三 RBAC SQL 中创建，此处先建立关联关系
-- ======================================================================
INSERT INTO `merchant` (`merchant_id`,`merchant_name`,`contact_name`,`contact_phone`,`status`) VALUES
(1,'臻选数码专营公司','陈拓','13800000001',1),
(2,'优家电器贸易公司','刘珂','13800000002',1),
(3,'潮流服饰工贸公司','王梦','13800000003',1),
(4,'颜值美妆商贸公司','李真','13800000004',1),
(5,'老饕食品供应链公司','赵鲜','13800000005',1),
(6,'萌宝母婴用品公司','孙暖','13800000006',1),
(7,'宜家居生活用品公司','周舒','13800000007',1),
(8,'全能百货商贸公司','吴全','13800000008',1)
ON DUPLICATE KEY UPDATE `merchant_name`=VALUES(`merchant_name`),`update_time`=NOW();

INSERT INTO `shop` (`shop_id`,`merchant_id`,`shop_name`,`logo`,`description`,`status`) VALUES
(2001,1,'臻选数码旗舰店','https://picsum.photos/seed/shop2001/120/120','手机数码电脑办公一站购齐',1),
(2002,2,'优家电器专营店','https://picsum.photos/seed/shop2002/120/120','大小家电厨房电器好物',1),
(2003,3,'潮流服饰工厂店','https://picsum.photos/seed/shop2003/120/120','源头工厂 平价好穿',1),
(2004,4,'颜值美妆集合馆','https://picsum.photos/seed/shop2004/120/120','正品美妆护肤个护清洁',1),
(2005,5,'老饕食品旗舰店','https://picsum.photos/seed/shop2005/120/120','零食生鲜 好吃不贵',1),
(2006,6,'萌宝母婴专营店','https://picsum.photos/seed/shop2006/120/120','母婴用品安心之选',1),
(2007,7,'宜家居家生活馆','https://picsum.photos/seed/shop2007/120/120','家居家纺收纳好物',1),
(2008,8,'全能百货优选店','https://picsum.photos/seed/shop2008/120/120','运动文具汽车宠物百货',1)
ON DUPLICATE KEY UPDATE `shop_name`=VALUES(`shop_name`),`update_time`=NOW();

INSERT INTO `merchant_user` (`merchant_id`,`shop_id`,`user_id`,`merchant_role`,`status`) VALUES
(1,2001,'merchant01','OWNER',1),
(2,2002,'merchant02','OWNER',1),
(3,2003,'merchant03','OWNER',1),
(4,2004,'merchant04','OWNER',1),
(5,2005,'merchant05','OWNER',1),
(6,2006,'merchant06','OWNER',1),
(7,2007,'merchant07','OWNER',1),
(8,2008,'merchant08','OWNER',1)
ON DUPLICATE KEY UPDATE `merchant_role`=VALUES(`merchant_role`);

-- ======================================================================
-- 种子：平台分类树（一级 category_path=/{id}/，二级 =/{父id}/{id}/）
-- 第三方分类由导入器写入 category_source_mapping 做映射；99=其他（兜底）
-- ======================================================================
INSERT INTO `goods_category` (`category_id`,`parent_id`,`category_name`,`category_path`,`category_level`,`sort_order`,`status`) VALUES
(10,0,'手机数码','/10/',1,1,1),
(11,0,'电脑办公','/11/',1,2,1),
(12,0,'家用电器','/12/',1,3,1),
(13,0,'服饰内衣','/13/',1,4,1),
(14,0,'鞋靴箱包','/14/',1,5,1),
(15,0,'美妆护肤','/15/',1,6,1),
(16,0,'食品饮料','/16/',1,7,1),
(17,0,'生鲜水果','/17/',1,8,1),
(18,0,'母婴用品','/18/',1,9,1),
(19,0,'家居家纺','/19/',1,10,1),
(20,0,'厨房用品','/20/',1,11,1),
(21,0,'运动户外','/21/',1,12,1),
(22,0,'图书文具','/22/',1,13,1),
(23,0,'汽车用品','/23/',1,14,1),
(24,0,'个护清洁','/24/',1,15,1),
(25,0,'宠物生活','/25/',1,16,1),
(99,0,'其他','/99/',1,99,1),
(1001,10,'智能手机','/10/1001/',2,1,1),
(1002,10,'平板电脑','/10/1002/',2,2,1),
(1003,10,'智能穿戴','/10/1003/',2,3,1),
(1004,10,'数码配件','/10/1004/',2,4,1),
(1101,11,'笔记本电脑','/11/1101/',2,1,1),
(1102,11,'外设配件','/11/1102/',2,2,1),
(1103,11,'网络存储','/11/1103/',2,3,1),
(1201,12,'大家电','/12/1201/',2,1,1),
(1202,12,'厨房电器','/12/1202/',2,2,1),
(1203,12,'生活电器','/12/1203/',2,3,1),
(1301,13,'男装','/13/1301/',2,1,1),
(1302,13,'女装','/13/1302/',2,2,1),
(1303,13,'内衣家居服','/13/1303/',2,3,1),
(1401,14,'运动鞋','/14/1401/',2,1,1),
(1402,14,'女鞋','/14/1402/',2,2,1),
(1403,14,'箱包','/14/1403/',2,3,1),
(1501,15,'护肤','/15/1501/',2,1,1),
(1502,15,'彩妆','/15/1502/',2,2,1),
(1503,15,'个人护理','/15/1503/',2,3,1),
(1601,16,'休闲零食','/16/1601/',2,1,1),
(1602,16,'冲调饮品','/16/1602/',2,2,1),
(1603,16,'粮油速食','/16/1603/',2,3,1),
(1701,17,'时令水果','/17/1701/',2,1,1),
(1702,17,'肉禽蛋品','/17/1702/',2,2,1),
(1703,17,'海鲜水产','/17/1703/',2,3,1),
(1801,18,'尿裤湿巾','/18/1801/',2,1,1),
(1802,18,'奶粉辅食','/18/1802/',2,2,1),
(1803,18,'童装童鞋','/18/1803/',2,3,1),
(1901,19,'床上用品','/19/1901/',2,1,1),
(1902,19,'居家收纳','/19/1902/',2,2,1),
(1903,19,'家装软饰','/19/1903/',2,3,1),
(2001,20,'锅具','/20/2001/',2,1,1),
(2002,20,'餐具水具','/20/2002/',2,2,1),
(2003,20,'厨房小工具','/20/2003/',2,3,1),
(2101,21,'健身器材','/21/2101/',2,1,1),
(2102,21,'户外装备','/21/2102/',2,2,1),
(2103,21,'运动服饰','/21/2103/',2,3,1),
(2201,22,'图书','/22/2201/',2,1,1),
(2202,22,'学生文具','/22/2202/',2,2,1),
(2203,22,'办公用品','/22/2203/',2,3,1),
(2301,23,'车内饰品','/23/2301/',2,1,1),
(2302,23,'养护清洗','/23/2302/',2,2,1),
(2303,23,'车载电子','/23/2303/',2,3,1),
(2401,24,'衣物清洁','/24/2401/',2,1,1),
(2402,24,'纸品湿巾','/24/2402/',2,2,1),
(2403,24,'口腔清洁','/24/2403/',2,3,1),
(2501,25,'狗狗用品','/25/2501/',2,1,1),
(2502,25,'猫咪用品','/25/2502/',2,2,1),
(2503,25,'宠物清洁','/25/2503/',2,3,1),
(9901,99,'其他商品','/99/9901/',2,1,1)
ON DUPLICATE KEY UPDATE `category_name`=VALUES(`category_name`),`category_path`=VALUES(`category_path`),`update_time`=NOW();
