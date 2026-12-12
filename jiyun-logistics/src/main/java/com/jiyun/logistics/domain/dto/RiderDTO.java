package com.jiyun.logistics.domain.dto;

import com.jiyun.common.validation.RequestGroup;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public record RiderDTO(Long id,
                       Long userId,
                       @NotBlank(message = "骑手姓名不能为空", groups = {RequestGroup.Insert.class, RequestGroup.Update.class})
                       @Size(max = 50, message = "骑手姓名最大支持50个字符", groups = {RequestGroup.Insert.class, RequestGroup.Update.class}) String riderName,
                       @NotBlank(message = "手机号不能为空", groups = {RequestGroup.Insert.class, RequestGroup.Update.class})
                       @Pattern(regexp = "1[3-9]\\d{9}", message = "手机号格式不正确", groups = {RequestGroup.Insert.class, RequestGroup.Update.class}) String phone,
                       Long vehicleId,
                       Long warehouseId,
                       Byte workStatus) {
}
