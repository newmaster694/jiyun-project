package com.jiyun.logistics.service;

import com.jiyun.logistics.domain.dto.StopActionDTO;
import com.jiyun.logistics.domain.vo.RouteStopVO;

import java.util.List;

/**
 * 配送途经点操作（到达/签收/异常）
 */
public interface IRouteStopService {
	
	/**
	 * 骑手到达途经点
	 */
	void arrive(StopActionDTO stopActionDTO);
	
	/**
	 * 妥投签收：联动订单服务推进包裹签收（订单全部签收后自动流转"已签收"），
	 * 全部途经点终态后方案自动完成、骑手恢复空闲
	 */
	void sign(StopActionDTO stopActionDTO);
	
	/**
	 * 标记异常（如拒收/联系不上），全部途经点终态后方案自动完成
	 */
	void markAbnormal(StopActionDTO stopActionDTO);
	
	/**
	 * 查询方案的途经点列表（按配送顺序，地图连线数据源）
	 */
	List<RouteStopVO> listByPlan(Long planId);
}
