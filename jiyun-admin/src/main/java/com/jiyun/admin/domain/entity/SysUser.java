package com.jiyun.admin.domain.entity;

import com.baomidou.mybatisplus.annotation.FieldFill;
import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.jiyun.common.annotation.Unique;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.experimental.Accessors;

import java.time.LocalDateTime;

/**
 * 系统用户表（员工）
 */
@Data
@AllArgsConstructor
@Accessors(chain = true)
public class SysUser {
    /**
     * 系统用户id
     */
    @TableId(value = "id", type = IdType.ASSIGN_ID)
    private Long id;

    /**
     * 登录用户名（唯一字段）
     */
    @Unique(msg = "用户名已被注册")
    private String username;

    /**
     * 登录密码（Bcrypt 加密）
     */
    private String passwordHash;

    /**
     * 真名
     */
    private String realName;

    /**
     * 身份证号码
     */
    @Unique(msg = "身份证号已被注册")
    private String idCard;

    /**
     * 手机号（唯一字段）
     */
    @Unique(msg = "手机号已被注册")
    private String phone;

    /**
     * 邮箱号（唯一字段）
     */
    @Unique(msg = "邮箱号已被注册")
    private String email;

    /**
     * 所属仓库（数据权限边界）。
     * 值是 jiyun-warehourse 库 wms_warehouse.id，跨库所以没有外键约束，
     * 删仓库时不会级联清空，需要在仓库管理里自行处理。
     */
    private Long warehouseId;

    /**
     * 创建时间
     */
    @TableField(fill = FieldFill.INSERT)
    private LocalDateTime createAt;

    /**
     * 更新时间
     */
    @TableField(fill = FieldFill.INSERT_UPDATE)
    private LocalDateTime updateAt;

    /**
     * 逻辑删除字段
     */
    private Boolean isDelete;
}