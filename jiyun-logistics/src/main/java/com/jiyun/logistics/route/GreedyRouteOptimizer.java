package com.jiyun.logistics.route;

import com.jiyun.logistics.domain.enums.RouteAlgorithm;
import org.springframework.stereotype.Component;

/**
 * 顺序规划：按传入顺序配送，不做优化（作为其他算法的对照基线）
 */
@Component
public class GreedyRouteOptimizer implements RouteOptimizer {
	
	@Override
	public String algorithm() {
		return RouteAlgorithm.GREEDY.name();
	}
	
	@Override
	public int[] optimize(double[][] distanceMatrix) {
		int n = distanceMatrix.length - 1;
		int[] order = new int[n];
		for (int i = 0; i < n; i++) {
			order[i] = i;
		}
		return order;
	}
}
