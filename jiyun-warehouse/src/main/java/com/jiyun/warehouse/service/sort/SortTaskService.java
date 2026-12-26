package com.jiyun.warehouse.service.sort;

import com.jiyun.common.model.PageResult;
import com.jiyun.warehouse.domain.dto.HandleSortTaskDTO;
import com.jiyun.warehouse.domain.dto.QuerySortTaskDTO;
import com.jiyun.warehouse.domain.dto.SortTaskCreateDTO;
import com.jiyun.warehouse.domain.vo.SortTaskVO;

public interface SortTaskService {
	
	/**
	 * 创建分拣任务（校验通道可用，生成任务号与下发指令，状态=排队中）
	 *
	 * @return 新任务id
	 */
	Long createTask(SortTaskCreateDTO sortTaskCreateDTO);
	
	/**
	 * 下发分拣指令到 STM32（排队中 → 已下发；MQTT 实际发送由 IoT 模块桥接 cmd_topic）
	 */
	void issue(HandleSortTaskDTO handleSortTaskDTO);
	
	/**
	 * 设备回报开始执行（已下发 → 执行中）
	 */
	void start(HandleSortTaskDTO handleSortTaskDTO);
	
	/**
	 * 设备回报分拣成功，红外确认落货（已下发/执行中 → 成功）
	 */
	void finish(HandleSortTaskDTO handleSortTaskDTO);
	
	/**
	 * 设备回报卡货（已下发/执行中 → 卡货）
	 */
	void jam(HandleSortTaskDTO handleSortTaskDTO);
	
	/**
	 * 人工介入闭环（卡货 → 人工介入），并计入介入人绩效
	 */
	void intervene(HandleSortTaskDTO handleSortTaskDTO);
	
	/**
	 * 取消任务（排队中/已下发 → 取消）
	 */
	void cancel(HandleSortTaskDTO handleSortTaskDTO);
	
	/**
	 * 分页查询分拣任务
	 */
	PageResult<SortTaskVO> getTaskPage(Integer number, Integer limit, QuerySortTaskDTO condition);
	
	/**
	 * 分拣任务详情
	 */
	SortTaskVO getTaskDetails(Long id);
}
