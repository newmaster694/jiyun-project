package com.jiyun.warehouse.domain.entity;

import com.baomidou.mybatisplus.annotation.FieldFill;
import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

/**
 * 分拣任务表(队列管理+进度看板数据源)
 */
@Data
@TableName(value = "wms_sort_task")
public class SortTask {
	
	@TableId(value = "id", type = IdType.AUTO)
	private Long id;
	
	/**
	 * 任务编号
	 */
	private String taskNo;
	
	/**
	 * 包裹
	 */
	private Long parcelId;
	
	/**
	 * 分拣设备
	 */
	private Long deviceId;
	
	/**
	 * 所属仓库（数据权限过滤列，建任务时按设备归属回填）
	 */
	private Long warehouseId;
	
	/**
	 * 目标通道
	 */
	private Byte channelNo;
	
	/**
	 * 下发主题 sort/cmd/{deviceId}
	 */
	private String cmdTopic;
	
	/**
	 * 下发指令内容(JSON)
	 */
	private String cmdPayload;
	
	/**
	 * 0排队中 1已下发 2执行中 3成功 4卡货 5人工介入 6取消
	 */
	private Byte status;
	
	/**
	 * 指令下发时间
	 */
	private LocalDateTime issuedAt;
	
	/**
	 * 完成时间(红外确认)
	 */
	private LocalDateTime finishedAt;
	
	/**
	 * 回报主题 sort/result/{deviceId}
	 */
	private String resultTopic;
	
	/**
	 * 失败/卡货原因
	 */
	private String failReason;
	
	/**
	 * 人工介入操作人
	 */
	private Long interveneUserId;
	
	@TableField(fill = FieldFill.INSERT)
	private LocalDateTime createTime;
	
	@TableField(fill = FieldFill.INSERT_UPDATE)
	private LocalDateTime updateTime;
}
