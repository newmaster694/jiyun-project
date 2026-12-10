package com.jiyun.admin.service;

import com.jiyun.admin.domain.dto.AssignWorkOrderDTO;
import com.jiyun.admin.domain.dto.CreateWorkOrderDTO;
import com.jiyun.admin.domain.dto.HandleWorkOrderDTO;
import com.jiyun.admin.domain.dto.QueryWorkOrderDTO;
import com.jiyun.admin.domain.dto.ReviewWorkOrderDTO;
import com.jiyun.admin.domain.vo.WorkOrderDetailsVO;
import com.jiyun.admin.domain.vo.WorkOrderStatsVO;
import com.jiyun.admin.domain.vo.WorkOrderVO;
import com.jiyun.common.model.PageResult;

public interface IWorkOrderService {
	
	/**
	 * 手动创建工单；assigneeId 不为空时创建后直接完成分配
	 *
	 * @return 新工单id
	 */
	Long createWorkOrder(CreateWorkOrderDTO createWorkOrderDTO);
	
	/**
	 * 分配工单给处理人（待分配/已驳回 → 待处理）
	 */
	void assign(AssignWorkOrderDTO assignWorkOrderDTO);
	
	/**
	 * 开始处理（待处理 → 处理中）
	 */
	void process(HandleWorkOrderDTO handleWorkOrderDTO);
	
	/**
	 * 提交复核（处理中 → 待复核）
	 */
	void submit(HandleWorkOrderDTO handleWorkOrderDTO);
	
	/**
	 * 复核（待复核 → 已完成 / 已驳回）
	 */
	void review(ReviewWorkOrderDTO reviewWorkOrderDTO);
	
	/**
	 * 关闭工单（任意未关闭状态 → 已关闭）
	 */
	void close(HandleWorkOrderDTO handleWorkOrderDTO);
	
	/**
	 * 分页查询工单
	 */
	PageResult<WorkOrderVO> getWorkOrderPage(Integer number, Integer limit, QueryWorkOrderDTO condition);
	
	/**
	 * 查询工单详情（含流转轨迹）
	 */
	WorkOrderDetailsVO getWorkOrderDetails(Long id);
	
	/**
	 * 工单统计：总量、状态分布、类型分布、平均处理时长
	 */
	WorkOrderStatsVO getStats();
}
