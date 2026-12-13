package com.jiyun.warehouse.feign;

import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;

import java.util.List;

/**
 * jiyun-admin 用户客户端：删仓库时解除员工归属。
 * <p>
 * 之所以必须由仓库服务发起：sys_user 在 jiyun-system 库、wms_warehouse 在本库，
 * 两库之间没有外键也就没有级联，而「谁属于哪个仓库」是数据权限唯一的依据。
 * admin 反过来删 wms_warehouse 同样跨不了库，所以删仓库这个动作天然是本服务的职责，
 * 归属清理只能由这里通知过去。
 */
@FeignClient(name = "jiyun-admin-service", contextId = "adminUserClient")
public interface AdminUserClient {
	
	@PostMapping("/sys/user/internal/unbind-warehouse")
	FeignResult<Integer> unbindWarehouse(@RequestBody UnbindWarehouseRequest request);
	
	/**
	 * 与 admin 服务的 UnbindWarehouseDTO 对齐
	 */
	record UnbindWarehouseRequest(List<Long> warehouseIds) {
	}
}
