package com.jiyun.order.domain.dto;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Size;

import java.math.BigDecimal;

/**
 * 下单时随单创建的包裹明细
 */
public record OrderItemDTO(@Size(max = 100, message = "货品名称最大支持100个字符") String goodsName,
                           @Size(max = 50, message = "品类最大支持50个字符") String category,
                           @DecimalMin(value = "0", message = "申报重量不能为负数") BigDecimal declaredWeight,
                           @Size(max = 64, message = "RFID标签最大支持64个字符") String rfidTag) {
}
