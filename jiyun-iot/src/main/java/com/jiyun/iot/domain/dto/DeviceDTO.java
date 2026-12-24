package com.jiyun.iot.domain.dto;

import com.jiyun.common.validation.RequestGroup;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record DeviceDTO(
		Long id,
		
		@NotBlank(message = "设备编号不能为空")
		@Size(max = 50, message = "设备编号最大支持50个字符")
		String deviceCode,
		
		@NotBlank(message = "设备名称不能为空")
		@Size(max = 100, message = "设备名称最大支持100个字符")
		String deviceName,
		
		@NotNull(message = "设备类型不能为空")
		Byte deviceType,
		
		Long warehouseId,
		
		@Size(max = 255, message = "安装位置最大支持255个字符")
		String locationDesc,
		
		String mcuModel,
		String firmwareVer,
		String ipAddress,
		String mqttClientId,
		Byte runStatus,
		String remark) {
}
