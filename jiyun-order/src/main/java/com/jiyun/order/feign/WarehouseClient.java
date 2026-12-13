package com.jiyun.order.feign;

import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;

import java.util.List;

/**
 * jiyun-warehouse 仓库查询客户端：订单指派发货仓库前确认仓库存在且未停用。
 * <p>
 * 停用的仓库不能再接单，但 /wms/warehouse/list 只回启用中的，
 * 所以列表用于 Excel 导入的批量校验，单条创建走 getById 再判 status。
 */
@FeignClient(name = "jiyun-warehouse-service", contextId = "orderWarehouseClient")
public interface WarehouseClient {
	
	@GetMapping("/wms/warehouse/{id}")
	FeignResult<WarehouseBrief> getById(@PathVariable("id") Long id);
	
	@GetMapping("/wms/warehouse/list")
	FeignResult<List<WarehouseBrief>> listEnabled();
	
	/**
	 * 只取校验要用的字段，wms_warehouse 的其余列用不上
	 */
	record WarehouseBrief(Long id, String warehouseCode, String warehouseName, Byte status) {
	}
}
