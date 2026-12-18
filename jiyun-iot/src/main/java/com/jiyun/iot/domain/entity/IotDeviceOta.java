package com.jiyun.iot.domain.entity;

import com.baomidou.mybatisplus.annotation.FieldFill;
import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.jiyun.iot.domain.enums.OtaStatus;
import lombok.Data;

import java.time.LocalDateTime;

/**
 * 设备OTA升级记录表
 */
@Data
@TableName(value = "iot_device_ota")
public class IotDeviceOta {
	
	@TableId(value = "id", type = IdType.AUTO)
	private Long id;
	
	/**
	 * 设备ID
	 */
	private Long deviceId;
	
	/**
	 * 目标固件版本
	 */
	private String targetVer;
	
	/**
	 * 固件包地址
	 */
	private String firmwareUrl;
	
	/**
	 * 下发MQTT主题
	 */
	private String cmdTopic;
	
	/**
	 * 0待下发 1已下发 2升级中 3成功 4失败
	 */
	private OtaStatus status;
	
	/**
	 * 下发时间
	 */
	private LocalDateTime issuedAt;
	
	/**
	 * 完成时间
	 */
	private LocalDateTime finishedAt;
	
	private String failReason;
	
	/**
	 * 操作人
	 */
	private Long operatorId;
	
	@TableField(fill = FieldFill.INSERT)
	private LocalDateTime createTime;
	
	@TableField(fill = FieldFill.INSERT_UPDATE)
	private LocalDateTime updateTime;
}
