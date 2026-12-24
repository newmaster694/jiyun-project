-- ============================================================================
-- 升级脚本：客户表并入系统用户体系
-- 日期：2026-12-13
-- 目标：删除独立的 customer 表与 StpKit.CUSTOMER 客户端会话，
--       客户改为「sys_user 里挂了 customer 角色的账号」，与员工共用同一套登录态。
--
-- 执行前必读：
--   1. 迁移按 customer.id 原样写入 sys_user.id，所以 order.customer_id 和
--      work_order.customer_id 里的历史值不需要重算——它们本来就是要指向 sys_user.id 的雪花号。
--   2. sys_user.username 上有唯一键 username_uk。若某客户用户名和已有员工重名，
--      第 3.2 节的 INSERT 会被 IGNORE 跳过，必须按第 3.3 节的核对补处理，
--      否则这个客户名下的订单会变成「查不到账号的孤儿数据」。
--   3. 已注销的客户（username = '账号已注销'）不迁移：这类行在旧逻辑里是批量改名留下的，
--      用户名重复且 is_delete=1，迁过去只会造成登录名冲突。
--   4. 执行完本脚本后所有账号必须重新登录。会话里的权限快照键虽然没变，
--      但旧的客户端 token 已经不存在了，客户要用 /sys/user/login/username 重新拿 token。
-- ============================================================================

SET NAMES utf8mb4;

USE `jiyun-system`;

-- ============================================================================
-- 1. 预检：先看有没有会撞唯一键的客户账号
-- ============================================================================
SELECT c.`id`, c.`username` AS `customer_username`, u.`username` AS `taken_by`
  FROM `customer` c
  JOIN `sys_user` u ON u.`username` = c.`username`
 WHERE c.`is_delete` = 0;
-- 上面这条查出非空结果时，先人工决定「改名迁移」还是「放弃该客户」，再继续往下执行。

-- 1.1 确认待迁移的客户总数（后续核对用同一个口径）
SELECT COUNT(*) AS `to_migrate` FROM `customer` WHERE `is_delete` = 0;

-- ============================================================================
-- 2. sys_user：放宽只属于员工岗位的约束
--    客户没有身份证，id_card 原来是 NOT NULL，不放宽就插不进去。
--    代码侧 SysUserDTO 也已取消身份证必填，唯一性仍由 SysUserServiceImpl 的判重逻辑保证
--    （库里 id_card 上没有唯一索引，多个 NULL 不冲突）。
-- ============================================================================
ALTER TABLE `sys_user`
    MODIFY COLUMN `id_card` varchar(32) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci DEFAULT NULL
        COMMENT '身份证号码（员工岗位必填，客户账号为空）';

ALTER TABLE `sys_user`
    COMMENT = '系统用户表（员工 + 客户，客户靠 sys_role 里的 customer 角色区分）';

-- ============================================================================
-- 3. 客户角色 + 存量迁移
-- ============================================================================

-- 3.1 内置「客户」角色（role_code 必须与 com.jiyun.common.security.RoleCodes.CUSTOMER 一致，
--     否则 @SaCheckRole 直接 403）。数据范围 SELF：客户只看与自己相关的记录。
--     注意纯客户账号的实际隔离走的是 customer_id 列，见 JiyunDataPermissionHandler。
INSERT IGNORE INTO `sys_role` (`id`, `role_code`, `role_name`, `data_scope`, `remark`, `create_at`) VALUES
    (9005, 'customer', '客户', 'SELF', '下单方；只能访问 /order/customer/** 与 /work/order/my/**', NOW());

-- 3.2 客户账号原样平移（保留 id，让 order.customer_id / work_order.customer_id 继续有效）
INSERT IGNORE INTO `sys_user`
    (`id`, `username`, `password_hash`, `real_name`, `id_card`, `phone`, `email`,
     `warehouse_id`, `create_at`, `update_at`, `is_delete`)
SELECT c.`id`, c.`username`, c.`password_hash`, NULL, NULL, c.`phone`, c.`email`,
       NULL, c.`create_at`, c.`update_at`, c.`is_delete`
  FROM `customer` c
 WHERE c.`is_delete` = 0;

-- 3.3 核对：迁移后仍查不到的客户，就是被唯一键挡下来的，需要单独处理
SELECT c.`id`, c.`username`
  FROM `customer` c
  LEFT JOIN `sys_user` u ON u.`id` = c.`id`
 WHERE c.`is_delete` = 0 AND u.`id` IS NULL;

-- 3.4 给平移过来的账号挂上客户角色（按 3.1 的固定角色 id，避免再查一次）
INSERT INTO `sys_user_role` (`user_id`, `role_id`)
SELECT c.`id`, 9005
  FROM `customer` c
  JOIN `sys_user` u ON u.`id` = c.`id`
 WHERE c.`is_delete` = 0
   AND NOT EXISTS (SELECT 1 FROM `sys_user_role` ur WHERE ur.`user_id` = c.`id` AND ur.`role_id` = 9005);

-- 3.5 核对：已迁移账号数应与第 1.1 节的 to_migrate 一致
SELECT COUNT(*) AS `migrated` FROM `sys_user_role` WHERE `role_id` = 9005;

-- ============================================================================
-- 4. 业务库列注释：customer.id 的语义已经变成 sys_user.id
-- ============================================================================
USE `jiyun-system`;
ALTER TABLE `work_order`
    MODIFY COLUMN `customer_id` bigint unsigned DEFAULT NULL
        COMMENT '发起客户ID（sys_user.id，客户自助提交的客诉工单专用；员工建单时为空）';

USE `jiyun-order`;
ALTER TABLE `order`
    MODIFY COLUMN `customer_id` bigint unsigned NOT NULL
        COMMENT '客户(sys_user.id)';

-- ============================================================================
-- 5. 删除客户表
--    确认第 3.3 节无结果、第 3.5 节数量对得上之后再执行。
--    表没有外键约束，删掉不会级联，只留下 order.customer_id 的悬空引用（仅历史注销客户）。
-- ============================================================================
USE `jiyun-system`;
DROP TABLE IF EXISTS `customer`;

-- ============================================================================
-- 6. 结果核对
-- ============================================================================
SELECT u.`id`, u.`username`, u.`phone`, u.`email`, r.`role_code`, r.`data_scope`
  FROM `sys_user` u
  JOIN `sys_user_role` ur ON ur.`user_id` = u.`id`
  JOIN `sys_role` r ON r.`id` = ur.`role_id`
 WHERE r.`role_code` = 'customer'
 LIMIT 20;

SELECT TABLE_SCHEMA, TABLE_NAME, COLUMN_NAME, COLUMN_COMMENT
  FROM information_schema.COLUMNS
 WHERE COLUMN_NAME = 'customer_id'
   AND TABLE_SCHEMA IN ('jiyun-system', 'jiyun-order');
