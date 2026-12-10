package com.jiyun.logistics.service.impl;

import cn.hutool.core.util.StrUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.jiyun.common.model.PageResult;
import com.jiyun.logistics.dao.LgtTrackMapper;
import com.jiyun.logistics.domain.dto.QueryTrackDTO;
import com.jiyun.logistics.domain.dto.TrackReportDTO;
import com.jiyun.logistics.domain.entity.LgtTrack;
import com.jiyun.logistics.domain.enums.TrackNode;
import com.jiyun.logistics.service.ITrackService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.List;

@RequiredArgsConstructor
@Service
public class TrackServiceImpl implements ITrackService {
	
	private final LgtTrackMapper lgtTrackMapper;
	
	@Override
	public Long report(TrackReportDTO trackReportDTO) {
		TrackNode node = TrackNode.of(trackReportDTO.node());
		
		LgtTrack track = new LgtTrack();
		track.setParcelId(trackReportDTO.parcelId());
		track.setOrderId(trackReportDTO.orderId());
		track.setNode(node.name());
		track.setNodeDesc(StrUtil.blankToDefault(trackReportDTO.nodeDesc(), node.getDesc()));
		track.setWarehouseId(trackReportDTO.warehouseId());
		track.setDeviceId(trackReportDTO.deviceId());
		track.setOperatorId(trackReportDTO.operatorId());
		track.setOperatorName(trackReportDTO.operatorName());
		track.setLocationDesc(trackReportDTO.locationDesc());
		track.setTrackTime(trackReportDTO.trackTime() == null ? LocalDateTime.now() : trackReportDTO.trackTime());
		
		lgtTrackMapper.insert(track);
		return track.getId();
	}
	
	@Override
	public List<LgtTrack> listByParcel(Long parcelId) {
		LambdaQueryWrapper<LgtTrack> queryWrapper = new LambdaQueryWrapper<>();
		queryWrapper.eq(LgtTrack::getParcelId, parcelId)
				.orderByAsc(LgtTrack::getTrackTime)
				.orderByAsc(LgtTrack::getId);
		return lgtTrackMapper.selectList(queryWrapper);
	}
	
	@Override
	public List<LgtTrack> listByOrder(Long orderId) {
		LambdaQueryWrapper<LgtTrack> queryWrapper = new LambdaQueryWrapper<>();
		queryWrapper.eq(LgtTrack::getOrderId, orderId)
				.orderByAsc(LgtTrack::getParcelId)
				.orderByAsc(LgtTrack::getTrackTime)
				.orderByAsc(LgtTrack::getId);
		return lgtTrackMapper.selectList(queryWrapper);
	}
	
	@Override
	public PageResult<LgtTrack> getTrackPage(Integer number, Integer limit, QueryTrackDTO condition) {
		LambdaQueryWrapper<LgtTrack> queryWrapper = new LambdaQueryWrapper<>();
		queryWrapper
				.eq(condition.parcelId() != null, LgtTrack::getParcelId, condition.parcelId())
				.eq(condition.orderId() != null, LgtTrack::getOrderId, condition.orderId())
				.eq(StrUtil.isNotBlank(condition.node()), LgtTrack::getNode, condition.node())
				.ge(condition.beginTime() != null, LgtTrack::getTrackTime, condition.beginTime())
				.le(condition.endTime() != null, LgtTrack::getTrackTime, condition.endTime())
				.orderByDesc(LgtTrack::getId);
		
		Page<LgtTrack> page = lgtTrackMapper.selectPage(new Page<>(number, limit), queryWrapper);
		return new PageResult<>(page.getRecords(), page.getTotal());
	}
}
