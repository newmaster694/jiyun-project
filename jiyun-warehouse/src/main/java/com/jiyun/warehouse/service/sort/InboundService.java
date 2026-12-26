package com.jiyun.warehouse.service.sort;

import com.jiyun.common.model.PageResult;
import com.jiyun.warehouse.domain.dto.InboundMatchDTO;
import com.jiyun.warehouse.domain.dto.InboundReportDTO;
import com.jiyun.warehouse.domain.dto.QueryInboundDTO;
import com.jiyun.warehouse.domain.vo.InboundRecordVO;

public interface InboundService {
	
	/**
	 * 设备上报入库质检数据（RFID+称重），自动校验重量偏差并标记状态
	 *
	 * @return 新记录id
	 */
	Long report(InboundReportDTO inboundReportDTO);
	
	/**
	 * 人工匹配入库记录到包裹/订单，重算偏差与匹配状态
	 */
	void manualMatch(Long id, InboundMatchDTO inboundMatchDTO);
	
	/**
	 * 分页查询入库质检记录
	 */
	PageResult<InboundRecordVO> getInboundPage(Integer number, Integer limit, QueryInboundDTO condition);
	
	/**
	 * 查询入库质检记录详情
	 */
	InboundRecordVO getInboundDetails(Long id);
}
