package com.jiyun.admin.domain.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.jiyun.admin.domain.enums.OperationType;
import lombok.Data;

import java.time.LocalDateTime;

/**
 * 操作日志表(审计追溯)
 */
@Data
@TableName(value = "sys_oper_log")
public class SysOperLog {
	
	@TableId(value = "id", type = IdType.AUTO)
	private Long id;
	
	/**
	 * 操作人ID
	 */
	private Long userId;
	
	/**
	 * 操作人登录名(冗余)
	 */
	private String username;
	
	/**
	 * 业务模块
	 */
	private String module;
	
	/**
	 * 操作类型 CREATE/UPDATE/DELETE/LOGIN/EXPORT...
	 */
	private OperationType operType;
	
	/**
	 * 操作描述
	 */
	private String operContent;
	
	/**
	 * 请求方法
	 */
	private String method;
	
	/**
	 * 请求URL
	 */
	private String requestUrl;
	
	/**
	 * 请求参数(JSON)
	 */
	private String requestParam;
	
	/**
	 * 操作IP
	 */
	private String ip;
	
	/**
	 * 1成功 0失败
	 */
	private Boolean status;
	
	/**
	 * 失败原因
	 */
	private String errorMsg;
	
	/**
	 * 由数据库默认值 CURRENT_TIMESTAMP 填充
	 */
	private LocalDateTime createTime;
}
