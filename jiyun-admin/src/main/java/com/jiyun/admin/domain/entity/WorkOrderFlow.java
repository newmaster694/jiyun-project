package com.jiyun.admin.domain.entity;

import com.baomidou.mybatisplus.annotation.FieldFill;
import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.jiyun.admin.domain.enums.WorkOrderAction;
import com.jiyun.admin.domain.enums.WorkOrderStatus;
import lombok.Data;

import java.time.LocalDateTime;

/**
 * 工单流转记录表(工作流轨迹)
 */
@Data
@TableName(value = "work_order_flow")
public class WorkOrderFlow {
    @TableId(value = "id", type = IdType.AUTO)
    private Long id;

    private Long woId;

    /**
     * 动作 CREATE/ASSIGN/PROCESS/SUBMIT/REVIEW_PASS/REVIEW_REJECT/CLOSE
     */
    private WorkOrderAction action;

    /**
     * 原状态
     */
    private WorkOrderStatus fromStatus;

    /**
     * 新状态
     */
    private WorkOrderStatus toStatus;

    /**
     * 操作人
     */
    private Long operatorId;

    /**
     * 操作人姓名(冗余)
     */
    private String operatorName;

    /**
     * 处理说明
     */
    private String remark;

    @TableField(fill = FieldFill.INSERT)
    private LocalDateTime createAt;
}
