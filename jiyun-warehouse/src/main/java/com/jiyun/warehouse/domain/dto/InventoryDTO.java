package com.jiyun.warehouse.domain.dto;

import com.jiyun.common.validation.RequestGroup;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.math.BigDecimal;

public record InventoryDTO(Long id,
                           @NotNull(message = "库位不能为空", groups = {RequestGroup.Insert.class}) Long locationId,
                           @NotBlank(message = "SKU编码不能为空", groups = {RequestGroup.Insert.class})
                           @Size(max = 50, message = "SKU编码最大支持50个字符", groups = {RequestGroup.Insert.class, RequestGroup.Update.class}) String skuCode,
                           @NotBlank(message = "SKU名称不能为空", groups = {RequestGroup.Insert.class})
                           @Size(max = 100, message = "SKU名称最大支持100个字符", groups = {RequestGroup.Insert.class, RequestGroup.Update.class}) String skuName,
                           @Size(max = 50, message = "品类最大支持50个字符", groups = {RequestGroup.Insert.class, RequestGroup.Update.class}) String category,
                           @Min(value = 0, message = "库存数量不能为负数", groups = {RequestGroup.Insert.class}) Integer quantity,
                           @Min(value = 0, message = "安全库存不能为负数", groups = {RequestGroup.Insert.class, RequestGroup.Update.class}) Integer safetyStock,
                           @Size(max = 10, message = "单位最大支持10个字符", groups = {RequestGroup.Insert.class, RequestGroup.Update.class}) String unit,
                           BigDecimal totalWeight) {
}
