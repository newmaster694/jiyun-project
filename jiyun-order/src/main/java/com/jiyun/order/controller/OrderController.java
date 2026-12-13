package com.jiyun.order.controller;

import cn.dev33.satoken.annotation.SaCheckRole;
import cn.dev33.satoken.annotation.SaMode;
import com.jiyun.common.security.RoleCodes;
import com.alibaba.excel.EasyExcel;
import com.jiyun.common.exception.ServiceException;
import com.jiyun.common.model.PageResult;
import com.jiyun.common.model.Result;
import com.jiyun.common.security.StpKit;
import com.jiyun.common.validation.RequestGroup;
import com.jiyun.order.domain.dto.AuditOrderDTO;
import com.jiyun.order.domain.dto.BriefIdsDTO;
import com.jiyun.order.domain.dto.OrderDTO;
import com.jiyun.order.domain.dto.OrderImportDTO;
import com.jiyun.order.domain.dto.QueryOrderDTO;
import com.jiyun.order.domain.vo.ImportResultVO;
import com.jiyun.order.domain.vo.OrderBriefVO;
import com.jiyun.order.domain.vo.OrderDetailsVO;
import com.jiyun.order.domain.vo.OrderVO;
import com.jiyun.order.service.IOrderService;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import lombok.RequiredArgsConstructor;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.util.List;

/**
 * 订单管理接口（管理端，任务书 2.4-(1)(2)）
 *
 * @author newmaster
 * @version 1.0.0
 */
@Validated
@RequiredArgsConstructor
@RestController
@RequestMapping("/order")
public class OrderController {
	
	private final IOrderService orderService;
	
	/**
	 * 创建订单（可携带包裹明细）
	 *
	 * @return 新订单id
	 */
	@SaCheckRole(value = {RoleCodes.ADMIN, RoleCodes.CUSTOMER_SERVICE, RoleCodes.WAREHOUSE_MANAGER}, mode = SaMode.OR, type = StpKit.SYS_USER_TYPE)
	@PostMapping
	public Result<Long> createOrder(@RequestBody @Validated(RequestGroup.Insert.class) OrderDTO orderDTO) {
		Long id = orderService.createOrder(orderDTO);
		return Result.success("创建成功", id);
	}
	
	/**
	 * 更新订单（仅待审核可改）
	 */
	@SaCheckRole(value = {RoleCodes.ADMIN, RoleCodes.CUSTOMER_SERVICE, RoleCodes.WAREHOUSE_MANAGER}, mode = SaMode.OR, type = StpKit.SYS_USER_TYPE)
	@PutMapping
	public Result<Void> updateOrder(@RequestBody @Validated(RequestGroup.Update.class) OrderDTO orderDTO) {
		orderService.updateOrder(orderDTO);
		return Result.success("更新成功");
	}
	
	/**
	 * 删除订单（仅已取消可删，级联删除包裹）
	 */
	@SaCheckRole(value = {RoleCodes.ADMIN, RoleCodes.CUSTOMER_SERVICE, RoleCodes.WAREHOUSE_MANAGER}, mode = SaMode.OR, type = StpKit.SYS_USER_TYPE)
	@DeleteMapping
	public Result<Void> deleteOrder(@RequestParam("ids") @NotEmpty(message = "删除的id值不能为空") List<Long> ids) {
		orderService.removeOrders(ids);
		return Result.success("删除成功");
	}
	
	/**
	 * 审核订单（通过/驳回）
	 */
	@SaCheckRole(value = {RoleCodes.ADMIN, RoleCodes.CUSTOMER_SERVICE}, mode = SaMode.OR, type = StpKit.SYS_USER_TYPE)
	@PutMapping("/audit")
	public Result<Void> audit(@RequestBody @Validated AuditOrderDTO auditOrderDTO) {
		orderService.audit(auditOrderDTO);
		return Result.success("审核完成");
	}
	
	/**
	 * 取消订单
	 */
	@SaCheckRole(value = {RoleCodes.ADMIN, RoleCodes.CUSTOMER_SERVICE, RoleCodes.WAREHOUSE_MANAGER}, mode = SaMode.OR, type = StpKit.SYS_USER_TYPE)
	@PutMapping("/{id}/cancel")
	public Result<Void> cancel(@PathVariable Long id,
	                           @RequestParam(value = "remark", required = false) String remark) {
		orderService.cancel(id, remark);
		return Result.success("取消成功");
	}
	
	/**
	 * 分页查询订单
	 */
	@GetMapping("/page")
	public Result<PageResult<OrderVO>> getOrderPage(@NotNull(message = "页码不能为空") @Min(value = 1, message = "页码最小为1") Integer number,
	                                                @NotNull(message = "每页大小不能为空") @Min(value = 1, message = "每页大小最小为1") @Max(value = 100, message = "每页大小最大为100") Integer limit,
	                                                QueryOrderDTO condition) {
		PageResult<OrderVO> result = orderService.getOrderPage(number, limit, condition);
		return Result.success("查询成功", result);
	}
	
	/**
	 * Excel 批量导入订单
	 */
	@SaCheckRole(value = {RoleCodes.ADMIN, RoleCodes.CUSTOMER_SERVICE, RoleCodes.WAREHOUSE_MANAGER}, mode = SaMode.OR, type = StpKit.SYS_USER_TYPE)
	@PostMapping("/import")
	public Result<ImportResultVO> importExcel(@RequestParam("file") MultipartFile file) {
		if (file.isEmpty()) {
			throw new ServiceException("上传文件不能为空");
		}
		ImportResultVO result = orderService.importExcel(file);
		return Result.success("导入完成", result);
	}
	
	/**
	 * 下载订单导入模板
	 */
	@GetMapping("/import/template")
	public void downloadTemplate(HttpServletResponse response) throws IOException {
		response.setContentType("application/vnd.openxmlformats-officedocument.spreadsheetml.sheet");
		response.setCharacterEncoding("utf-8");
		
		String fileName = URLEncoder.encode("订单导入模板", StandardCharsets.UTF_8).replaceAll("\\+", "%20");
		response.setHeader("Content-Disposition", "attachment;filename*=utf-8''" + fileName + ".xlsx");
		
		EasyExcel.write(response.getOutputStream(), OrderImportDTO.class)
				.sheet("订单导入")
				.doWrite(List.of());
	}
	
	/**
	 * 按 id 批量取订单简报：前端把包裹、运单、轨迹里出现的 orderId 翻成订单号
	 */
	@PostMapping("/brief")
	public Result<List<OrderBriefVO>> listBrief(@RequestBody @Validated BriefIdsDTO briefIdsDTO) {
		return Result.success("查询成功", orderService.listBrief(briefIdsDTO.ids()));
	}
	
	/**
	 * 订单详情（含包裹明细）
	 */
	@GetMapping("/{id}")
	public Result<OrderDetailsVO> getOrderDetails(@PathVariable Long id) {
		return Result.success("查询成功", orderService.getOrderDetails(id));
	}
	
	/**
	 * 订单归属简报：供 jiyun-admin 校验客诉工单引用的订单确实属于提交人，
	 * 并回填工单的仓库归属。服务间内部接口，走 Same-Token 鉴权。
	 */
	@GetMapping("/internal/{id}/brief")
	public Result<OrderBriefVO> getOrderBrief(@PathVariable Long id) {
		return Result.success("查询成功", orderService.getOrderBrief(id));
	}
}
