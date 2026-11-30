-- 建库脚本（测试用）
--
-- 来源：docs/database_schema.sql（原仓库文档里的权威 schema）。
-- 为什么不用 backend/src/main/resources/schema-mysql.sql：那份 orders 表还是旧版
-- （user_id / total_amount），与实体（tenant_id / landlord_id / total_price …）不一致，
-- 用它会拿到 Unknown column 'tenant_id' 的 500。
--
-- 用法：mysql -uroot -p homestay_booking < db/schema.sql
---- ============================================================
-- 精品民宿预订系统 - 数据库初始化脚本
-- 数据库: homestay_booking
-- 安全: 可重复执行 (DROP + CREATE)
-- ============================================================

DROP DATABASE IF EXISTS `homestay_booking`;
CREATE DATABASE IF NOT EXISTS `homestay_booking`
  DEFAULT CHARACTER SET utf8mb4
  DEFAULT COLLATE utf8mb4_unicode_ci;

USE `homestay_booking`;

-- ============================================================
-- 1. 用户体系
-- ============================================================

CREATE TABLE `user` (
  `id`          BIGINT       NOT NULL AUTO_INCREMENT COMMENT '用户ID',
  `username`    VARCHAR(50)  NOT NULL COMMENT '用户名',
  `password`    VARCHAR(255) NOT NULL COMMENT '加密密码(BCrypt)',
  `real_name` VARCHAR(200)  DEFAULT NULL COMMENT '真实姓名',
  `phone`       VARCHAR(20)  DEFAULT NULL COMMENT '手机号',
  `email`       VARCHAR(100) DEFAULT NULL COMMENT '邮箱',
  `avatar`      VARCHAR(500) DEFAULT NULL COMMENT '头像URL',
  `role`        TINYINT      NOT NULL DEFAULT 0 COMMENT '0=租客 1=房东 2=管理员',
  `status`      TINYINT      NOT NULL DEFAULT 1 COMMENT '0=禁用 1=启用',
  `create_time` DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP,
  `update_time` DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_username` (`username`),
  KEY `idx_role` (`role`),
  KEY `idx_phone` (`phone`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='用户表(租客/房东/管理员)';

CREATE TABLE `landlord_info` (
  `id`             BIGINT       NOT NULL AUTO_INCREMENT,
  `user_id`        BIGINT       NOT NULL COMMENT '关联用户ID',
  `id_card`        VARCHAR(30)  DEFAULT NULL COMMENT '身份证号',
  `real_name` VARCHAR(200)  DEFAULT NULL COMMENT '真实姓名',
  `cert_status`    TINYINT      NOT NULL DEFAULT 0 COMMENT '0=未认证 1=审核中 2=已认证 3=失败',
  `cert_audit_msg` VARCHAR(500) DEFAULT NULL COMMENT '审核意见',
  `cert_time`      DATETIME     DEFAULT NULL COMMENT '认证通过时间',
  `create_time`    DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP,
  `update_time`    DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_user_id` (`user_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='房东认证信息';

-- ============================================================
-- 2. 房源管理
-- ============================================================

CREATE TABLE `property` (
  `id`             BIGINT        NOT NULL AUTO_INCREMENT COMMENT '房源ID',
  `landlord_id`    BIGINT        NOT NULL COMMENT '房东用户ID',
  `title`          VARCHAR(200)  NOT NULL COMMENT '房源标题',
  `description`    TEXT          COMMENT '房源描述',
  `province`       VARCHAR(50)   DEFAULT NULL COMMENT '省',
  `city`           VARCHAR(50)   DEFAULT NULL COMMENT '市',
  `district`       VARCHAR(50)   DEFAULT NULL COMMENT '区/县',
  `address_detail` VARCHAR(500)  DEFAULT NULL COMMENT '详细地址',
  `lng`            DECIMAL(10,6) DEFAULT NULL COMMENT '经度',
  `lat`            DECIMAL(10,6) DEFAULT NULL COMMENT '纬度',
  `cover_image`    VARCHAR(500)  DEFAULT NULL COMMENT '封面图URL',
  `images`         TEXT          COMMENT '房源图片JSON数组',
  `property_type`  TINYINT       NOT NULL DEFAULT 0 COMMENT '0=整套 1=单间 2=合住',
  `max_guests`     INT           NOT NULL DEFAULT 2 COMMENT '最大入住人数',
  `bedroom_count`  INT           DEFAULT 1 COMMENT '卧室数',
  `bed_count`      INT           DEFAULT 1 COMMENT '床位数',
  `bathroom_count` INT           DEFAULT 1 COMMENT '卫生间数',
  `square_meters`  DECIMAL(8,1)  DEFAULT NULL COMMENT '面积(平米)',
  `base_price`     DECIMAL(10,2) NOT NULL COMMENT '基础价格(元/晚)',
  `status`         TINYINT       NOT NULL DEFAULT 0 COMMENT '0=待审核 1=上架 2=下架 3=驳回',
  `audit_msg`      VARCHAR(500)  DEFAULT NULL COMMENT '审核意见',
  `audit_time`     DATETIME      DEFAULT NULL COMMENT '审核时间',
  `auditor_id`     BIGINT        DEFAULT NULL COMMENT '审核管理员ID',
  `create_time`    DATETIME      NOT NULL DEFAULT CURRENT_TIMESTAMP,
  `update_time`    DATETIME      NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  PRIMARY KEY (`id`),
  KEY `idx_landlord` (`landlord_id`),
  KEY `idx_city` (`city`),
  KEY `idx_status` (`status`),
  KEY `idx_create_time` (`create_time`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='房源表';

CREATE TABLE `property_amenity` (
  `id`          BIGINT      NOT NULL AUTO_INCREMENT,
  `property_id` BIGINT      NOT NULL COMMENT '房源ID',
  `name`        VARCHAR(50) NOT NULL COMMENT '设施名: wifi/空调/洗衣机/厨房等',
  `icon`        VARCHAR(100) DEFAULT NULL COMMENT '图标标识',
  `create_time` DATETIME    NOT NULL DEFAULT CURRENT_TIMESTAMP,
  PRIMARY KEY (`id`),
  KEY `idx_property` (`property_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='房源设施标签';

-- ============================================================
-- 3. 价格库存日历 (按房源维度)
-- ============================================================

CREATE TABLE `price_calendar` (
  `id`          BIGINT       NOT NULL AUTO_INCREMENT,
  `property_id` BIGINT       NOT NULL COMMENT '房源ID',
  `date`        DATE         NOT NULL COMMENT '日期',
  `price`       DECIMAL(10,2) NOT NULL COMMENT '当日价格(元)',
  `stock`       INT          NOT NULL DEFAULT 10 COMMENT '当日可用库存',
  `status`      TINYINT      NOT NULL DEFAULT 0 COMMENT '0=可预订 1=锁房 2=满房',
  `create_time` DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP,
  `update_time` DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_property_date` (`property_id`, `date`),
  KEY `idx_date` (`date`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='每日价格库存日历';

-- ============================================================
-- 4. 订单系统
-- ============================================================

CREATE TABLE `orders` (
  `id`              BIGINT        NOT NULL AUTO_INCREMENT COMMENT '订单ID',
  `order_no`        VARCHAR(32)   NOT NULL COMMENT '订单编号(ORD+日期+随机)',
  `tenant_id`       BIGINT        NOT NULL COMMENT '租客用户ID',
  `landlord_id`     BIGINT        NOT NULL COMMENT '房东用户ID',
  `property_id`     BIGINT        NOT NULL COMMENT '房源ID',
  `check_in_date`   DATE          NOT NULL COMMENT '入住日期',
  `check_out_date`  DATE          NOT NULL COMMENT '退房日期',
  `nights`          INT           NOT NULL COMMENT '入住晚数',
  `guest_count`     INT           NOT NULL DEFAULT 1 COMMENT '入住人数',
  `total_price`     DECIMAL(10,2) NOT NULL COMMENT '总价(单价x晚数)',
  `base_price`      DECIMAL(10,2) DEFAULT NULL COMMENT '每晚单价',
  `cleaning_fee`    DECIMAL(10,2) DEFAULT 0.00 COMMENT '清洁费',
  `service_fee`     DECIMAL(10,2) DEFAULT 0.00 COMMENT '服务费',
  `discount_amount` DECIMAL(10,2) DEFAULT 0.00 COMMENT '优惠金额',
  `pay_amount`      DECIMAL(10,2) NOT NULL COMMENT '实付金额',
  `status`          TINYINT       NOT NULL DEFAULT 0 COMMENT '0=待支付 1=已支付 2=已入住 3=已完成 4=已取消 5=已退款',
  `pay_time`        DATETIME      DEFAULT NULL COMMENT '支付时间',
  `cancel_reason`   VARCHAR(500)  DEFAULT NULL COMMENT '取消原因',
  `cancel_time`     DATETIME      DEFAULT NULL COMMENT '取消时间',
  `remark`          VARCHAR(500)  DEFAULT NULL COMMENT '租客备注',
  `create_time`     DATETIME      NOT NULL DEFAULT CURRENT_TIMESTAMP,
  `update_time`     DATETIME      NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_order_no` (`order_no`),
  KEY `idx_tenant` (`tenant_id`),
  KEY `idx_landlord` (`landlord_id`),
  KEY `idx_property` (`property_id`),
  KEY `idx_status` (`status`),
  KEY `idx_create_time` (`create_time`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='订单表';

CREATE TABLE `order_item` (
  `id`          BIGINT       NOT NULL AUTO_INCREMENT,
  `order_id`    BIGINT       NOT NULL COMMENT '订单ID',
  `date`        DATE         NOT NULL COMMENT '入住日期(每晚一条)',
  `price`       DECIMAL(10,2) NOT NULL COMMENT '当晚价格',
  `create_time` DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP,
  PRIMARY KEY (`id`),
  KEY `idx_order` (`order_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='订单逐晚明细';

CREATE TABLE `payment_record` (
  `id`          BIGINT        NOT NULL AUTO_INCREMENT,
  `order_id`    BIGINT        NOT NULL COMMENT '订单ID',
  `pay_no`      VARCHAR(64)   NOT NULL COMMENT '支付流水号',
  `pay_amount`  DECIMAL(10,2) NOT NULL COMMENT '支付金额',
  `pay_method`  TINYINT       NOT NULL DEFAULT 0 COMMENT '0=模拟 1=支付宝 2=微信',
  `pay_status`  TINYINT       NOT NULL DEFAULT 0 COMMENT '0=未支付 1=成功 2=失败 3=已退款',
  `pay_time`    DATETIME      DEFAULT NULL COMMENT '支付时间',
  `create_time` DATETIME      NOT NULL DEFAULT CURRENT_TIMESTAMP,
  `update_time` DATETIME      NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_pay_no` (`pay_no`),
  KEY `idx_order` (`order_id`),
  KEY `idx_pay_status` (`pay_status`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='支付记录表';

-- ============================================================
-- 5. 评价系统
-- ============================================================

CREATE TABLE `review` (
  `id`            BIGINT       NOT NULL AUTO_INCREMENT,
  `order_id`      BIGINT       NOT NULL COMMENT '关联订单ID',
  `tenant_id`     BIGINT       NOT NULL COMMENT '租客ID',
  `property_id`   BIGINT       NOT NULL COMMENT '房源ID',
  `rating`        TINYINT      NOT NULL DEFAULT 5 COMMENT '评分(1-5)',
  `content`       TEXT         COMMENT '评价内容',
  `images`        TEXT         COMMENT '评价图片JSON数组',
  `is_anonymous`  TINYINT      NOT NULL DEFAULT 0 COMMENT '0=实名 1=匿名',
  `status`        TINYINT      NOT NULL DEFAULT 0 COMMENT '0=待审核 1=已通过 2=已驳回',
  `audit_msg`     VARCHAR(500) DEFAULT NULL COMMENT '审核意见',
  `audit_time`    DATETIME     DEFAULT NULL,
  `auditor_id`    BIGINT       DEFAULT NULL,
  `create_time`   DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP,
  `update_time`   DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_order` (`order_id`),
  KEY `idx_property` (`property_id`),
  KEY `idx_status` (`status`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='评价表';

CREATE TABLE `review_reply` (
  `id`            BIGINT      NOT NULL AUTO_INCREMENT,
  `review_id`     BIGINT      NOT NULL COMMENT '评价ID',
  `reply_type`    TINYINT     NOT NULL COMMENT '0=房东回复 1=平台回复',
  `reply_user_id` BIGINT      NOT NULL COMMENT '回复用户ID',
  `content`       TEXT        NOT NULL COMMENT '回复内容',
  `create_time`   DATETIME    NOT NULL DEFAULT CURRENT_TIMESTAMP,
  PRIMARY KEY (`id`),
  KEY `idx_review` (`review_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='评价回复表';

-- ============================================================
-- 6. 收藏 & 日志
-- ============================================================

CREATE TABLE `favorite` (
  `id`          BIGINT      NOT NULL AUTO_INCREMENT,
  `user_id`     BIGINT      NOT NULL COMMENT '用户ID',
  `property_id` BIGINT      NOT NULL COMMENT '房源ID',
  `create_time` DATETIME    NOT NULL DEFAULT CURRENT_TIMESTAMP,
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_user_property` (`user_id`, `property_id`),
  KEY `idx_user` (`user_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='收藏表';

CREATE TABLE `login_log` (
  `id`          BIGINT       NOT NULL AUTO_INCREMENT,
  `user_id`     BIGINT       NOT NULL,
  `ip`          VARCHAR(50)  DEFAULT NULL,
  `user_agent`  VARCHAR(500) DEFAULT NULL,
  `login_time`  DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP,
  PRIMARY KEY (`id`),
  KEY `idx_user` (`user_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='登录日志';

CREATE TABLE `operation_log` (
  `id`          BIGINT       NOT NULL AUTO_INCREMENT,
  `operator_id` BIGINT       NOT NULL COMMENT '操作人ID',
  `module`      VARCHAR(50)  NOT NULL COMMENT '操作模块',
  `action`      VARCHAR(100) NOT NULL COMMENT '操作动作',
  `target_id`   BIGINT       DEFAULT NULL COMMENT '操作对象ID',
  `detail`      TEXT         COMMENT '操作详情JSON',
  `ip`          VARCHAR(50)  DEFAULT NULL,
  `create_time` DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP,
  PRIMARY KEY (`id`),
  KEY `idx_operator` (`operator_id`),
  KEY `idx_module` (`module`),
  KEY `idx_create_time` (`create_time`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='操作日志';

-- ============================================================
-- 7. 初始化数据
-- ============================================================
-- 首次启动后通过 POST /api/auth/register 创建账号
-- 或由后端启动时通过 CommandLineRunner 自动初始化
-- 测试账号: admin/123456(管理员), landlord/123456(房东), tenant/123456(租客)
