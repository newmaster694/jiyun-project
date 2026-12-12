-- ============================================================================
-- 升级脚本：RBAC 数据权限（data scope）改造
-- 日期：2026-12-11
-- 目标：员工账号按「所属仓库」隔离可见数据，超级管理员全量可见
--
-- 执行前必读：
--   1. 本脚本假定 jiyun-system / jiyun-warehourse / jiyun-iot / jiyun-order
--      四个库在同一个 MySQL 实例上（回填语句用了跨库全名）。若分实例部署，
--      请跳过第 4 节的跨库回填，改由业务代码在写入时回填。
--   2. 第 3 节「角色数据范围初始化」必须执行，否则升级后管理员将查不到任何数据。
--   3. iot_env_data 是 5 秒周期的高频大表，新增索引会锁表重建（MySQL 8 为
--      INPLACE，但仍耗时）。数据量大时请在业务低峰执行。
-- ============================================================================

SET NAMES utf8mb4;

-- ============================================================================
-- 1. jiyun-system：账号体系（RBAC 的数据层边界挂在角色上，仓库归属挂在员工上）
-- ============================================================================
USE `jiyun-system`;

-- 1.1 员工所属仓库：一个员工绑一个仓库。数据权限插件据此拼 warehouse_id = ?
ALTER TABLE `sys_user`
    ADD COLUMN `warehouse_id` bigint unsigned DEFAULT NULL
        COMMENT '所属仓库（数据权限边界，冗余指向 jiyun-warehourse.wms_warehouse.id，跨库无外键约束）'
        AFTER `email`,
    ADD INDEX `idx_warehouse` (`warehouse_id`);

-- 1.2 角色的数据范围：ALL 全部 / WAREHOUSE 仅所属仓库 / SELF 仅与本人相关
--     默认 WAREHOUSE 是保守取值——新建角色不会因为漏配而意外获得全库可见。
ALTER TABLE `sys_role`
    ADD COLUMN `data_scope` varchar(16) NOT NULL DEFAULT 'WAREHOUSE'
        COMMENT '数据范围（RBAC 的数据层边界）ALL-全部可见 WAREHOUSE-仅所属仓库 SELF-仅与本人相关的记录'
        AFTER `role_name`;

-- 1.3 工单表：客户自助提交需要 customer_id；员工按仓库看工单处理表需要 warehouse_id
ALTER TABLE `work_order`
    ADD COLUMN `customer_id` bigint unsigned DEFAULT NULL
        COMMENT '发起客户ID（customer.id，客户自助提交的客诉工单专用；员工建单时为空）' AFTER `biz_id`,
    ADD COLUMN `warehouse_id` bigint unsigned DEFAULT NULL
        COMMENT '相关仓库ID（数据权限边界，建单时由关联业务回填；为空表示总部级工单，仅 ALL 范围可见）'
        AFTER `customer_id`,
    ADD INDEX `idx_warehouse` (`warehouse_id`),
    ADD INDEX `idx_customer` (`customer_id`);

ALTER TABLE `work_order`
    MODIFY COLUMN `biz_type` varchar(30) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci DEFAULT NULL
        COMMENT '关联业务类型 ORDER/PARCEL/DEVICE/INVENTORY';

-- ============================================================================
-- 2. 业务库：补齐冗余 warehouse_id（这些表原本只有 device_id / user_id / location_id，
--    而 device→warehouse 的映射在另一个库另一个服务里，运行时反查代价不可接受，
--    所以在写入时就把归属落到行上，数据权限插件只需 warehouse_id = ?）
-- ============================================================================

-- 2.1 jiyun-warehourse
USE `jiyun-warehourse`;

ALTER TABLE `wms_inbound_record`
    ADD COLUMN `warehouse_id` bigint unsigned DEFAULT NULL
        COMMENT '所属仓库(数据权限边界,上报时按设备归属回填)' AFTER `device_id`,
    ADD INDEX `idx_warehouse` (`warehouse_id`);

ALTER TABLE `wms_sort_channel`
    ADD COLUMN `warehouse_id` bigint unsigned DEFAULT NULL
        COMMENT '所属仓库(数据权限边界,建档时按设备归属回填)' AFTER `device_id`,
    ADD INDEX `idx_warehouse` (`warehouse_id`);

ALTER TABLE `wms_sort_task`
    ADD COLUMN `warehouse_id` bigint unsigned DEFAULT NULL
        COMMENT '所属仓库(数据权限边界,建任务时按设备归属回填)' AFTER `device_id`,
    ADD INDEX `idx_warehouse_status` (`warehouse_id`, `status`);

ALTER TABLE `wms_performance`
    ADD COLUMN `warehouse_id` bigint unsigned DEFAULT NULL
        COMMENT '所属仓库(数据权限边界,统计时按员工归属回填)' AFTER `user_id`,
    ADD INDEX `idx_warehouse` (`warehouse_id`);

-- 2.2 jiyun-order
USE `jiyun-order`;

ALTER TABLE `oms_parcel`
    ADD COLUMN `warehouse_id` bigint unsigned DEFAULT NULL
        COMMENT '所属仓库(数据权限边界,取自订单发货仓库)' AFTER `location_id`,
    ADD INDEX `idx_warehouse` (`warehouse_id`);

-- order.warehouse_id 已存在但无索引，数据权限会每条查询都用它过滤
ALTER TABLE `order`
    ADD INDEX `idx_warehouse` (`warehouse_id`);

-- ============================================================================
-- 3. 【必须执行】角色初始化
--    不加这一步，存量角色全是 WAREHOUSE，而存量员工的 warehouse_id 又全是 NULL，
--    升级后管理员登录后任何列表都会是空（插件按 1 = 0 拒绝）。
-- ============================================================================
USE `jiyun-system`;

-- 先看清库里实际有哪些角色码，再决定把哪些提为 ALL
SELECT `id`, `role_code`, `role_name`, `data_scope` FROM `sys_role`;

-- 3.1 种子内置角色（role_code 必须与 com.jiyun.common.security.RoleCodes 完全一致，
--     否则 @SaCheckRole 会直接 403）。sys_role.id 没有自增，这里用 9001+ 避开雪花 id。
--     INSERT IGNORE：库里已有同 id 行时跳过，不会覆盖你现有的角色配置。
INSERT IGNORE INTO `sys_role` (`id`, `role_code`, `role_name`, `data_scope`, `remark`, `create_at`) VALUES
    (9001, 'admin',             '系统管理员', 'ALL',       '全部数据范围，可管理员工/角色/仓库/告警规则', NOW()),
    (9002, 'warehouse_manager', '仓管员',     'WAREHOUSE', '仅所属仓库的库存、分拣、包裹、工单',        NOW()),
    (9003, 'device_ops',        '设备运维',   'WAREHOUSE', '仅所属仓库的物联网设备、环境数据、告警',    NOW()),
    (9004, 'customer_service',  '客服',       'ALL',       '跨仓库处理客诉工单与订单审核',              NOW());

-- 3.2 把你已有的管理员工角色也提为 ALL（按第 3 节开头查出的真实 role_code 增删）
UPDATE `sys_role` SET `data_scope` = 'ALL'
 WHERE `role_code` IN ('admin', 'super_admin', 'sys_admin');

-- 3.3 仓管员/设备运维等一线岗位保持 WAREHOUSE，并把员工绑定到各自仓库
--     说明：wms_warehouse.manager_id 是原有的「负责人」字段，这里用它做一次初始绑定；
--     之后在「系统管理-员工」页面维护 sys_user.warehouse_id，两者不再自动同步。
UPDATE `sys_user` u
    JOIN `jiyun-warehourse`.`wms_warehouse` w ON w.`manager_id` = u.`id` AND w.`deleted` = 0
   SET u.`warehouse_id` = w.`id`
 WHERE u.`warehouse_id` IS NULL;

-- 3.4 确认没有「WAREHOUSE 范围但没绑仓库」的员工（这类员工登录后看不到任何隔离数据）
SELECT u.`id`, u.`username`, u.`warehouse_id`, r.`role_code`, r.`data_scope`
  FROM `sys_user` u
  LEFT JOIN `sys_user_role` ur ON ur.`user_id` = u.`id`
  LEFT JOIN `sys_role` r ON r.`id` = ur.`role_id`
 WHERE u.`is_delete` = 0 AND u.`warehouse_id` IS NULL;

-- 3.5 【重要】执行完本脚本后，所有已登录的员工必须重新登录。
--     数据范围是登录时写进 Sa-Token 会话的快照，旧 token 里没有这份快照，
--     数据权限插件遇到这种情况会直接报「登录凭证缺少数据范围信息，请重新登录」
--     而不是静默放行——这是刻意选择的失败方式。

-- ============================================================================
-- 4. 历史数据回填（可选，低峰执行；不回填则历史行仅 ALL 范围可见）
-- ============================================================================

-- 4.1 称重/分拣相关表：device_id → iot_device.warehouse_id
UPDATE `jiyun-warehourse`.`wms_inbound_record` t
    JOIN `jiyun-iot`.`iot_device` d ON d.`id` = t.`device_id`
   SET t.`warehouse_id` = d.`warehouse_id`
 WHERE t.`warehouse_id` IS NULL AND d.`warehouse_id` IS NOT NULL;

UPDATE `jiyun-warehourse`.`wms_sort_channel` t
    JOIN `jiyun-iot`.`iot_device` d ON d.`id` = t.`device_id`
   SET t.`warehouse_id` = d.`warehouse_id`
 WHERE t.`warehouse_id` IS NULL AND d.`warehouse_id` IS NOT NULL;

UPDATE `jiyun-warehourse`.`wms_sort_task` t
    JOIN `jiyun-iot`.`iot_device` d ON d.`id` = t.`device_id`
   SET t.`warehouse_id` = d.`warehouse_id`
 WHERE t.`warehouse_id` IS NULL AND d.`warehouse_id` IS NOT NULL;

-- 4.2 绩效：user_id → sys_user.warehouse_id
UPDATE `jiyun-warehourse`.`wms_performance` p
    JOIN `jiyun-system`.`sys_user` u ON u.`id` = p.`user_id`
   SET p.`warehouse_id` = u.`warehouse_id`
 WHERE p.`warehouse_id` IS NULL AND u.`warehouse_id` IS NOT NULL;

-- 4.3 包裹：同库取订单的发货仓库
UPDATE `oms_parcel` p
    JOIN `order` o ON o.`id` = p.`order_id`
   SET p.`warehouse_id` = o.`warehouse_id`
 WHERE p.`warehouse_id` IS NULL AND o.`warehouse_id` IS NOT NULL;

-- 4.4 工单：告警升级来的工单取告警的仓库；其余留空（总部级）
UPDATE `jiyun-system`.`work_order` w
    JOIN `jiyun-iot`.`alarm_record` a ON a.`id` = w.`alarm_id`
   SET w.`warehouse_id` = a.`warehouse_id`
 WHERE w.`warehouse_id` IS NULL AND a.`warehouse_id` IS NOT NULL;

-- ============================================================================
-- 5. 结果核对
-- ============================================================================
SELECT TABLE_SCHEMA, TABLE_NAME, COLUMN_NAME, COLUMN_TYPE, COLUMN_COMMENT
  FROM information_schema.COLUMNS
 WHERE COLUMN_NAME IN ('warehouse_id', 'data_scope', 'customer_id')
   AND TABLE_SCHEMA IN ('jiyun-system', 'jiyun-warehourse', 'jiyun-order', 'jiyun-iot')
 ORDER BY TABLE_SCHEMA, TABLE_NAME;
