package com.jiyun.iot.service.iot;

import com.jiyun.common.model.PageResult;
import com.jiyun.iot.domain.dto.DeviceDTO;
import com.jiyun.iot.domain.dto.DeviceHeartbeatDTO;
import com.jiyun.iot.domain.dto.QueryDeviceDTO;
import com.jiyun.iot.domain.entity.IotDevice;

import java.util.List;

/**
 * IoT 设备接入与管理（任务书 2.6-(2)）
 */
public interface IotDeviceService {
	
	void createDevice(DeviceDTO deviceDTO);
	
	void updateDevice(DeviceDTO deviceDTO);
	
	void removeDevices(List<Long> ids);
	
	PageResult<IotDevice> getDevicePage(Integer number, Integer limit, QueryDeviceDTO condition);
	
	IotDevice getDeviceDetails(Long id);
	
	/**
	 * 设备所属仓库id，供其它服务回填数据归属；设备不存在或未绑仓库返回 null
	 */
	Long getDeviceWarehouseId(Long id);
	
	/**
	 * 变更运行状态（1正常 2故障 3维护）
	 */
	void changeRunStatus(Long id, Byte runStatus);
	
	/**
	 * 设备心跳：置为在线并刷新最后在线时间
	 */
	void heartbeat(DeviceHeartbeatDTO deviceHeartbeatDTO);
}
