package com.jiyun.iot.service.iot;

import com.jiyun.common.model.PageResult;
import com.jiyun.iot.domain.dto.EnvReportDTO;
import com.jiyun.iot.domain.dto.QueryEnvDataDTO;
import com.jiyun.iot.domain.entity.IotEnvData;

import java.util.List;

/**
 * 仓库环境监测（任务书 2.1：数据采集、实时展示、历史查询）
 */
public interface IotEnvDataService {
	
	/**
	 * 环境数据上报落库，同时刷新设备在线状态并触发告警评估
	 *
	 * @return 新记录id
	 */
	Long report(EnvReportDTO envReportDTO);
	
	/**
	 * 每个监测节点的最新一条数据（实时大屏数据源）
	 */
	List<IotEnvData> getLatestByWarehouse(Long warehouseId);
	
	/**
	 * 历史数据分页查询（按仓库/设备/时间段）
	 */
	PageResult<IotEnvData> getEnvPage(Integer number, Integer limit, QueryEnvDataDTO condition);
}
