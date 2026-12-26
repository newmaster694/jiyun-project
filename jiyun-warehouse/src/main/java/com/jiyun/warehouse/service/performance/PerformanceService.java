package com.jiyun.warehouse.service.performance;

import com.jiyun.common.model.PageResult;
import com.jiyun.warehouse.domain.dto.PerformanceRecordDTO;
import com.jiyun.warehouse.domain.dto.QueryPerformanceDTO;
import com.jiyun.warehouse.domain.entity.Performance;
import com.jiyun.warehouse.domain.vo.PerformanceAlertVO;
import com.jiyun.warehouse.domain.vo.PerformanceRankVO;
import com.jiyun.warehouse.domain.vo.PerformanceTrendVO;

import java.time.LocalDate;
import java.util.List;

/**
 * 仓储作业绩效服务（任务书 2.9）
 */
public interface PerformanceService {
	
	/**
	 * 上报绩效活动增量（按 用户+当天+当前小时 原子累加，并重算准确率与综合得分）
	 */
	void recordActivity(PerformanceRecordDTO performanceRecordDTO);
	
	/**
	 * 入库操作量累加（供库存服务联动调用）
	 */
	void incrementInbound(Long userId, int count);
	
	/**
	 * 分拣操作量累加（供分拣任务人工介入联动调用）
	 */
	void incrementSort(Long userId, int count, int correct);
	
	/**
	 * 将某天的小时行汇总为全天行（stat_hour 为空），供定时任务或手动触发
	 */
	void rollup(LocalDate date);
	
	/**
	 * 分页查询绩效明细
	 */
	PageResult<Performance> getPerformancePage(Integer number, Integer limit, QueryPerformanceDTO condition);
	
	/**
	 * 某天绩效排行榜（按综合得分降序）
	 */
	List<PerformanceRankVO> getRanking(LocalDate date, Integer limit);
	
	/**
	 * 个人绩效趋势（按天汇总，默认近30天）
	 */
	List<PerformanceTrendVO> getTrend(Long userId, LocalDate beginDate, LocalDate endDate);
	
	/**
	 * 某天低于预警线的指标列表（管理员介入依据）
	 */
	List<PerformanceAlertVO> getAlerts(LocalDate date);
}
