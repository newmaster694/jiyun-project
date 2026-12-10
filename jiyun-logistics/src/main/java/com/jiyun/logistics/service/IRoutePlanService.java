package com.jiyun.logistics.service;

import com.jiyun.common.model.PageResult;
import com.jiyun.logistics.domain.dto.AssignRouteDTO;
import com.jiyun.logistics.domain.dto.QueryRoutePlanDTO;
import com.jiyun.logistics.domain.dto.ReorderStopsDTO;
import com.jiyun.logistics.domain.dto.RoutePlanCreateDTO;
import com.jiyun.logistics.domain.vo.RoutePlanDetailsVO;
import com.jiyun.logistics.domain.vo.RoutePlanVO;

/**
 * 配送路线规划与派单调度（任务书 2.7）
 */
public interface IRoutePlanService {
	
	/**
	 * 生成配送方案：按所选算法优化访问顺序，计算分段里程/总里程/预计时长/ETA
	 *
	 * @return 新方案id
	 */
	Long createPlan(RoutePlanCreateDTO routePlanCreateDTO);
	
	/**
	 * 派单/人工改派骑手与车辆（仅"已生成"状态可调整）
	 */
	void assign(AssignRouteDTO assignRouteDTO);
	
	/**
	 * 途经点人工重排（仅"已生成"状态），重算里程与 ETA
	 */
	void reorderStops(ReorderStopsDTO reorderStopsDTO);
	
	/**
	 * 发车：方案 → 配送中，骑手置为配送中，
	 * 并联动订单服务推进包裹 出库/运输（轨迹由 order 侧统一上报）
	 */
	void start(Long planId);
	
	/**
	 * 取消方案（仅"已生成"可取消）
	 */
	void cancel(Long planId);
	
	PageResult<RoutePlanVO> getPlanPage(Integer number, Integer limit, QueryRoutePlanDTO condition);
	
	RoutePlanDetailsVO getPlanDetails(Long id);
}
