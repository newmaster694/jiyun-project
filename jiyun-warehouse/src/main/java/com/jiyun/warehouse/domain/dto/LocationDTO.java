package com.jiyun.warehouse.domain.dto;

import com.jiyun.common.validation.RequestGroup;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.math.BigDecimal;

public record LocationDTO(Long id,
                          @NotNull(message = "所属仓库不能为空", groups = {RequestGroup.Insert.class, RequestGroup.Update.class}) Long warehouseId,
                          @NotBlank(message = "库位编码不能为空", groups = {RequestGroup.Insert.class, RequestGroup.Update.class})
                          @Size(max = 50, message = "库位编码最大支持50个字符", groups = {RequestGroup.Insert.class, RequestGroup.Update.class}) String locationCode,
                          @NotBlank(message = "库区不能为空", groups = {RequestGroup.Insert.class, RequestGroup.Update.class})
                          @Size(max = 10, message = "库区最大支持10个字符", groups = {RequestGroup.Insert.class, RequestGroup.Update.class}) String area,
                          @NotBlank(message = "架号不能为空", groups = {RequestGroup.Insert.class, RequestGroup.Update.class}) String rack,
                          @NotBlank(message = "层号不能为空", groups = {RequestGroup.Insert.class, RequestGroup.Update.class}) String layer,
                          @DecimalMin(value = "0", message = "容量不能为负数", groups = {RequestGroup.Insert.class, RequestGroup.Update.class}) BigDecimal capacity,
                          Byte status) {
}
