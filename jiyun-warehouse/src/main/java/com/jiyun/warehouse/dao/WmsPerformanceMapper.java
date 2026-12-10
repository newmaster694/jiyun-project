package com.jiyun.warehouse.dao;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.jiyun.warehouse.domain.entity.WmsPerformance;
import org.apache.ibatis.annotations.Insert;

public interface WmsPerformanceMapper extends BaseMapper<WmsPerformance> {
	
	/**
	 * 按唯一键 (user_id, stat_date, stat_hour) 原子累加绩效计数，
	 * 记录不存在则插入，存在则增量累加，避免"读-改-写"并发丢失
	 */
	@Insert("insert into wms_performance(user_id, stat_date, stat_hour, " +
			"pick_count, sort_count, sort_correct, inbound_count) " +
			"values(#{userId}, #{statDate}, #{statHour}, " +
			"#{pickCount}, #{sortCount}, #{sortCorrect}, #{inboundCount}) " +
			"on duplicate key update " +
			"pick_count = pick_count + values(pick_count), " +
			"sort_count = sort_count + values(sort_count), " +
			"sort_correct = sort_correct + values(sort_correct), " +
			"inbound_count = inbound_count + values(inbound_count)")
	int upsertIncrement(WmsPerformance performance);
}
