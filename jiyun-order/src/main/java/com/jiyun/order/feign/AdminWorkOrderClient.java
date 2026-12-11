package com.jiyun.order.feign;

import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;

/**
 * jiyun-admin 工单客户端：客户对自己订单提交的客诉工单落到 admin 的 work_order 表。
 * <p>
 * 之所以由订单服务发起而不是 admin 反查订单：订单归属的校验逻辑（checkOwnership）本来就在
 * 这一侧，且 order.warehouse_id 在这里现成可用，回填给工单后对应仓管员才能看到这条客诉。
 * admin 不需要为一次校验新增对本服务的依赖。
 */
@FeignClient(name = "jiyun-admin-service", contextId = "adminWorkOrderClient")
public interface AdminWorkOrderClient {
	
	@PostMapping("/work/order/internal/from-customer")
	FeignResult<Long> createFromCustomer(@RequestBody CustomerComplaintRequest request);
	
	/**
	 * 与 admin 服务的 CustomerWorkOrderDTO 对齐
	 */
	record CustomerComplaintRequest(Long customerId, Long orderId, Long warehouseId,
	                                String title, String content) {
	}
}
