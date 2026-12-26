package com.jiyun.logistics.route;

import com.jiyun.logistics.domain.enums.RouteAlgorithm;
import jakarta.annotation.Resource;
import org.springframework.stereotype.Component;

/**
 * 地图API规划：距离矩阵由百度地图驾车路线规划 v2 提供真实道路里程
 * （见 RoutePlanServiceImpl#buildDistanceMatrix，未配置 ak 时逐段降级为直线距离），
 * 在真实路网距离基础上用最近邻启发式求解访问顺序。
 */
@Component
public class MapApiRouteOptimizer implements RouteOptimizer {
	
	@Resource
	private NearestNeighborRouteOptimizer nearestNeighborRouteOptimizer;
	
	@Override
	public String algorithm() {
		return RouteAlgorithm.MAP_API.name();
	}
	
	@Override
	public int[] optimize(double[][] distanceMatrix) {
		return nearestNeighborRouteOptimizer.optimize(distanceMatrix);
	}
}
