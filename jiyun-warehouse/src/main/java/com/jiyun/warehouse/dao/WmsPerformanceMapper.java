package com.jiyun.warehouse.dao;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.jiyun.warehouse.domain.entity.Performance;

public interface WmsPerformanceMapper extends BaseMapper<Performance> {
	
	/**
	 * 按唯一键 (user_id, stat_date, stat_hour) 原子累加绩效计数，
	 * 记录不存在则插入，存在则增量累加，避免"读-改-写"并发丢失
	 */
	int upsertIncrement(Performance performance);
}
