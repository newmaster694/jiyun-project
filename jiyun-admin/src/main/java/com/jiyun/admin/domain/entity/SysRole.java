package com.jiyun.admin.domain.entity;

import com.baomidou.mybatisplus.annotation.FieldFill;
import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.jiyun.common.annotation.CheckUnique;
import com.jiyun.common.annotation.Unique;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

/**
 * 角色表
 */
@CheckUnique(entity = SysRole.class)
@Data
@AllArgsConstructor
@NoArgsConstructor
public class SysRole {
    /**
     * 角色id
     */
    @TableId(value = "id", type = IdType.ASSIGN_ID)
    private Long id;

    /**
     * 角色代码（例：admin）
     */
    @Unique(msg = "角色代码已被注册")
    private String roleCode;

    /**
     * 角色名（例：管理员）
     */
    private String roleName;

    /**
     * 备注
     */
    private String remark;

    /**
     * 创建时间
     */
    @TableField(fill = FieldFill.INSERT)
    private LocalDateTime createAt;
}