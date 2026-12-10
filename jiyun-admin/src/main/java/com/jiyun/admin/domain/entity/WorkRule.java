package com.jiyun.admin.domain.entity;

import com.baomidou.mybatisplus.annotation.FieldFill;
import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

/**
 * 异常工单规则表(规则引擎条件配置)
 */
@Data
@TableName(value = "work_rule")
public class WorkRule {
    @TableId(value = "id", type = IdType.AUTO)
    private Long id;

    /**
     * 规则名 如 质检工单规则
     */
    private String ruleName;

    /**
     * 条件表达式 如 weight_deviation>10 && temperature>40
     */
    private String conditionExpr;

    /**
     * 工单类型 1质检 2设备维修 3库存盘点 4客诉
     */
    private Byte woType;

    /**
     * 优先级 1高 2中 3低
     */
    private Byte priority;

    /**
     * 自动分配角色(如 OPS)
     */
    private String autoAssignRole;

    /**
     * 是否触发STM32串口打印异常标签
     */
    private Boolean printLabel;

    private Boolean enabled;

    @TableField(fill = FieldFill.INSERT)
    private LocalDateTime createAt;

    @TableField(fill = FieldFill.INSERT_UPDATE)
    private LocalDateTime updateAt;

    private Boolean isDelete;
}
