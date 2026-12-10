package com.jiyun.warehouse.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.jiyun.common.exception.ServiceException;
import com.jiyun.common.model.PageResult;
import com.jiyun.warehouse.dao.WmsPerformanceMapper;
import com.jiyun.warehouse.dao.WmsPerformanceRuleMapper;
import com.jiyun.warehouse.domain.dto.PerformanceRecordDTO;
import com.jiyun.warehouse.domain.dto.QueryPerformanceDTO;
import com.jiyun.warehouse.domain.entity.WmsPerformance;
import com.jiyun.warehouse.domain.entity.WmsPerformanceRule;
import com.jiyun.warehouse.domain.vo.PerformanceAlertVO;
import com.jiyun.warehouse.domain.vo.PerformanceRankVO;
import com.jiyun.warehouse.domain.vo.PerformanceTrendVO;
import com.jiyun.warehouse.service.IWmsPerformanceService;
import lombok.RequiredArgsConstructor;
import org.springframework.aop.framework.AopContext;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.*;
import java.util.function.Function;

@RequiredArgsConstructor
@Service
public class WmsPerformanceServiceImpl implements IWmsPerformanceService {
	
	/**
	 * 允许参与统计的指标名（与 wms_performance_rule.metric 对应）
	 */
	public static final Set<String> ALLOWED_METRICS = Set.of(
			"pick_count", "sort_count", "sort_correct", "sort_accuracy", "inbound_count", "avg_response_sec");
	
	/**
	 * "越小越好"的指标，达标率与预警方向相反
	 */
	private static final Set<String> LOWER_BETTER_METRICS = Set.of("avg_response_sec");
	
	/**
	 * 单指标达标率上限，防止单项爆表把综合分拉满
	 */
	private static final BigDecimal RATIO_CAP = new BigDecimal("1.5");
	
	private final WmsPerformanceMapper wmsPerformanceMapper;
	private final WmsPerformanceRuleMapper wmsPerformanceRuleMapper;
	
	@Transactional(rollbackFor = Exception.class)
	@Override
	public void recordActivity(PerformanceRecordDTO performanceRecordDTO) {
		int sortCount = nz(performanceRecordDTO.sortCount());
		int sortCorrect = nz(performanceRecordDTO.sortCorrect());
		if (sortCorrect > sortCount) {
			throw new ServiceException("分拣正确数不能大于分拣量");
		}
		
		LocalDate today = LocalDate.now();
		byte hour = (byte) LocalTime.now().getHour();
		
		//按唯一键 (user_id, stat_date, stat_hour) 原子累加，避免"读-改-写"并发丢失
		WmsPerformance increment = new WmsPerformance();
		increment.setUserId(performanceRecordDTO.userId());
		increment.setStatDate(today);
		increment.setStatHour(hour);
		increment.setPickCount(nz(performanceRecordDTO.pickCount()));
		increment.setSortCount(sortCount);
		increment.setSortCorrect(sortCorrect);
		increment.setInboundCount(nz(performanceRecordDTO.inboundCount()));
		wmsPerformanceMapper.upsertIncrement(increment);
		
		//重读累加后的行，重算准确率与综合得分
		WmsPerformance current = getHourRow(performanceRecordDTO.userId(), today, hour);
		if (performanceRecordDTO.avgResponseSec() != null) {
			current.setAvgResponseSec(performanceRecordDTO.avgResponseSec());
		}
		recalculate(current, getEnabledRules());
		wmsPerformanceMapper.updateById(current);
	}
	
	@Override
	public void incrementInbound(Long userId, int count) {
		IWmsPerformanceService wmsPerformanceService = (IWmsPerformanceService) AopContext.currentProxy();
		wmsPerformanceService.recordActivity(new PerformanceRecordDTO(userId, 0, 0, 0, count, null));
	}
	
	@Override
	public void incrementSort(Long userId, int count, int correct) {
		IWmsPerformanceService wmsPerformanceService = (IWmsPerformanceService) AopContext.currentProxy();
		wmsPerformanceService.recordActivity(new PerformanceRecordDTO(userId, 0, count, correct, 0, null));
	}
	
	@Transactional(rollbackFor = Exception.class)
	@Override
	public void rollup(LocalDate date) {
		LocalDate target = date == null ? LocalDate.now() : date;
		
		List<WmsPerformance> hourRows = selectRows(null, target, target, true);
		if (hourRows.isEmpty()) {
			throw new ServiceException("该日期没有可汇总的小时绩效数据");
		}
		
		List<WmsPerformanceRule> rules = getEnabledRules();
		Map<Long, WmsPerformance> byUser = aggregate(hourRows, WmsPerformance::getUserId);
		
		for (WmsPerformance agg : byUser.values()) {
			LambdaQueryWrapper<WmsPerformance> dailyWrapper = new LambdaQueryWrapper<>();
			dailyWrapper.eq(WmsPerformance::getUserId, agg.getUserId())
					.eq(WmsPerformance::getStatDate, target)
					.isNull(WmsPerformance::getStatHour);
			WmsPerformance daily = wmsPerformanceMapper.selectOne(dailyWrapper);
			
			agg.setStatDate(target);
			agg.setStatHour(null);
			recalculate(agg, rules);
			
			if (daily == null) {
				wmsPerformanceMapper.insert(agg);
			} else {
				agg.setId(daily.getId());
				wmsPerformanceMapper.updateById(agg);
			}
		}
	}
	
	@Override
	public PageResult<WmsPerformance> getPerformancePage(Integer number, Integer limit, QueryPerformanceDTO condition) {
		LambdaQueryWrapper<WmsPerformance> queryWrapper = new LambdaQueryWrapper<>();
		queryWrapper
				.eq(condition.userId() != null, WmsPerformance::getUserId, condition.userId())
				.ge(condition.beginDate() != null, WmsPerformance::getStatDate, condition.beginDate())
				.le(condition.endDate() != null, WmsPerformance::getStatDate, condition.endDate())
				.orderByDesc(WmsPerformance::getStatDate)
				.orderByDesc(WmsPerformance::getStatHour);
		
		Page<WmsPerformance> page = wmsPerformanceMapper.selectPage(new Page<>(number, limit), queryWrapper);
		return new PageResult<>(page.getRecords(), page.getTotal());
	}
	
	@Override
	public List<PerformanceRankVO> getRanking(LocalDate date, Integer limit) {
		LocalDate target = date == null ? LocalDate.now() : date;
		int topN = limit == null ? 10 : Math.max(1, Math.min(limit, 100));
		
		List<WmsPerformanceRule> rules = getEnabledRules();
		
		return aggregatePerUser(target).stream()
				.map(agg -> {
					recalculate(agg, rules);
					PerformanceRankVO vo = new PerformanceRankVO();
					vo.setUserId(agg.getUserId());
					vo.setPickCount(agg.getPickCount());
					vo.setSortCount(agg.getSortCount());
					vo.setSortCorrect(agg.getSortCorrect());
					vo.setInboundCount(agg.getInboundCount());
					vo.setSortAccuracy(agg.getSortAccuracy());
					vo.setScore(agg.getScore());
					return vo;
				})
				.sorted(Comparator.comparing(PerformanceRankVO::getScore,
						Comparator.nullsLast(Comparator.reverseOrder())))
				.limit(topN)
				.toList();
	}
	
	@Override
	public List<PerformanceTrendVO> getTrend(Long userId, LocalDate beginDate, LocalDate endDate) {
		if (userId == null) {
			throw new ServiceException("用户id不能为空");
		}
		LocalDate end = endDate == null ? LocalDate.now() : endDate;
		LocalDate begin = beginDate == null ? end.minusDays(29) : beginDate;
		if (begin.isAfter(end)) {
			throw new ServiceException("开始日期不能晚于结束日期");
		}
		
		List<WmsPerformance> rows = selectRows(userId, begin, end, true);
		if (rows.isEmpty()) {
			rows = selectRows(userId, begin, end, false);
		}
		
		List<WmsPerformanceRule> rules = getEnabledRules();
		
		//按日期分组汇总后升序输出
		Map<LocalDate, WmsPerformance> byDate = aggregate(rows, WmsPerformance::getStatDate);
		
		return byDate.entrySet().stream()
				.sorted(Map.Entry.comparingByKey())
				.map(entry -> {
					WmsPerformance agg = entry.getValue();
					recalculate(agg, rules);
					
					PerformanceTrendVO vo = new PerformanceTrendVO();
					vo.setStatDate(entry.getKey());
					vo.setPickCount(agg.getPickCount());
					vo.setSortCount(agg.getSortCount());
					vo.setSortCorrect(agg.getSortCorrect());
					vo.setInboundCount(agg.getInboundCount());
					vo.setSortAccuracy(agg.getSortAccuracy());
					vo.setScore(agg.getScore());
					return vo;
				})
				.toList();
	}
	
	@Override
	public List<PerformanceAlertVO> getAlerts(LocalDate date) {
		LocalDate target = date == null ? LocalDate.now() : date;
		
		List<WmsPerformanceRule> warnRules = getEnabledRules().stream()
				.filter(rule -> rule.getWarnValue() != null)
				.toList();
		if (warnRules.isEmpty()) {
			return List.of();
		}
		
		List<PerformanceAlertVO> alerts = new ArrayList<>();
		for (WmsPerformance agg : aggregatePerUser(target)) {
			for (WmsPerformanceRule rule : warnRules) {
				BigDecimal value = metricValue(rule.getMetric(), agg);
				if (value == null) {
					continue;
				}
				//越小越好的指标（如平均响应时长）高于预警线才告警，其余低于预警线告警
				boolean alarmed = LOWER_BETTER_METRICS.contains(rule.getMetric())
						? value.compareTo(rule.getWarnValue()) > 0
						: value.compareTo(rule.getWarnValue()) < 0;
				if (alarmed) {
					alerts.add(new PerformanceAlertVO(agg.getUserId(), rule.getMetric(), value, rule.getWarnValue()));
				}
			}
		}
		return alerts;
	}
	
	/**
	 * 汇总某天每个用户的绩效：优先按小时行聚合，当天尚未产生小时行时退回全天行
	 */
	private List<WmsPerformance> aggregatePerUser(LocalDate date) {
		List<WmsPerformance> rows = selectRows(null, date, date, true);
		if (rows.isEmpty()) {
			rows = selectRows(null, date, date, false);
		}
		return new ArrayList<>(aggregate(rows, WmsPerformance::getUserId).values());
	}
	
	/**
	 * 按指定维度聚合绩效行：计数求和，平均响应时长取非空值均值
	 */
	private <K> Map<K, WmsPerformance> aggregate(List<WmsPerformance> rows, Function<WmsPerformance, K> keyFn) {
		Map<K, WmsPerformance> result = new LinkedHashMap<>();
		Map<K, List<Integer>> responseSecs = new HashMap<>();
		
		for (WmsPerformance row : rows) {
			K key = keyFn.apply(row);
			WmsPerformance agg = result.computeIfAbsent(key, k -> newAccumulator(row.getUserId()));
			
			agg.setPickCount(nz(agg.getPickCount()) + nz(row.getPickCount()));
			agg.setSortCount(nz(agg.getSortCount()) + nz(row.getSortCount()));
			agg.setSortCorrect(nz(agg.getSortCorrect()) + nz(row.getSortCorrect()));
			agg.setInboundCount(nz(agg.getInboundCount()) + nz(row.getInboundCount()));
			
			if (row.getAvgResponseSec() != null) {
				responseSecs.computeIfAbsent(key, k -> new ArrayList<>()).add(row.getAvgResponseSec());
			}
		}
		
		responseSecs.forEach((key, secs) -> result.get(key).setAvgResponseSec(
				(int) Math.round(secs.stream().mapToInt(Integer::intValue).average().orElse(0))));
		
		return result;
	}
	
	private WmsPerformance newAccumulator(Long userId) {
		WmsPerformance agg = new WmsPerformance();
		agg.setUserId(userId);
		agg.setPickCount(0);
		agg.setSortCount(0);
		agg.setSortCorrect(0);
		agg.setInboundCount(0);
		return agg;
	}
	
	private List<WmsPerformance> selectRows(Long userId, LocalDate begin, LocalDate end, boolean hourlyOnly) {
		LambdaQueryWrapper<WmsPerformance> queryWrapper = new LambdaQueryWrapper<>();
		queryWrapper.eq(userId != null, WmsPerformance::getUserId, userId)
				.ge(WmsPerformance::getStatDate, begin)
				.le(WmsPerformance::getStatDate, end);
		if (hourlyOnly) {
			queryWrapper.isNotNull(WmsPerformance::getStatHour);
		} else {
			queryWrapper.isNull(WmsPerformance::getStatHour);
		}
		return wmsPerformanceMapper.selectList(queryWrapper);
	}
	
	private WmsPerformance getHourRow(Long userId, LocalDate date, byte hour) {
		LambdaQueryWrapper<WmsPerformance> queryWrapper = new LambdaQueryWrapper<>();
		queryWrapper.eq(WmsPerformance::getUserId, userId)
				.eq(WmsPerformance::getStatDate, date)
				.eq(WmsPerformance::getStatHour, hour);
		
		WmsPerformance row = wmsPerformanceMapper.selectOne(queryWrapper);
		if (row == null) {
			throw new ServiceException("绩效记录写入失败，请重试");
		}
		return row;
	}
	
	private List<WmsPerformanceRule> getEnabledRules() {
		LambdaQueryWrapper<WmsPerformanceRule> queryWrapper = new LambdaQueryWrapper<>();
		queryWrapper.eq(WmsPerformanceRule::getEnabled, true);
		return wmsPerformanceRuleMapper.selectList(queryWrapper);
	}
	
	/**
	 * 重算分拣准确率与综合得分。
	 * 综合得分 = Σ(权重 × 达标率) / Σ(权重) × 100，
	 * 达标率 = 指标值 / 达标下限（越小越好的指标取 下限/指标值），单项封顶 1.5
	 */
	private void recalculate(WmsPerformance performance, List<WmsPerformanceRule> rules) {
		int sortCount = nz(performance.getSortCount());
		if (sortCount > 0) {
			performance.setSortAccuracy(BigDecimal.valueOf(nz(performance.getSortCorrect()) * 100.0 / sortCount)
					.setScale(2, RoundingMode.HALF_UP));
		}
		
		BigDecimal weightedSum = BigDecimal.ZERO;
		BigDecimal weightTotal = BigDecimal.ZERO;
		
		for (WmsPerformanceRule rule : rules) {
			BigDecimal value = metricValue(rule.getMetric(), performance);
			if (value == null) {
				continue;
			}
			
			BigDecimal min = rule.getMinValue();
			BigDecimal ratio;
			if (min == null || min.compareTo(BigDecimal.ZERO) <= 0) {
				ratio = BigDecimal.ONE;
			} else if (LOWER_BETTER_METRICS.contains(rule.getMetric())) {
				ratio = value.compareTo(BigDecimal.ZERO) > 0
						? min.divide(value, 4, RoundingMode.HALF_UP)
						: BigDecimal.ONE;
			} else {
				ratio = value.divide(min, 4, RoundingMode.HALF_UP);
			}
			
			weightedSum = weightedSum.add(rule.getWeight().multiply(ratio.min(RATIO_CAP)));
			weightTotal = weightTotal.add(rule.getWeight());
		}
		
		performance.setScore(weightTotal.compareTo(BigDecimal.ZERO) > 0
				? weightedSum.divide(weightTotal, 4, RoundingMode.HALF_UP)
					.multiply(BigDecimal.valueOf(100)).setScale(2, RoundingMode.HALF_UP)
				: null);
	}
	
	private BigDecimal metricValue(String metric, WmsPerformance performance) {
		return switch (metric) {
			case "pick_count" -> performance.getPickCount() == null ? null : BigDecimal.valueOf(performance.getPickCount());
			case "sort_count" -> performance.getSortCount() == null ? null : BigDecimal.valueOf(performance.getSortCount());
			case "sort_correct" -> performance.getSortCorrect() == null ? null : BigDecimal.valueOf(performance.getSortCorrect());
			case "sort_accuracy" -> performance.getSortAccuracy();
			case "inbound_count" -> performance.getInboundCount() == null ? null : BigDecimal.valueOf(performance.getInboundCount());
			case "avg_response_sec" -> performance.getAvgResponseSec() == null ? null : BigDecimal.valueOf(performance.getAvgResponseSec());
			default -> null;
		};
	}
	
	private int nz(Integer value) {
		return value == null ? 0 : value;
	}
}
