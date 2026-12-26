package com.jiyun.warehouse.service.warehourse;

import com.baomidou.mybatisplus.spring.service.IService;
import com.jiyun.common.model.PageResult;
import com.jiyun.warehouse.domain.dto.QueryWarehouseDTO;
import com.jiyun.warehouse.domain.dto.WarehouseDTO;
import com.jiyun.warehouse.domain.entity.Warehouse;

import java.util.List;

public interface WarehouseService extends IService<Warehouse> {
	
	/**
	 * 添加仓库
	 */
	void createWarehouse(WarehouseDTO warehouseDTO);
	
	/**
	 * 更新仓库
	 */
	void updateWarehouse(WarehouseDTO warehouseDTO);
	
	/**
	 * 分页查询仓库
	 */
	PageResult<Warehouse> getWarehousePage(Integer number, Integer limit, QueryWarehouseDTO condition);
	
	/**
	 * 启用/停用仓库
	 */
	void changeStatus(Long id, Byte status);
	
	/**
	 * 查询所有启用中的仓库（下拉框数据源）
	 */
	List<Warehouse> getEnabledList();
	
	/**
	 * 删除仓库，并先解除这些仓库下所有员工的所属仓库。
	 * <p>
	 * 归属在 jiyun-system 库，跨库没有级联，所以这一步必须显式做掉。
	 *
	 * @param ids 仓库 id 列表
	 * @return 被解除归属的员工数
	 */
	int removeWarehouses(List<Long> ids);
}
