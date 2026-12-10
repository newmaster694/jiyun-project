package com.jiyun.logistics.domain.entity;

import com.baomidou.mybatisplus.annotation.FieldFill;
import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

/**
 * 电子面单表
 */
@Data
@TableName(value = "lgt_waybill")
public class LgtWaybill {
	
	@TableId(value = "id", type = IdType.AUTO)
	private Long id;
	
	/**
	 * 面单号
	 */
	private String waybillNo;
	
	/**
	 * 包裹
	 */
	private Long parcelId;
	
	/**
	 * 订单
	 */
	private Long orderId;
	
	/**
	 * 生成的面单PDF地址(预留，当前由前端按预览数据渲染)
	 */
	private String pdfUrl;
	
	/**
	 * 二维码内容(AES加密的包裹ID+时间戳)
	 */
	private String qrContent;
	
	/**
	 * 防伪码
	 */
	private String antiFakeCode;
	
	/**
	 * OLED显示设备(下发目标)
	 */
	private Long oledDeviceId;
	
	/**
	 * 0未下发 1已下发 2显示确认
	 */
	private Byte oledPushStatus;
	
	/**
	 * 打印次数
	 */
	private Integer printCount;
	
	/**
	 * 防伪码过期时间
	 */
	private LocalDateTime expireTime;
	
	@TableField(fill = FieldFill.INSERT)
	private LocalDateTime createTime;
	
	@TableField(fill = FieldFill.INSERT_UPDATE)
	private LocalDateTime updateTime;
	
	private Boolean deleted;
}
