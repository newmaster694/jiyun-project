package com.jiyun.admin.dao;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.jiyun.admin.domain.entity.WorkOrder;

import java.util.List;
import java.util.Map;

public interface WorkOrderMapper extends BaseMapper<WorkOrder> {
	
	List<Map<String, Object>> countGroupByStatus();
	
	List<Map<String, Object>> countGroupByType();
	
	Double selectAvgHandleHours();
}
