package com.jiyun.logistics.route;

import com.jiyun.logistics.domain.enums.RouteAlgorithm;
import org.springframework.stereotype.Component;

/**
 * 最近邻启发式（Nearest Neighbor）：从仓库出发，每次选择距当前位置最近的未访问配送点。
 * O(n²)，解质量一般但速度极快，适合配送点少的实时规划。
 */
@Component
public class NearestNeighborRouteOptimizer implements RouteOptimizer {
	
	@Override
	public String algorithm() {
		return RouteAlgorithm.NN.name();
	}
	
	@Override
	public int[] optimize(double[][] distanceMatrix) {
		int n = distanceMatrix.length - 1;
		int[] order = new int[n];
		boolean[] visited = new boolean[n];
		
		int current = 0; //矩阵下标0为仓库
		for (int step = 0; step < n; step++) {
			int nearest = -1;
			double nearestDistance = Double.MAX_VALUE;
			
			for (int candidate = 0; candidate < n; candidate++) {
				if (!visited[candidate] && distanceMatrix[current][candidate + 1] < nearestDistance) {
					nearest = candidate;
					nearestDistance = distanceMatrix[current][candidate + 1];
				}
			}
			
			visited[nearest] = true;
			order[step] = nearest;
			current = nearest + 1;
		}
		return order;
	}
}
