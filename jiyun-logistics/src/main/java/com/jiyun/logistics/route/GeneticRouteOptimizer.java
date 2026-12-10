package com.jiyun.logistics.route;

import com.jiyun.logistics.domain.enums.RouteAlgorithm;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Comparator;
import java.util.List;
import java.util.concurrent.ThreadLocalRandom;

/**
 * 遗传算法求解 TSP（任务书 2.7-(1) 路线优化算法）：
 * <ul>
 *   <li>染色体 = 配送点访问顺序的排列编码</li>
 *   <li>适应度 = 闭环总里程（越小越优）</li>
 *   <li>初始种群注入最近邻解作为种子，加速收敛</li>
 *   <li>锦标赛选择 + OX 顺序交叉 + 交换变异 + 精英保留</li>
 * </ul>
 */
@Component
public class GeneticRouteOptimizer implements RouteOptimizer {
	
	private static final int POPULATION_SIZE = 60;
	private static final int GENERATIONS = 300;
	private static final int ELITE_COUNT = 4;
	private static final int TOURNAMENT_SIZE = 5;
	private static final double CROSSOVER_RATE = 0.9;
	private static final double MUTATION_RATE = 0.3;
	
	@Override
	public String algorithm() {
		return RouteAlgorithm.GA.name();
	}
	
	@Override
	public int[] optimize(double[][] distanceMatrix) {
		int n = distanceMatrix.length - 1;
		if (n <= 1) {
			int[] order = new int[n];
			for (int i = 0; i < n; i++) {
				order[i] = i;
			}
			return order;
		}
		
		ThreadLocalRandom random = ThreadLocalRandom.current();
		
		//初始种群：最近邻解做种子 + 随机排列
		List<int[]> population = new ArrayList<>(POPULATION_SIZE);
		population.add(new NearestNeighborRouteOptimizer().optimize(distanceMatrix));
		while (population.size() < POPULATION_SIZE) {
			population.add(randomPermutation(n, random));
		}
		
		int[] best = null;
		for (int generation = 0; generation < GENERATIONS; generation++) {
			//按适应度（总里程）升序排序
			population.sort(Comparator.comparingDouble(order -> RouteOptimizer.routeLength(order, distanceMatrix)));
			best = population.get(0).clone();
			
			List<int[]> next = new ArrayList<>(POPULATION_SIZE);
			//精英保留
			for (int i = 0; i < ELITE_COUNT; i++) {
				next.add(population.get(i).clone());
			}
			
			while (next.size() < POPULATION_SIZE) {
				int[] parent1 = tournament(population, distanceMatrix, random);
				int[] parent2 = tournament(population, distanceMatrix, random);
				
				int[] child = random.nextDouble() < CROSSOVER_RATE
						? orderCrossover(parent1, parent2, random)
						: parent1.clone();
				
				if (random.nextDouble() < MUTATION_RATE) {
					swapMutate(child, random);
				}
				next.add(child);
			}
			population = next;
		}
		
		//最后一代可能未排序，重新选出最优
		population.sort(Comparator.comparingDouble(order -> RouteOptimizer.routeLength(order, distanceMatrix)));
		return best != null && RouteOptimizer.routeLength(best, distanceMatrix)
				<= RouteOptimizer.routeLength(population.get(0), distanceMatrix)
				? best : population.get(0);
	}
	
	private int[] randomPermutation(int n, ThreadLocalRandom random) {
		int[] order = new int[n];
		for (int i = 0; i < n; i++) {
			order[i] = i;
		}
		//Fisher-Yates 洗牌
		for (int i = n - 1; i > 0; i--) {
			int j = random.nextInt(i + 1);
			int tmp = order[i];
			order[i] = order[j];
			order[j] = tmp;
		}
		return order;
	}
	
	private int[] tournament(List<int[]> population, double[][] distanceMatrix, ThreadLocalRandom random) {
		int[] bestCandidate = null;
		double bestLength = Double.MAX_VALUE;
		
		for (int i = 0; i < TOURNAMENT_SIZE; i++) {
			int[] candidate = population.get(random.nextInt(population.size()));
			double length = RouteOptimizer.routeLength(candidate, distanceMatrix);
			if (length < bestLength) {
				bestLength = length;
				bestCandidate = candidate;
			}
		}
		return bestCandidate;
	}
	
	/**
	 * OX 顺序交叉：截取 parent1 的片段原位保留，其余位置按 parent2 的顺序补齐
	 */
	private int[] orderCrossover(int[] parent1, int[] parent2, ThreadLocalRandom random) {
		int n = parent1.length;
		int cut1 = random.nextInt(n);
		int cut2 = random.nextInt(n);
		if (cut1 > cut2) {
			int tmp = cut1;
			cut1 = cut2;
			cut2 = tmp;
		}
		
		int[] child = new int[n];
		Arrays.fill(child, -1);
		System.arraycopy(parent1, cut1, child, cut1, cut2 - cut1 + 1);
		
		boolean[] used = new boolean[n];
		for (int i = cut1; i <= cut2; i++) {
			used[child[i]] = true;
		}
		
		int position = (cut2 + 1) % n;
		for (int gene : parent2) {
			if (!used[gene]) {
				child[position] = gene;
				position = (position + 1) % n;
			}
		}
		return child;
	}
	
	private void swapMutate(int[] order, ThreadLocalRandom random) {
		int i = random.nextInt(order.length);
		int j = random.nextInt(order.length);
		int tmp = order[i];
		order[i] = order[j];
		order[j] = tmp;
	}
}
