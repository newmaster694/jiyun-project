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
 * 系统用户表（员工）
 */
@Data
@AllArgsConstructor
@TableName(value = "sys_user")
public class SysUser {
    /**
     * 系统用户id
     */
    @TableId(value = "id", type = IdType.ASSIGN_ID)
    private Long id;

    /**
     * 登录用户名（唯一字段）
     */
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
    private String idCard;

    /**
     * 手机号（唯一字段）
     */
    private String phone;

    /**
     * 邮箱号（唯一字段）
     */
    private String email;

    /**
     * 创建时间
     */
    private LocalDateTime createAt;

    /**
     * 更新时间
     */
    private LocalDateTime updateAt;

    /**
     * 逻辑删除字段
     */
    private Boolean isDelete;
}