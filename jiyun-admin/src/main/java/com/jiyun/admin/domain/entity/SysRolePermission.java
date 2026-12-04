package com.jiyun.admin.domain.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.AllArgsConstructor;
import lombok.Data;

/**
 * 系统角色-权限关联表
 */
@Data
@AllArgsConstructor
@TableName(value = "sys_role_permission")
public class SysRolePermission {
    
    /**
     * 角色id
     */
    private Long roleId;
    
    /**
     * 权限id
     */
    private Long perId;
}