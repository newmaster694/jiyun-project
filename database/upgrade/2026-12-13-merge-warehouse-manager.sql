-- ============================================================================
-- 升级脚本：仓库负责人字段并入 sys_user.warehouse_id
-- 日期：2026-12-13
-- 目标：删除 `jiyun-warehourse`.`wms_warehouse`.`manager_id`，
--       让「谁属于哪个仓库」只剩 sys_user.warehouse_id 这一条线。
--
-- 为什么要合并：
--   数据权限插件只认会话快照里的 warehouseId（来源是 sys_user.warehouse_id），
--   wms_warehouse.manager_id 从 2026-12-11 那次迁移起就只剩展示作用，
--   后端没有任何一处读它。留着的结果是「在仓库里设了负责人，那个人还是看不到
--   自己仓库的数据」，且仓库页要人手工填一个 sys_user 的主键。
--   两库之间没有外键，也不该有——所以合并的方向是删掉弱的那个，而不是同步。
--
-- 执行前必读：
--   1. 两个库要在同一个 MySQL 实例上，脚本里有跨库 UPDATE ... JOIN。
--      分实例部署的话，把第 3 节改成在 jiyun-system 侧手工执行。
--   2. 一个仓库历史上只能记一个负责人，合并后变成「该仓库下的仓管员集合」。
--      如果某个 manager_id 指向的人并没有挂 warehouse_manager 角色，
--      第 2 节会把他列出来，先决定是补角色还是接受这条信息消失，再往下执行。
--   3. DROP COLUMN 不可逆。先备份：
--        mysqldump -u root -p --no-create-info `jiyun-warehourse` wms_warehouse > wms_warehouse_bak.sql
--   4. 第 3 节只填 warehouse_id IS NULL 的行，不会覆盖你已经在「系统管理-用户」
--      里手工绑好的归属，可以重复执行。
-- ============================================================================

SET NAMES utf8mb4;

-- ============================================================================
-- 1. 预检：还有哪些仓库的负责人没有落到 sys_user.warehouse_id 上
-- ============================================================================
USE `jiyun-system`;

SELECT w.`id`   AS `warehouse_id`,
       w.`warehouse_code`,
       w.`warehouse_name`,
       w.`manager_id`,
       u.`username`,
       u.`real_name`,
       u.`warehouse_id` AS `user_current_warehouse`
  FROM `jiyun-warehourse`.`wms_warehouse` w
  JOIN `sys_user` u ON u.`id` = w.`manager_id` AND u.`is_delete` = 0
 WHERE w.`deleted` = 0
   AND w.`manager_id` IS NOT NULL
   AND (u.`warehouse_id` IS NULL OR u.`warehouse_id` <> w.`id`);
-- 结果为空说明已经全部对齐，可以直接跳到第 4 节。

-- ============================================================================
-- 2. 预检：负责人里谁没挂 warehouse_manager 角色
-- ============================================================================
-- 合并后「仓管员」这个身份完全由角色 + warehouse_id 表达，
-- 没挂角色的负责人即使回填了 warehouse_id，在仓库页的仓管员弹窗里也看不到他。
SELECT u.`id`, u.`username`, u.`real_name`, w.`warehouse_code`
  FROM `jiyun-warehourse`.`wms_warehouse` w
  JOIN `sys_user` u ON u.`id` = w.`manager_id` AND u.`is_delete` = 0
  LEFT JOIN `sys_user_role` ur ON ur.`user_id` = u.`id`
  LEFT JOIN `sys_role` r ON r.`id` = ur.`role_id` AND r.`role_code` = 'warehouse_manager'
 WHERE w.`deleted` = 0
   AND w.`manager_id` IS NOT NULL
   AND r.`id` IS NULL;
-- 需要保留这个人就补角色：
--   INSERT INTO `sys_user_role` (`user_id`, `role_id`) VALUES (<用户id>, 9002);
--   （9002 是 2026-12-11 脚本种下的 warehouse_manager，你库里若不同请按实际 role_id 替换）

-- ============================================================================
-- 3. 回填：把负责人写成员工的所属仓库（幂等，只填空值）
-- ============================================================================
UPDATE `sys_user` u
    JOIN `jiyun-warehourse`.`wms_warehouse` w ON w.`manager_id` = u.`id` AND w.`deleted` = 0
   SET u.`warehouse_id` = w.`id`
 WHERE u.`warehouse_id` IS NULL;

-- 回填后第 1 节的预检应当只剩「负责人本来就绑在别的仓库」这类行，
-- 这类行代表你后来在用户页改过归属，以用户页为准，不用处理。

-- ============================================================================
-- 4. 删列
-- ============================================================================
ALTER TABLE `jiyun-warehourse`.`wms_warehouse` DROP COLUMN `manager_id`;

-- ============================================================================
-- 5. 后置说明
-- ============================================================================
--   * 之后维护归属有两个入口，写的是同一列：
--       「仓库管理」列表行的「仓管员」按钮 —— 按仓库批量换人；
--       「系统管理-用户」的「所属仓库」下拉 —— 按人单点换仓库。
--   * 两个入口都会调用 jiyun-admin 的 /sys/user/warehouse-binding 或
--     /sys/user（更新），服务端随后刷新 Sa-Token 会话快照，
--     被改绑的人不用重新登录就能看到新仓库的数据。
--   * 删仓库会连带清空这些人的 sys_user.warehouse_id：仓库服务在删本地行之前，
--     先经 Feign 调 admin 的 /sys/user/internal/unbind-warehouse 解绑并刷新会话快照，
--     解绑失败则整个删除中止（宁可删不掉，也不留指向已删仓库的孤儿归属）。
--     所以不需要再手工处理，但删除确认框会先告诉你会影响几个人。
