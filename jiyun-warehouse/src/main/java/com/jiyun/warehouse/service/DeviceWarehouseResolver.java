package com.jiyun.warehouse.service;

import com.jiyun.warehouse.feign.FeignResult;
import com.jiyun.warehouse.feign.IotDeviceClient;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

/**
 * 设备所属仓库解析器。
 * <p>
 * 刻意降级为 null 而不是抛异常：入库上报、分拣建档这些链路的业务事实比归属标签重要，
 * 因为 iot 服务不可用就把设备上报的数据丢掉，代价远大于那条行暂时只有管理员可见。
 */
@Slf4j
@RequiredArgsConstructor
@Component
public class DeviceWarehouseResolver {
	
	private final IotDeviceClient iotDeviceClient;
	
	/**
	 * @return 设备所属仓库id；设备未传、未绑仓库或 iot 服务不可用时返回 null
	 */
	public Long resolve(Long deviceId) {
		if (deviceId == null) {
			return null;
		}
		try {
			FeignResult<Long> result = iotDeviceClient.deviceWarehouse(deviceId);
			if (result == null || !result.isSuccess()) {
				log.warn("查询设备 {} 所属仓库无有效响应：{}", deviceId, result);
				return null;
			}
			return result.data();
		} catch (Exception e) {
			log.warn("查询设备 {} 所属仓库失败（iot 服务不可用），本条记录不带仓库归属", deviceId, e);
			return null;
		}
	}
}
