package com.jiyun.warehouse.domain.entity;

import com.baomidou.mybatisplus.annotation.FieldFill;
import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

/**
 * 分拣通道表
 */
@Data
@TableName(value = "wms_sort_channel")
public class SortChannel {
	
	@TableId(value = "id", type = IdType.AUTO)
	private Long id;
	
	/**
	 * 分拣执行设备(STM32)
	 */
	private Long deviceId;
	
	/**
	 * 所属仓库（数据权限过滤列，建档时按设备归属回填）
	 */
	private Long warehouseId;
	
	/**
	 * 通道号 1/2/3(对应舵机)
	 */
	private Byte channelNo;
	
	/**
	 * 通道名称
	 */
	private String channelName;
	
	/**
	 * 分拣规则:目的地/品类匹配说明
	 */
	private String destRule;
	
	/**
	 * 1可用 0停用
	 */
	private Byte status;
	
	@TableField(fill = FieldFill.INSERT)
	private LocalDateTime createTime;
	
	@TableField(fill = FieldFill.INSERT_UPDATE)
	private LocalDateTime updateTime;
	
	private Boolean deleted;
}
