package com.jiyun.iot.domain.entity;

import com.baomidou.mybatisplus.annotation.FieldFill;
import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * 环境监测数据表(MQTT warehouse/env/{nodeId}，5s周期上报)
 */
@Data
@TableName(value = "iot_env_data")
public class IotEnvData {
	
	@TableId(value = "id", type = IdType.AUTO)
	private Long id;
	
	/**
	 * 环境监测节点
	 */
	private Long deviceId;
	
	/**
	 * 仓库(冗余,便于大屏聚合)
	 */
	private Long warehouseId;
	
	/**
	 * 温度℃(DHT11)
	 */
	private BigDecimal temperature;
	
	/**
	 * 湿度%(DHT11)
	 */
	private BigDecimal humidity;
	
	/**
	 * 烟雾/可燃气体浓度ppm(MQ-2)
	 */
	private Integer smoke;
	
	/**
	 * 光照lux(BH1750)
	 */
	private Integer light;
	
	/**
	 * 0正常 1异常上报
	 */
	private Boolean abnormal;
	
	/**
	 * 设备采集时间
	 */
	private LocalDateTime deviceTime;
	
	@TableField(fill = FieldFill.INSERT)
	private LocalDateTime createTime;
}
