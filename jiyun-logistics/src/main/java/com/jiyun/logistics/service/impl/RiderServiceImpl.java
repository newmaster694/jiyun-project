package com.jiyun.logistics.service.impl;

import cn.hutool.core.util.StrUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.spring.service.impl.ServiceImpl;
import com.jiyun.common.exception.ServiceException;
import com.jiyun.common.model.PageResult;
import com.jiyun.logistics.dao.LgtRiderMapper;
import com.jiyun.logistics.domain.dto.QueryRiderDTO;
import com.jiyun.logistics.domain.dto.RiderLocationDTO;
import com.jiyun.logistics.domain.entity.LgtRider;
import com.jiyun.logistics.domain.enums.RiderWorkStatus;
import com.jiyun.logistics.service.IRiderService;
import org.springframework.stereotype.Service;

@Service
public class RiderServiceImpl extends ServiceImpl<LgtRiderMapper, LgtRider> implements IRiderService {
	
	@Override
	public PageResult<LgtRider> getRiderPage(Integer number, Integer limit, QueryRiderDTO condition) {
		LambdaQueryWrapper<LgtRider> queryWrapper = new LambdaQueryWrapper<>();
		queryWrapper
				.like(StrUtil.isNotBlank(condition.riderName()), LgtRider::getRiderName, condition.riderName())
				.eq(StrUtil.isNotBlank(condition.phone()), LgtRider::getPhone, condition.phone())
				.eq(condition.warehouseId() != null, LgtRider::getWarehouseId, condition.warehouseId())
				.eq(condition.workStatus() != null, LgtRider::getWorkStatus, condition.workStatus())
				.orderByDesc(LgtRider::getId);
		
		Page<LgtRider> page = this.page(new Page<>(number, limit), queryWrapper);
		return new PageResult<>(page.getRecords(), page.getTotal());
	}
	
	@Override
	public void updateLocation(RiderLocationDTO riderLocationDTO) {
		LgtRider rider = this.getById(riderLocationDTO.riderId());
		if (rider == null) {
			throw new ServiceException("骑手不存在或者已被删除");
		}
		
		rider.setCurLng(riderLocationDTO.lng());
		rider.setCurLat(riderLocationDTO.lat());
		this.updateById(rider);
	}
	
	@Override
	public void changeWorkStatus(Long id, Byte workStatus) {
		LgtRider rider = this.getById(id);
		if (rider == null) {
			throw new ServiceException("骑手不存在或者已被删除");
		}
		
		rider.setWorkStatus(RiderWorkStatus.of(workStatus).getCode());
		this.updateById(rider);
	}
}
