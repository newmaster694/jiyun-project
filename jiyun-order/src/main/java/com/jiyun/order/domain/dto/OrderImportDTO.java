package com.jiyun.order.domain.dto;

import com.alibaba.excel.annotation.ExcelProperty;
import lombok.Data;

import java.math.BigDecimal;

/**
 * 订单 Excel 导入行模型（任务书 2.4-(2)）：一行 = 一个订单 + 单包裹明细
 */
@Data
public class OrderImportDTO {
	
	@ExcelProperty("客户ID")
	private Long customerId;
	
	@ExcelProperty("仓库ID")
	private Long warehouseId;
	
	@ExcelProperty("收货人")
	private String receiverName;
	
	@ExcelProperty("收货电话")
	private String receiverPhone;
	
	@ExcelProperty("收货地址")
	private String receiverAddress;
	
	@ExcelProperty("收货地经度")
	private BigDecimal receiverLng;
	
	@ExcelProperty("收货地纬度")
	private BigDecimal receiverLat;
	
	@ExcelProperty("货品名称")
	private String goodsName;
	
	@ExcelProperty("品类")
	private String category;
	
	@ExcelProperty("申报重量(kg)")
	private BigDecimal declaredWeight;
	
	@ExcelProperty("订单金额")
	private BigDecimal totalAmount;
	
	@ExcelProperty("备注")
	private String remark;
}
