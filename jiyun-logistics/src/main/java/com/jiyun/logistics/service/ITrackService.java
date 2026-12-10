package com.jiyun.logistics.service;

import com.jiyun.common.model.PageResult;
import com.jiyun.logistics.domain.dto.QueryTrackDTO;
import com.jiyun.logistics.domain.dto.TrackReportDTO;
import com.jiyun.logistics.domain.entity.LgtTrack;

import java.util.List;

/**
 * 物流轨迹（任务书 2.5：全链路轨迹记录与查询）
 */
public interface ITrackService {
	
	/**
	 * 上报轨迹节点（服务间内部接口，order 在包裹状态推进处统一上报）
	 *
	 * @return 新轨迹id
	 */
	Long report(TrackReportDTO trackReportDTO);
	
	/**
	 * 按包裹查询完整轨迹（按发生时间升序）
	 */
	List<LgtTrack> listByParcel(Long parcelId);
	
	/**
	 * 按订单查询全部包裹轨迹
	 */
	List<LgtTrack> listByOrder(Long orderId);
	
	PageResult<LgtTrack> getTrackPage(Integer number, Integer limit, QueryTrackDTO condition);
}
