package com.jiyun.warehouse.domain.entity;

import com.baomidou.mybatisplus.annotation.FieldFill;
import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * 入库称重记录表(MQTT warehouse/inbound 上报落库)
 */
@Data
@TableName(value = "wms_inbound_record")
public class InboundRecord {
	
	@TableId(value = "id", type = IdType.AUTO)
	private Long id;
	
	/**
	 * 称重RFID设备
	 */
	private Long deviceId;
	
	/**
	 * 所属仓库（数据权限过滤列）。上报时按设备归属回填，设备未绑仓库时为空，
	 * 该条记录就只有 ALL 范围的角色可见。
	 */
	private Long warehouseId;
	
	/**
	 * 读取到的RFID标签
	 */
	private String rfidTag;
	
	/**
	 * 实测重量(kg)
	 */
	private BigDecimal weight;
	
	/**
	 * 匹配到的包裹(匹配失败为空)
	 */
	private Long parcelId;
	
	/**
	 * 匹配到的订单
	 */
	private Long orderId;
	
	/**
	 * 0未匹配 1匹配成功 2重量异常 3无此标签
	 */
	private Byte matchStatus;
	
	/**
	 * 与申报重量偏差%
	 */
	private BigDecimal weightDeviation;
	
	/**
	 * 设备端采集时间戳
	 */
	private LocalDateTime deviceTime;
	
	/**
	 * 云端入库时间
	 */
	@TableField(fill = FieldFill.INSERT)
	private LocalDateTime createTime;
}
