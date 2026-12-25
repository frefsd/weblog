-- ============================================================================
-- P0 内容模块增量迁移：星图 Projects + Now 观测日志 + 系列专栏 Series
-- 适用：基于 docs/sql/weblog.sql 的现有 MySQL 8.0 库
-- 约定：bigint unsigned AUTO_INCREMENT、is_deleted DEFAULT 0、
--       create_time/update_time DEFAULT CURRENT_TIMESTAMP
-- 说明：article 新增两个 nullable 字段，老数据保持 NULL，零破坏。
-- ============================================================================

-- ---------------------------- UP ----------------------------

CREATE TABLE IF NOT EXISTS `project` (
  `id` bigint unsigned NOT NULL AUTO_INCREMENT COMMENT '项目id',
  `name` varchar(120) CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci NOT NULL DEFAULT '' COMMENT '项目名称',
  `description` varchar(500) CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci NOT NULL DEFAULT '' COMMENT '项目简介',
  `tech_stack` varchar(500) CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci NULL DEFAULT '' COMMENT '技术栈（逗号分隔）',
  `status` varchar(30) CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci NOT NULL DEFAULT 'developing' COMMENT '状态：developing/maintained/completed/archived',
  `github_url` varchar(300) CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci NULL DEFAULT '' COMMENT 'GitHub 链接',
  `cover_url` varchar(300) CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci NULL DEFAULT '' COMMENT '封面地址',
  `sort_order` int NOT NULL DEFAULT 0 COMMENT '排序值（升序，越小越靠前）',
  `is_deleted` tinyint NOT NULL DEFAULT 0 COMMENT '删除标志位：0-未删除 1-已删除',
  `create_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  `update_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '最后一次更新时间',
  PRIMARY KEY (`id`) USING BTREE,
  INDEX `idx_sort_id`(`sort_order` ASC, `id` DESC) USING BTREE,
  INDEX `idx_status_deleted`(`status` ASC, `is_deleted` ASC) USING BTREE
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COLLATE = utf8mb4_general_ci COMMENT = '星图项目表' ROW_FORMAT = DYNAMIC;

CREATE TABLE IF NOT EXISTS `now_entry` (
  `id` bigint unsigned NOT NULL AUTO_INCREMENT COMMENT '观测日志id',
  `category` varchar(30) CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci NOT NULL DEFAULT '随笔' COMMENT '类别：阅读/折腾/踩坑/随笔',
  `content` text CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci NOT NULL COMMENT '短动态内容',
  `is_deleted` tinyint NOT NULL DEFAULT 0 COMMENT '删除标志位：0-未删除 1-已删除',
  `create_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  `update_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '最后一次更新时间',
  PRIMARY KEY (`id`) USING BTREE,
  INDEX `idx_create_time`(`create_time` DESC) USING BTREE,
  INDEX `idx_category_deleted`(`category` ASC, `is_deleted` ASC) USING BTREE
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COLLATE = utf8mb4_general_ci COMMENT = 'Now 观测日志表' ROW_FORMAT = DYNAMIC;

CREATE TABLE IF NOT EXISTS `series` (
  `id` bigint unsigned NOT NULL AUTO_INCREMENT COMMENT '系列专栏id',
  `name` varchar(120) CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci NOT NULL DEFAULT '' COMMENT '系列名称',
  `description` varchar(500) CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci NOT NULL DEFAULT '' COMMENT '系列简介',
  `cover` varchar(300) CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci NULL DEFAULT '' COMMENT '封面地址',
  `is_deleted` tinyint NOT NULL DEFAULT 0 COMMENT '删除标志位：0-未删除 1-已删除',
  `create_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  `update_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '最后一次更新时间',
  PRIMARY KEY (`id`) USING BTREE,
  INDEX `idx_create_time`(`create_time` DESC) USING BTREE
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COLLATE = utf8mb4_general_ci COMMENT = '系列专栏表' ROW_FORMAT = DYNAMIC;

ALTER TABLE `article`
  ADD COLUMN `series_id` bigint unsigned NULL DEFAULT NULL COMMENT '所属系列专栏id（nullable，老文章不受影响）' AFTER `is_top`,
  ADD COLUMN `series_order` int NULL DEFAULT NULL COMMENT '在本系列中的序号（nullable，升序学习路径）' AFTER `series_id`,
  ADD INDEX `idx_series_order`(`series_id` ASC, `series_order` ASC) USING BTREE;

-- 回填策略：无需回填。project / now_entry / series 均为新内容表，初始为空；
-- article.series_id / series_order 默认 NULL，历史文章不归属任何系列，
-- 管理员可通过 POST /admin/article/series 逐篇设置归属与顺序。

-- ---------------------------- DOWN ----------------------------
-- 注意：回滚会永久删除三张新表的全部内容，请先在维护窗口备份。
-- DROP TABLE IF EXISTS `project`;
-- DROP TABLE IF EXISTS `now_entry`;
-- DROP TABLE IF EXISTS `series`;
-- ALTER TABLE `article` DROP INDEX `idx_series_order`, DROP COLUMN `series_order`, DROP COLUMN `series_id`;
