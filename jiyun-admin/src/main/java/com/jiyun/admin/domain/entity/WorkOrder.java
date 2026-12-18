package com.jiyun.admin.domain.entity;

import com.baomidou.mybatisplus.annotation.FieldFill;
import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.jiyun.admin.domain.enums.WorkOrderStatus;
import lombok.Data;

import java.time.LocalDateTime;

/**
 * 工单表(分配→处理→复核→关闭全流程)
 */
@Data
@TableName(value = "work_order")
public class WorkOrder {
    @TableId(value = "id", type = IdType.AUTO)
    private Long id;

    /**
     * 工单编号
     */
    private String orderNo;

    /**
     * 类型 1质检 2设备维修 3库存盘点 4客诉
     */
    private Byte woType;

    /**
     * 工单标题
     */
    private String title;

    /**
     * 异常描述
     */
    private String content;

    /**
     * 命中规则
     */
    private Long ruleId;

    /**
     * 关联告警
     */
    private Long alarmId;

    /**
     * 关联业务类型 ORDER/PARCEL/DEVICE/INVENTORY
     */
    private String bizType;

    /**
     * 关联业务ID
     */
    private Long bizId;

    /**
     * 发起客户ID（sys_user.id，客户自助提交的客诉工单专用，员工建单为空）
     */
    private Long customerId;

    /**
     * 相关仓库ID，数据权限的过滤列。
     * 为空表示总部级工单，只有 ALL 范围的角色（管理员、客服）能看到。
     */
    private Long warehouseId;

    /**
     * 1高 2中 3低
     */
    private Byte priority;

    /**
     * 流程状态 0待分配 1待处理 2处理中 3待复核 4已完成 5已关闭 6已驳回
     */
    private WorkOrderStatus status;

    /**
     * 处理人
     */
    private Long assigneeId;

    /**
     * 分配时间
     */
    private LocalDateTime assignedAt;

    /**
     * 处理时限
     */
    private LocalDateTime deadline;

    /**
     * 完成时间
     */
    private LocalDateTime finishedAt;

    /**
     * 复核人
     */
    private Long reviewerId;

    /**
     * 复核时间
     */
    private LocalDateTime reviewTime;

    /**
     * 复核意见
     */
    private String reviewRemark;

    /**
     * 创建人(系统自动为空)
     */
    private Long creatorId;

    @TableField(fill = FieldFill.INSERT)
    private LocalDateTime createAt;

    @TableField(fill = FieldFill.INSERT_UPDATE)
    private LocalDateTime updateAt;

    private Boolean isDelete;
}
