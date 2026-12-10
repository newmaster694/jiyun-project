package com.jiyun.admin.dao;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.jiyun.admin.domain.entity.WorkOrder;
import org.apache.ibatis.annotations.Select;

import java.util.List;
import java.util.Map;

public interface WorkOrderMapper extends BaseMapper<WorkOrder> {
	
	@Select("select `status`, count(*) as cnt from work_order where is_delete = 0 group by `status`")
	List<Map<String, Object>> countGroupByStatus();
	
	@Select("select wo_type, count(*) as cnt from work_order where is_delete = 0 group by wo_type")
	List<Map<String, Object>> countGroupByType();
	
	@Select("select avg(timestampdiff(minute, assigned_at, finished_at)) / 60 " +
			"from work_order where is_delete = 0 and assigned_at is not null and finished_at is not null")
	Double selectAvgHandleHours();
}
