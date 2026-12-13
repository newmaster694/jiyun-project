package com.jiyun.order.feign;

import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;

import java.util.List;

/**
 * jiyun-admin 用户校验客户端：代客下单和 Excel 导入前确认客户账号真实存在。
 * <p>
 * order 库和 sys_user 分属两个库、没有外键，填错一个 customerId 就会造出
 * 客户在「我的订单」里永远看不到的孤儿单，而且下单时不会有任何提示。
 */
@FeignClient(name = "jiyun-admin-service", contextId = "orderAdminUserClient")
public interface AdminUserClient {
	
	@PostMapping("/sys/user/internal/check-role")
	FeignResult<List<Long>> filterByRole(@RequestBody RoleFilterRequest request);
	
	/**
	 * 与 admin 服务的 RoleFilterDTO 对齐
	 */
	record RoleFilterRequest(List<Long> userIds, String roleCode) {
	}
}
