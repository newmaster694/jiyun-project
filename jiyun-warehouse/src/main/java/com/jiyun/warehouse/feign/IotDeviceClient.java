package com.jiyun.warehouse.feign;

import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;

/**
 * jiyun-iot 设备客户端：查设备所属仓库，用于给本服务的流水表回填数据归属。
 * <p>
 * 入库记录、分拣任务、分拣通道三张表原本只有 device_id，而 device→warehouse 的映射在
 * iot 库里；数据权限插件要按 warehouse_id 过滤，就必须在写入时把归属落成本地的列。
 */
@FeignClient(name = "jiyun-iot-service", contextId = "iotDeviceClient")
public interface IotDeviceClient {
	
	@GetMapping("/iot/device/internal/{deviceId}/warehouse")
	FeignResult<Long> deviceWarehouse(@PathVariable("deviceId") Long deviceId);
}
