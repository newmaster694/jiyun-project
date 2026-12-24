package com.jiyun.warehouse.service.impl;

import cn.hutool.core.bean.BeanUtil;
import cn.hutool.core.util.StrUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.spring.service.impl.ServiceImpl;
import com.jiyun.common.exception.ServiceException;
import com.jiyun.common.model.PageResult;
import com.jiyun.warehouse.dao.WarehouseMapper;
import com.jiyun.warehouse.domain.dto.QueryWarehouseDTO;
import com.jiyun.warehouse.domain.dto.WarehouseDTO;
import com.jiyun.warehouse.domain.entity.Warehouse;
import com.jiyun.warehouse.feign.AdminUserClient;
import com.jiyun.warehouse.feign.FeignResult;
import com.jiyun.warehouse.service.IWarehouseService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.List;

@RequiredArgsConstructor
@Service
public class WarehouseServiceImpl extends ServiceImpl<WarehouseMapper, Warehouse> implements IWarehouseService {
	
	private final AdminUserClient adminUserClient;
	
	@Override
	public void createWarehouse(WarehouseDTO warehouseDTO) {
		checkWarehouseCodeUnique(warehouseDTO.warehouseCode(), null);
		
		Warehouse warehouse = BeanUtil.copyProperties(warehouseDTO, Warehouse.class);
		warehouse.setStatus(warehouseDTO.status() == null ? (byte) 1 : warehouseDTO.status());
		warehouse.setDeleted(false);
		
		this.save(warehouse);
	}
	
	@Override
	public void updateWarehouse(WarehouseDTO warehouseDTO) {
		checkWarehouseCodeUnique(warehouseDTO.warehouseCode(), warehouseDTO.id());
		
		Warehouse warehouse = BeanUtil.copyProperties(warehouseDTO, Warehouse.class);
		this.updateById(warehouse);
	}
	
	@Override
	public PageResult<Warehouse> getWarehousePage(Integer number, Integer limit, QueryWarehouseDTO condition) {
		LambdaQueryWrapper<Warehouse> queryWrapper = new LambdaQueryWrapper<>();
		queryWrapper
				.like(StrUtil.isNotBlank(condition.warehouseCode()), Warehouse::getWarehouseCode, condition.warehouseCode())
				.like(StrUtil.isNotBlank(condition.warehouseName()), Warehouse::getWarehouseName, condition.warehouseName())
				.eq(condition.status() != null, Warehouse::getStatus, condition.status())
				.orderByDesc(Warehouse::getId);
		
		Page<Warehouse> page = this.page(new Page<>(number, limit), queryWrapper);
		return new PageResult<>(page.getRecords(), page.getTotal());
	}
	
	@Override
	public void changeStatus(Long id, Byte status) {
		Warehouse warehouse = this.getById(id);
		if (warehouse == null) {
			throw new ServiceException("仓库不存在或者已被删除");
		}
		if (status == null || (status != 0 && status != 1)) {
			throw new ServiceException("仓库状态只能为 0停用 或 1启用");
		}
		
		warehouse.setStatus(status);
		this.updateById(warehouse);
	}
	
	@Override
	public List<Warehouse> getEnabledList() {
		LambdaQueryWrapper<Warehouse> queryWrapper = new LambdaQueryWrapper<>();
		queryWrapper.eq(Warehouse::getStatus, (byte) 1);
		return this.list(queryWrapper);
	}
	
	@Override
	public int removeWarehouses(List<Long> ids) {
		if (ids == null || ids.isEmpty()) {
			return 0;
		}
		
		// 先解绑再删本地行：解绑失败时仓库还在、归属没动，管理员处理完重试即可；
		// 反过来做会留下一批指向已删仓库的归属，而那一行已经从列表里消失，没有入口再修。
		// 两步跨库做不到原子，这里选的是「失败后还能从页面上补救」的那一侧：
		// 真出现解绑成功但删除失败，最坏是员工暂时没仓库、仓库还在，重新绑一次就好。
		FeignResult<Integer> result;
		try {
			result = adminUserClient.unbindWarehouse(new AdminUserClient.UnbindWarehouseRequest(ids));
		} catch (Exception e) {
			throw new ServiceException("系统服务不可达，无法解除仓库人员归属，仓库未删除：" + e.getMessage());
		}
		
		if (result == null || !result.isSuccess()) {
			throw new ServiceException("解除仓库人员归属失败，仓库未删除：" + (result == null ? "系统服务无响应" : result.msg()));
		}
		
		this.removeByIds(ids);
		return result.data() == null ? 0 : result.data();
	}
	
	/**
	 * 校验仓库编码唯一，更新场景排除自身
	 */
	private void checkWarehouseCodeUnique(String warehouseCode, Long excludeId) {
		LambdaQueryWrapper<Warehouse> queryWrapper = new LambdaQueryWrapper<>();
		queryWrapper.eq(Warehouse::getWarehouseCode, warehouseCode)
				.ne(excludeId != null, Warehouse::getId, excludeId);
		
		if (this.count(queryWrapper) > 0) {
			throw new ServiceException("仓库编码已存在");
		}
	}
}
