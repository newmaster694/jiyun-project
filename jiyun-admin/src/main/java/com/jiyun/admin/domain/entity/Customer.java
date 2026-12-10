package com.jiyun.admin.domain.entity;

import com.baomidou.mybatisplus.annotation.FieldFill;
import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.jiyun.common.annotation.Unique;
import lombok.Data;

import java.time.LocalDate;
import java.time.LocalDateTime;

/**
 * 客户表
 */
@Data
@TableName(value = "customer")
public class Customer {
    /**
     * 客户id
     */
    @TableId(value = "id", type = IdType.ASSIGN_ID)
    private Long id;

    /**
     * 用户名
     */
    @Unique(msg = "用户名已被注册")
    private String username;

    /**
     * 登录密码（Bcrypt加密）
     */
    private String passwordHash;

    /**
     * 手机号
     */
    @Unique(msg = "手机号已被注册")
    private String phone;

    /**
     * 邮箱号
     */
    @Unique(msg = "邮箱号已被注册")
    private String email;

    /**
     * 微信登录唯一ID（Oauth2）
     */
    @Unique(msg = "该微信已绑定其他账号")
    private String wechatUnionid;

    /**
     * 角色（枚举值：个人、学生、商家），创建账号时默认为个人
     */
    private String role;

    /**
     * 用户头像URL，默认为空（默认头像）
     */
    private String avatar;

    /**
     * 生日（折扣优惠）
     */
    private LocalDate birthday;

    /**
     * 备注
     */
    private String remark;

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
     * 逻辑删除字段（false表示未删除；true表示已删除）
     */
    private Boolean isDelete;
}
