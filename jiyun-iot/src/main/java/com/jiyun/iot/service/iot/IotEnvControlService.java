package com.jiyun.iot.service.iot;

import com.jiyun.common.model.PageResult;
import com.jiyun.iot.domain.dto.QueryControlLogDTO;
import com.jiyun.iot.domain.entity.IotEnvControlLog;
import com.jiyun.iot.domain.enums.ControlType;

/**
 * 环境联动控制（任务书 2.1-(3)：超阈值开排风扇/声光报警，处理完解除报警）
 */
public interface IotEnvControlService {
	
	/**
	 * 执行联动控制：MQTT 下发控制指令并记录日志
	 *
	 * @return 指令是否真实下发成功（MQTT 未启用为 false）
	 */
	boolean executeControl(Long deviceId, Long envDataId, ControlType controlType, String triggerReason);
	
	/**
	 * 分页查询控制日志
	 */
	PageResult<IotEnvControlLog> getLogPage(Integer number, Integer limit, QueryControlLogDTO condition);
}
