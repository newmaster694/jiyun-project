package com.jiyun.iot.domain.entity;

import com.baomidou.mybatisplus.annotation.FieldFill;
import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.jiyun.common.annotation.Unique;
import com.jiyun.iot.domain.enums.DeviceRunStatus;
import com.jiyun.iot.domain.enums.DeviceType;
import lombok.Data;

import java.time.LocalDateTime;

/**
 * IoT设备表(STM32节点登记)
 */
@Data
@TableName(value = "iot_device")
public class IotDevice {
	
	@TableId(value = "id", type = IdType.AUTO)
	private Long id;
	
	/**
	 * 设备编号 如 DEV-001
	 */
	@Unique(msg = "设备编号已存在")
	private String deviceCode;
	
	/**
	 * 设备名称
	 */
	private String deviceName;
	
	/**
	 * 类型 1环境监测 2称重RFID 3分拣执行 4路径按键 5串口终端 6OLED面单
	 */
	private DeviceType deviceType;
	
	/**
	 * 所属仓库ID
	 */
	private Long warehouseId;
	
	/**
	 * 安装位置描述
	 */
	private String locationDesc;
	
	/**
	 * MCU型号 STM32F103/F407
	 */
	private String mcuModel;
	
	/**
	 * 当前固件版本
	 */
	private String firmwareVer;
	
	/**
	 * IP地址
	 */
	private String ipAddress;
	
	/**
	 * MQTT ClientId
	 */
	private String mqttClientId;
	
	/**
	 * 0离线 1在线
	 */
	private Byte onlineStatus;
	
	/**
	 * 最后在线时间
	 */
	private LocalDateTime lastOnlineAt;
	
	/**
	 * 运行状态 1正常 2故障 3维护
	 */
	private DeviceRunStatus runStatus;
	
	private String remark;
	
	@TableField(fill = FieldFill.INSERT)
	private LocalDateTime createTime;
	
	@TableField(fill = FieldFill.INSERT_UPDATE)
	private LocalDateTime updateTime;
	
	private Boolean deleted;
}
