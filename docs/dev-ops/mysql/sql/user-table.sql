# ************************************************************
# 用户表 - 用于登录认证
# ************************************************************

USE `group_buy_market`;

# 转储表 user
# ------------------------------------------------------------

DROP TABLE IF EXISTS `user`;

CREATE TABLE `user` (
  `id` int(11) unsigned NOT NULL AUTO_INCREMENT COMMENT '自增ID',
  `user_id` varchar(64) NOT NULL COMMENT '用户ID（登录用户名）',
  `password` varchar(64) NOT NULL COMMENT '密码（MD5加密）',
  `nickname` varchar(64) DEFAULT NULL COMMENT '昵称',
  `status` tinyint(1) NOT NULL DEFAULT '1' COMMENT '状态（0禁用、1启用）',
  `create_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  `update_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  PRIMARY KEY (`id`),
  UNIQUE KEY `uq_user_id` (`user_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='用户表';

# 初始化用户数据 - 将crowd_tags_detail表中的所有用户注册到用户表
# 密码统一为123456，MD5加密后为：e10adc3949ba59abbe56e057f20f883e
# ------------------------------------------------------------

LOCK TABLES `user` WRITE;
/*!40000 ALTER TABLE `user` DISABLE KEYS */;

INSERT INTO `user` (`user_id`, `password`, `nickname`, `status`, `create_time`, `update_time`)
VALUES
    ('xiaofuge', 'e10adc3949ba59abbe56e057f20f883e', '小傅哥', 1, NOW(), NOW()),
    ('liergou', 'e10adc3949ba59abbe56e057f20f883e', '李二狗', 1, NOW(), NOW()),
    ('xfg01', 'e10adc3949ba59abbe56e057f20f883e', '用户01', 1, NOW(), NOW()),
    ('xfg02', 'e10adc3949ba59abbe56e057f20f883e', '用户02', 1, NOW(), NOW()),
    ('xfg03', 'e10adc3949ba59abbe56e057f20f883e', '用户03', 1, NOW(), NOW()),
    ('xfg04', 'e10adc3949ba59abbe56e057f20f883e', '用户04', 1, NOW(), NOW()),
    ('xfg05', 'e10adc3949ba59abbe56e057f20f883e', '用户05', 1, NOW(), NOW()),
    ('xfg06', 'e10adc3949ba59abbe56e057f20f883e', '用户06', 1, NOW(), NOW()),
    ('xfg07', 'e10adc3949ba59abbe56e057f20f883e', '用户07', 1, NOW(), NOW()),
    ('xfg08', 'e10adc3949ba59abbe56e057f20f883e', '用户08', 1, NOW(), NOW()),
    ('xfg09', 'e10adc3949ba59abbe56e057f20f883e', '用户09', 1, NOW(), NOW());

/*!40000 ALTER TABLE `user` ENABLE KEYS */;
UNLOCK TABLES;
