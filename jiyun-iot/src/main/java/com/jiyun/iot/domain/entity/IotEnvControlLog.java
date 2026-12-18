package com.jiyun.iot.domain.entity;

import com.baomidou.mybatisplus.annotation.FieldFill;
import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.jiyun.iot.domain.enums.ControlType;
import lombok.Data;

import java.time.LocalDateTime;

/**
 * 环境联动控制日志(继电器/蜂鸣器动作记录)
 */
@Data
@TableName(value = "iot_env_control_log")
public class IotEnvControlLog {
	
	@TableId(value = "id", type = IdType.AUTO)
	private Long id;
	
	private Long deviceId;
	
	/**
	 * 触发的环境数据
	 */
	private Long envDataId;
	
	/**
	 * 1开排风扇 2关排风扇 3声光报警 4解除报警
	 */
	private ControlType controlType;
	
	/**
	 * 触发原因 如 温度>40℃
	 */
	private String triggerReason;
	
	/**
	 * 1执行成功 0失败
	 */
	private Boolean result;
	
	@TableField(fill = FieldFill.INSERT)
	private LocalDateTime createTime;
}
