package com.jiyun.logistics.domain.enums;

import com.jiyun.common.exception.ServiceException;
import lombok.Getter;
import lombok.RequiredArgsConstructor;

import java.util.Arrays;

/**
 * 路径规划算法（lgt_route_plan.algorithm，任务书 2.7-(1)：VRP/TSP 路线优化）
 */
@Getter
@RequiredArgsConstructor
public enum RouteAlgorithm {
	
	GREEDY("顺序规划", true),
	NN("最近邻启发式", true),
	GA("遗传算法", true),
	ACO("蚁群算法", false),
	MAP_API("地图API", false);
	
	private final String desc;
	
	/**
	 * 当前版本是否已实现
	 */
	private final boolean implemented;
	
	public static RouteAlgorithm of(String name) {
		return Arrays.stream(values())
				.filter(item -> item.name().equals(name))
				.findFirst()
				.orElseThrow(() -> new ServiceException("未知的规划算法：" + name));
	}
}
