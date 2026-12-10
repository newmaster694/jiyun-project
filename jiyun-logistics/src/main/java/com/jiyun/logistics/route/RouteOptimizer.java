package com.jiyun.logistics.route;

/**
 * 路径优化策略接口（任务书 2.7-(1)：VRP/TSP 路线优化算法）。
 * <p>
 * 约定：距离矩阵下标 0 为出发点仓库，1..n 为配送点；
 * 路线按闭环计算（仓库出发，送完返回仓库），实现类只需给出配送点访问顺序。
 */
public interface RouteOptimizer {
	
	/**
	 * 算法名（RouteAlgorithm 枚举名，Spring 收集所有实现后按此路由）
	 */
	String algorithm();
	
	/**
	 * 求解 TSP 访问顺序
	 *
	 * @param distanceMatrix (n+1)x(n+1) 对称距离矩阵，下标0为仓库
	 * @return 配送点访问顺序（值为 0..n-1 的配送点下标，不含仓库）
	 */
	int[] optimize(double[][] distanceMatrix);
	
	/**
	 * 计算一条访问顺序的闭环总里程
	 */
	static double routeLength(int[] order, double[][] distanceMatrix) {
		if (order.length == 0) {
			return 0;
		}
		double length = distanceMatrix[0][order[0] + 1];
		for (int i = 1; i < order.length; i++) {
			length += distanceMatrix[order[i - 1] + 1][order[i] + 1];
		}
		return length + distanceMatrix[order[order.length - 1] + 1][0];
	}
}
