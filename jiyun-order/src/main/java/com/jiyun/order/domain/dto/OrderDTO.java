package com.jiyun.order.domain.dto;

import com.jiyun.common.validation.RequestGroup;
import jakarta.validation.Valid;
import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

import java.math.BigDecimal;
import java.util.List;

/**
 * 管理端创建/更新订单入参
 */
public record OrderDTO(Long id,
                       @NotNull(message = "客户id不能为空", groups = RequestGroup.Insert.class) Long customerId,
                       Long warehouseId,
                       @NotBlank(message = "收货人不能为空", groups = {RequestGroup.Insert.class, RequestGroup.Update.class})
                       @Size(max = 50, message = "收货人最大支持50个字符", groups = {RequestGroup.Insert.class, RequestGroup.Update.class}) String receiverName,
                       @NotBlank(message = "收货电话不能为空", groups = {RequestGroup.Insert.class, RequestGroup.Update.class})
                       @Pattern(regexp = "1[3-9]\\d{9}", message = "收货电话格式不正确", groups = {RequestGroup.Insert.class, RequestGroup.Update.class}) String receiverPhone,
                       @NotBlank(message = "收货地址不能为空", groups = {RequestGroup.Insert.class, RequestGroup.Update.class})
                       @Size(max = 255, message = "收货地址最大支持255个字符", groups = {RequestGroup.Insert.class, RequestGroup.Update.class}) String receiverAddress,
                       @DecimalMin(value = "-180", message = "经度取值范围为[-180,180]", groups = {RequestGroup.Insert.class, RequestGroup.Update.class})
                       @DecimalMax(value = "180", message = "经度取值范围为[-180,180]", groups = {RequestGroup.Insert.class, RequestGroup.Update.class}) BigDecimal receiverLng,
                       @DecimalMin(value = "-90", message = "纬度取值范围为[-90,90]", groups = {RequestGroup.Insert.class, RequestGroup.Update.class})
                       @DecimalMax(value = "90", message = "纬度取值范围为[-90,90]", groups = {RequestGroup.Insert.class, RequestGroup.Update.class}) BigDecimal receiverLat,
                       @DecimalMin(value = "0", message = "申报总重量不能为负数", groups = {RequestGroup.Insert.class, RequestGroup.Update.class}) BigDecimal declaredWeight,
                       @DecimalMin(value = "0", message = "订单金额不能为负数", groups = {RequestGroup.Insert.class, RequestGroup.Update.class}) BigDecimal totalAmount,
                       @Size(max = 255, message = "备注最大支持255个字符", groups = {RequestGroup.Insert.class, RequestGroup.Update.class}) String remark,
                       @Valid List<OrderItemDTO> items) {
}
