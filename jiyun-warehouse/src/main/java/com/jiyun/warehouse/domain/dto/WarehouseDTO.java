package com.jiyun.warehouse.domain.dto;

import com.jiyun.common.annotation.CheckUnique;
import com.jiyun.common.annotation.Unique;
import com.jiyun.common.validation.RequestGroup;
import com.jiyun.warehouse.domain.entity.Warehouse;
import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

import java.math.BigDecimal;

@CheckUnique(entity = Warehouse.class, groups = {RequestGroup.Insert.class, RequestGroup.Update.class},
        unique = @Unique(column = "warehouseCode", msg = "仓库编码已存在"))
public record WarehouseDTO(Long id,
                           @NotBlank(message = "仓库编码不能为空", groups = {RequestGroup.Insert.class, RequestGroup.Update.class})
                           @Size(max = 50, message = "仓库编码最大支持50个字符", groups = {RequestGroup.Insert.class, RequestGroup.Update.class}) String warehouseCode,
                           @NotBlank(message = "仓库名称不能为空", groups = {RequestGroup.Insert.class, RequestGroup.Update.class})
                           @Size(max = 100, message = "仓库名称最大支持100个字符", groups = {RequestGroup.Insert.class, RequestGroup.Update.class}) String warehouseName,
                           @Size(max = 255, message = "仓库地址最大支持255个字符", groups = {RequestGroup.Insert.class, RequestGroup.Update.class}) String address,
                           @DecimalMin(value = "-180", message = "经度取值范围为[-180,180]", groups = {RequestGroup.Insert.class, RequestGroup.Update.class})
                           @DecimalMax(value = "180", message = "经度取值范围为[-180,180]", groups = {RequestGroup.Insert.class, RequestGroup.Update.class}) BigDecimal longitude,
                           @DecimalMin(value = "-90", message = "纬度取值范围为[-90,90]", groups = {RequestGroup.Insert.class, RequestGroup.Update.class})
                           @DecimalMax(value = "90", message = "纬度取值范围为[-90,90]", groups = {RequestGroup.Insert.class, RequestGroup.Update.class}) BigDecimal latitude,
                           Byte status) {
}
