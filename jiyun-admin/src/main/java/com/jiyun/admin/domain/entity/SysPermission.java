package com.jiyun.admin.domain.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;

import java.time.LocalDateTime;
import java.util.Date;
import lombok.AllArgsConstructor;
import lombok.Data;

/**
 * 权限表
 */
@Data
@AllArgsConstructor
@TableName(value = "sys_permission")
public class SysPermission {
    /**
     * 权限id
     */
    @TableId(value = "id", type = IdType.ASSIGN_ID)
    private Long id;

    /**
     * 权限代码（例：sys_user:create）
     */
    private String perCode;

    /**
     * 权限名称（例：创建系统用户）
     */
    private String perName;

    /**
     * 备注
     */
    private String remark;

    /**
     * 创建时间
     */
    private LocalDateTime createAt;
}