package com.jiyun.logistics.domain.entity;

import com.baomidou.mybatisplus.annotation.FieldFill;
import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

/**
 * 物流轨迹表(入库→称重→分拣→出库→运输→签收)
 */
@Data
@TableName(value = "lgt_track")
public class LgtTrack {
	
	@TableId(value = "id", type = IdType.AUTO)
	private Long id;
	
	/**
	 * 包裹
	 */
	private Long parcelId;
	
	/**
	 * 订单(冗余便于查询)
	 */
	private Long orderId;
	
	/**
	 * 节点 INBOUND/WEIGH/SORT/OUTBOUND/TRANSPORT/SIGN
	 */
	private String node;
	
	/**
	 * 节点描述
	 */
	private String nodeDesc;
	
	/**
	 * 发生仓库
	 */
	private Long warehouseId;
	
	/**
	 * 采集设备(人工操作为空)
	 */
	private Long deviceId;
	
	/**
	 * 操作人(设备自动为空)
	 */
	private Long operatorId;
	
	/**
	 * 操作人姓名(冗余)
	 */
	private String operatorName;
	
	/**
	 * 地点/位置描述
	 */
	private String locationDesc;
	
	/**
	 * 节点发生时间
	 */
	private LocalDateTime trackTime;
	
	@TableField(fill = FieldFill.INSERT)
	private LocalDateTime createTime;
}
