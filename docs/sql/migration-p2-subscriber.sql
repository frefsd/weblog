-- ============================================================================
-- P2-B 邮件订阅增量迁移：subscriber 表
-- 适用：基于 docs/sql/weblog.sql 的现有 MySQL 8.0 库
-- 约定：bigint unsigned AUTO_INCREMENT、is_deleted DEFAULT 0、
--       create_time/update_time DEFAULT CURRENT_TIMESTAMP
-- ============================================================================

-- ---------------------------- UP ----------------------------

CREATE TABLE IF NOT EXISTS `subscriber` (
  `id` bigint unsigned NOT NULL AUTO_INCREMENT COMMENT '订阅者id',
  `email` varchar(255) CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci NOT NULL COMMENT '订阅邮箱（小写归一）',
  `unsubscribe_token` varchar(64) CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci NOT NULL COMMENT '不可枚举退订令牌（UUID）',
  `status` tinyint NOT NULL DEFAULT 1 COMMENT '订阅状态：1=已订阅 0=已退订',
  `subscribe_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '订阅时间',
  `unsubscribe_time` datetime NULL DEFAULT NULL COMMENT '退订时间',
  `is_deleted` tinyint NOT NULL DEFAULT 0 COMMENT '删除标志位：0-未删除 1-已删除',
  `create_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  `update_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '最后一次更新时间',
  PRIMARY KEY (`id`) USING BTREE,
  UNIQUE INDEX `uk_subscriber_email`(`email` ASC) USING BTREE,
  UNIQUE INDEX `uk_subscriber_unsubscribe_token`(`unsubscribe_token` ASC) USING BTREE,
  INDEX `idx_status_deleted`(`status` ASC, `is_deleted` ASC) USING BTREE
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COLLATE = utf8mb4_general_ci COMMENT = '邮件订阅者表' ROW_FORMAT = DYNAMIC;

-- 回填策略：新表初始为空，无历史订阅者需要回填。

-- ---------------------------- DOWN ----------------------------
-- 注意：回滚会永久删除订阅者数据，请先在维护窗口备份。
-- DROP TABLE IF EXISTS `subscriber`;
