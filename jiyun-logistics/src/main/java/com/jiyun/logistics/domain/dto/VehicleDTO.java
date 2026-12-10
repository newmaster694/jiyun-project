package com.jiyun.logistics.domain.dto;

import com.jiyun.common.annotation.CheckUnique;
import com.jiyun.logistics.common.RequestGroup;
import com.jiyun.logistics.domain.entity.LgtVehicle;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.math.BigDecimal;

@CheckUnique(entity = LgtVehicle.class, groups = {RequestGroup.Insert.class, RequestGroup.Update.class})
public record VehicleDTO(Long id,
                         @NotBlank(message = "车牌号不能为空", groups = {RequestGroup.Insert.class, RequestGroup.Update.class})
                         @Size(max = 20, message = "车牌号最大支持20个字符", groups = {RequestGroup.Insert.class, RequestGroup.Update.class}) String plateNo,
                         Byte vehicleType,
                         @NotNull(message = "最大载重不能为空", groups = {RequestGroup.Insert.class, RequestGroup.Update.class})
                         @DecimalMin(value = "0", message = "最大载重不能为负数", groups = {RequestGroup.Insert.class, RequestGroup.Update.class}) BigDecimal maxLoad,
                         @DecimalMin(value = "0", message = "最大容积不能为负数", groups = {RequestGroup.Insert.class, RequestGroup.Update.class}) BigDecimal maxVolume,
                         Long warehouseId,
                         Byte status) {
}
