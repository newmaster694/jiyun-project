package com.jiyun.iot.domain.dto;

import com.jiyun.common.annotation.CheckUnique;
import com.jiyun.common.annotation.Unique;
import com.jiyun.common.validation.RequestGroup;
import com.jiyun.iot.domain.entity.IotDevice;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

@CheckUnique(entity = IotDevice.class, groups = {RequestGroup.Insert.class, RequestGroup.Update.class},
		unique = @Unique(column = "deviceCode", msg = "设备编号已存在"))
public record DeviceDTO(Long id,
                        @NotBlank(message = "设备编号不能为空", groups = {RequestGroup.Insert.class, RequestGroup.Update.class})
                        @Size(max = 50, message = "设备编号最大支持50个字符", groups = {RequestGroup.Insert.class, RequestGroup.Update.class}) String deviceCode,
                        @NotBlank(message = "设备名称不能为空", groups = {RequestGroup.Insert.class, RequestGroup.Update.class})
                        @Size(max = 100, message = "设备名称最大支持100个字符", groups = {RequestGroup.Insert.class, RequestGroup.Update.class}) String deviceName,
                        @NotNull(message = "设备类型不能为空", groups = {RequestGroup.Insert.class, RequestGroup.Update.class}) Byte deviceType,
                        Long warehouseId,
                        @Size(max = 255, message = "安装位置最大支持255个字符", groups = {RequestGroup.Insert.class, RequestGroup.Update.class}) String locationDesc,
                        String mcuModel,
                        String firmwareVer,
                        String ipAddress,
                        String mqttClientId,
                        Byte runStatus,
                        String remark) {
}
