package com.jiyun.warehouse.domain.entity;

import com.baomidou.mybatisplus.annotation.FieldFill;
import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

/**
 * 出入库流水表
 */
@Data
@TableName(value = "wms_stock_record")
public class WmsStockRecord {
	
	@TableId(value = "id", type = IdType.AUTO)
	private Long id;
	
	private Long warehouseId;
	
	/**
	 * 库位
	 */
	private Long locationId;
	
	private String skuCode;
	
	/**
	 * 关联包裹
	 */
	private Long parcelId;
	
	/**
	 * 1入库 2出库 3移库 4盘点调整
	 */
	private Byte type;
	
	/**
	 * 数量(出入库为正数,方向由type决定)
	 */
	private Integer quantity;
	
	/**
	 * 变动前库存
	 */
	private Integer beforeQty;
	
	/**
	 * 变动后库存
	 */
	private Integer afterQty;
	
	/**
	 * 操作人(设备自动操作时为空)
	 */
	private Long operatorId;
	
	/**
	 * 来源设备
	 */
	private Long deviceId;
	
	private String remark;
	
	@TableField(fill = FieldFill.INSERT)
	private LocalDateTime createTime;
}
