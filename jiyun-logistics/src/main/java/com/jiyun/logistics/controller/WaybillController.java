package com.jiyun.logistics.controller;

import cn.dev33.satoken.annotation.SaCheckRole;
import cn.dev33.satoken.annotation.SaMode;
import com.jiyun.common.security.RoleCodes;
import cn.hutool.extra.servlet.JakartaServletUtil;
import com.jiyun.common.model.PageResult;
import com.jiyun.common.model.Result;
import com.jiyun.common.security.StpKit;
import com.jiyun.logistics.domain.dto.QueryWaybillDTO;
import com.jiyun.logistics.domain.dto.WaybillCreateDTO;
import com.jiyun.logistics.domain.dto.WaybillOledPushDTO;
import com.jiyun.logistics.domain.dto.WaybillVerifyDTO;
import com.jiyun.logistics.domain.entity.Waybill;
import com.jiyun.logistics.domain.entity.WaybillVerify;
import com.jiyun.logistics.domain.vo.VerifyResultVO;
import com.jiyun.logistics.domain.vo.WaybillPrintVO;
import com.jiyun.logistics.service.IWaybillService;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import lombok.RequiredArgsConstructor;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * 电子面单与防伪验证接口（任务书 2.10）
 *
 * @author newmaster
 * @version 1.0.0
 */
@Validated
@RequiredArgsConstructor
@RestController
@RequestMapping("/logistics/waybill")
public class WaybillController {
	
	private final IWaybillService waybillService;
	
	/**
	 * 生成电子面单
	 *
	 * @return 新面单id
	 */
	@SaCheckRole(value = {RoleCodes.ADMIN, RoleCodes.CUSTOMER_SERVICE, RoleCodes.WAREHOUSE_MANAGER}, mode = SaMode.OR, type = StpKit.SYS_USER_TYPE)
	@PostMapping
	public Result<Long> createWaybill(@RequestBody @Validated WaybillCreateDTO waybillCreateDTO) {
		Long id = waybillService.createWaybill(waybillCreateDTO);
		return Result.success("生成成功", id);
	}
	
	/**
	 * 面单内容推送到 OLED 显示设备（经 IoT 服务 MQTT 下发）
	 */
	@SaCheckRole(value = {RoleCodes.ADMIN, RoleCodes.WAREHOUSE_MANAGER}, mode = SaMode.OR, type = StpKit.SYS_USER_TYPE)
	@PostMapping("/oled-push")
	public Result<Void> pushToOled(@RequestBody @Validated WaybillOledPushDTO waybillOledPushDTO) {
		waybillService.pushToOled(waybillOledPushDTO);
		return Result.success("推送成功");
	}
	
	/**
	 * OLED 显示确认
	 */
	@SaCheckRole(value = {RoleCodes.ADMIN, RoleCodes.WAREHOUSE_MANAGER}, mode = SaMode.OR, type = StpKit.SYS_USER_TYPE)
	@PutMapping("/{id}/oled-confirm")
	public Result<Void> confirmOled(@PathVariable Long id) {
		waybillService.confirmOled(id);
		return Result.success("确认成功");
	}
	
	/**
	 * 打印计数 +1
	 */
	@SaCheckRole(value = {RoleCodes.ADMIN, RoleCodes.WAREHOUSE_MANAGER}, mode = SaMode.OR, type = StpKit.SYS_USER_TYPE)
	@PutMapping("/{id}/print")
	public Result<Void> incrementPrint(@PathVariable Long id) {
		waybillService.incrementPrint(id);
		return Result.success("已记录打印");
	}
	
	/**
	 * 面单打印/预览数据（收货人信息由前端从订单服务聚合渲染）
	 */
	@GetMapping("/{id}/print-data")
	public Result<WaybillPrintVO> getPrintData(@PathVariable Long id) {
		return Result.success("查询成功", waybillService.getPrintData(id));
	}
	
	/**
	 * 分页查询面单
	 */
	@GetMapping("/page")
	public Result<PageResult<Waybill>> getWaybillPage(@NotNull(message = "页码不能为空") @Min(value = 1, message = "页码最小为1") Integer number,
	                                                  @NotNull(message = "每页大小不能为空") @Min(value = 1, message = "每页大小最小为1") @Max(value = 100, message = "每页大小最大为100") Integer limit,
	                                                  QueryWaybillDTO condition) {
		PageResult<Waybill> result = waybillService.getWaybillPage(number, limit, condition);
		return Result.success("查询成功", result);
	}
	
	/**
	 * 扫码防伪验证（公开接口，无需登录；记录验证来源IP）
	 */
	@PostMapping("/verify")
	public Result<VerifyResultVO> verify(@RequestBody @Validated WaybillVerifyDTO waybillVerifyDTO,
	                                     HttpServletRequest request) {
		VerifyResultVO result = waybillService.verify(waybillVerifyDTO, JakartaServletUtil.getClientIP(request));
		return Result.success("验证完成", result);
	}
	
	/**
	 * 查询某面单的防伪验证记录
	 */
	@GetMapping("/{id}/verify-records")
	public Result<List<WaybillVerify>> listVerifyRecords(@PathVariable Long id) {
		return Result.success("查询成功", waybillService.listVerifyRecords(id));
	}
}
