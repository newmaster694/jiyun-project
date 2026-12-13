package com.jiyun.admin.domain.entity;

import com.baomidou.mybatisplus.annotation.FieldFill;
import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.jiyun.common.annotation.Unique;
import lombok.Data;
import lombok.experimental.Accessors;

import java.time.LocalDateTime;

/**
 * 系统用户表（员工 + 客户）
 * <p>
 * 客户不再是独立的一张表：它只是挂了「customer」角色的系统用户，
 * 所以身份证、所属仓库这类员工专属字段对客户留空即可。
 * <p>
 * 不要给这个类加 {@code @AllArgsConstructor} 而不配无参构造：MyBatis 找不到默认构造器时
 * 会改用「构造器自动映射」，按结果集列的位置顺序往构造参数上套，
 * 于是 {@code select(...)} 列投影直接报列数不匹配，列顺序变了还会静默错位赋值。
 */
@Data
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
     * 身份证号码（员工岗位必填，客户账号为空）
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
     * 删仓库时由仓库服务经 /sys/user/internal/unbind-warehouse 显式清空这一列。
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