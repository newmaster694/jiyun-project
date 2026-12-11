package com.jiyun.warehouse.domain.entity;

import com.baomidou.mybatisplus.annotation.FieldFill;
import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

/**
 * 绩效统计表(排行榜/趋势图数据源)
 */
@Data
@TableName(value = "wms_performance")
public class Performance {
	
	@TableId(value = "id", type = IdType.AUTO)
	private Long id;
	
	/**
	 * 仓管员
	 */
	private Long userId;
	
	/**
	 * 所属仓库（数据权限过滤列，统计写入时按操作会话回填，取不到时为空）
	 */
	private Long warehouseId;
	
	/**
	 * 统计日期
	 */
	private LocalDate statDate;
	
	/**
	 * 统计小时(0-23,空=全天汇总)
	 */
	private Byte statHour;
	
	/**
	 * 拣货量
	 */
	private Integer pickCount;
	
	/**
	 * 分拣量
	 */
	private Integer sortCount;
	
	/**
	 * 分拣正确数
	 */
	private Integer sortCorrect;
	
	/**
	 * 分拣准确率%
	 */
	private BigDecimal sortAccuracy;
	
	/**
	 * 入库操作量
	 */
	private Integer inboundCount;
	
	/**
	 * 平均响应时长(秒)
	 */
	private Integer avgResponseSec;
	
	/**
	 * 绩效得分
	 */
	private BigDecimal score;
	
	@TableField(fill = FieldFill.INSERT)
	private LocalDateTime createTime;
	
	@TableField(fill = FieldFill.INSERT_UPDATE)
	private LocalDateTime updateTime;
}
