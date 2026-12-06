package com.jiyun.admin.domain.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;

import java.time.LocalDateTime;
import java.util.Date;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import lombok.experimental.Accessors;

/**
 * 系统操作记录表
 */
@AllArgsConstructor
@Builder
@Data
public class SysOperLog {
    /**
     * 操作记录id
     */
    @TableId(value = "id", type = IdType.ASSIGN_ID)
    private Long id;

    /**
     * 操作人id
     */
    private Long userId;

    /**
     * 操作用户名（冗余）
     */
    private String username;

    /**
     * 业务模块
     */
    private String module;

    /**
     * 操作记录描述
     */
    private String desc;

    /**
     * 操作结果（0失败 1成功）
     */
    private Boolean status;
    
    private String errorMsg;

    /**
     * 创建时间
     */
    private LocalDateTime createAt;
}