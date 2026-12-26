package com.jiyun.iot.service.iot;

import com.jiyun.common.model.PageResult;
import com.jiyun.iot.domain.dto.OtaCreateDTO;
import com.jiyun.iot.domain.dto.OtaReportDTO;
import com.jiyun.iot.domain.dto.QueryOtaDTO;
import com.jiyun.iot.domain.entity.IotDeviceOta;

/**
 * 设备 OTA 远程升级（任务书 2.6-(2)：远程下发指令）
 */
public interface IotDeviceOtaService {
	
	/**
	 * 创建升级记录（待下发）
	 *
	 * @return 新记录id
	 */
	Long createOta(OtaCreateDTO otaCreateDTO);
	
	/**
	 * 下发升级指令（MQTT ota/cmd/{deviceId}），未启用 MQTT 时拒绝下发
	 */
	void issueOta(Long id);
	
	/**
	 * 设备回报升级进度（2升级中 3成功 4失败），成功时同步设备固件版本
	 */
	void report(OtaReportDTO otaReportDTO);
	
	PageResult<IotDeviceOta> getOtaPage(Integer number, Integer limit, QueryOtaDTO condition);
	
	IotDeviceOta getOtaDetails(Long id);
}
