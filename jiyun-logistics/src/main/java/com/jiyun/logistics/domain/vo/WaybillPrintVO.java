package com.jiyun.logistics.domain.vo;

import lombok.Data;

import java.time.LocalDateTime;

/**
 * 面单打印/预览数据（收货人与货品信息由前端从订单服务聚合渲染）
 */
@Data
public class WaybillPrintVO {
	private Long id;
	private String waybillNo;
	private Long parcelId;
	private Long orderId;
	/**
	 * 二维码内容（AES加密），前端生成二维码图形
	 */
	private String qrContent;
	private String antiFakeCode;
	private LocalDateTime expireTime;
	private Integer printCount;
	private String pdfUrl;
}
