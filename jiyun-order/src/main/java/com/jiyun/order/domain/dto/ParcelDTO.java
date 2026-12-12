package com.jiyun.order.domain.dto;

import com.jiyun.common.validation.RequestGroup;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.math.BigDecimal;

/**
 * 管理端包裹建档入参（RFID 可后补绑定）
 */
public record ParcelDTO(Long id,
                        @NotNull(message = "所属订单不能为空", groups = RequestGroup.Insert.class) Long orderId,
                        @Size(max = 64, message = "RFID标签最大支持64个字符", groups = {RequestGroup.Insert.class, RequestGroup.Update.class}) String rfidTag,
                        @DecimalMin(value = "0", message = "申报重量不能为负数", groups = {RequestGroup.Insert.class, RequestGroup.Update.class}) BigDecimal declaredWeight,
                        @Size(max = 100, message = "货品名称最大支持100个字符", groups = {RequestGroup.Insert.class, RequestGroup.Update.class}) String goodsName,
                        @Size(max = 50, message = "品类最大支持50个字符", groups = {RequestGroup.Insert.class, RequestGroup.Update.class}) String category) {
}
