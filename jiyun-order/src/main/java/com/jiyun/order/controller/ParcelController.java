package com.jiyun.order.controller;

import cn.dev33.satoken.annotation.SaCheckRole;
import cn.dev33.satoken.annotation.SaMode;
import com.jiyun.common.security.RoleCodes;
import com.jiyun.common.model.PageResult;
import com.jiyun.common.model.Result;
import com.jiyun.common.security.StpKit;
import com.jiyun.common.validation.RequestGroup;
import com.jiyun.order.domain.dto.BriefIdsDTO;
import com.jiyun.order.domain.dto.ParcelAdvanceDTO;
import com.jiyun.order.domain.dto.ParcelBindRfidDTO;
import com.jiyun.order.domain.dto.ParcelDTO;
import com.jiyun.order.domain.dto.ParcelWeighDTO;
import com.jiyun.order.domain.dto.QueryParcelDTO;
import com.jiyun.order.domain.vo.ParcelBriefVO;
import com.jiyun.order.domain.vo.ParcelMatchVO;
import com.jiyun.order.domain.vo.ParcelVO;
import com.jiyun.order.service.IParcelService;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.RequiredArgsConstructor;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * 包裹管理接口（任务书 2.2：RFID 绑定与称重校验；2.4：包裹状态流转）
 * <p>
 * /internal/** 为服务间内部接口（warehouse 入库质检调用），Same-Token 鉴权
 *
 * @author newmaster
 * @version 1.0.0
 */
@Validated
@RequiredArgsConstructor
@RestController
@RequestMapping("/order/parcel")
public class ParcelController {
	
	private final IParcelService parcelService;
	
	/**
	 * 包裹建档
	 *
	 * @return 新包裹id
	 */
	@SaCheckRole(value = {RoleCodes.ADMIN, RoleCodes.WAREHOUSE_MANAGER}, mode = SaMode.OR, type = StpKit.SYS_USER_TYPE)
	@PostMapping
	public Result<Long> createParcel(@RequestBody @Validated(RequestGroup.Insert.class) ParcelDTO parcelDTO) {
		Long id = parcelService.createParcel(parcelDTO);
		return Result.success("建档成功", id);
	}
	
	/**
	 * 更新包裹基础资料（仅待入库可改）
	 */
	@SaCheckRole(value = {RoleCodes.ADMIN, RoleCodes.WAREHOUSE_MANAGER}, mode = SaMode.OR, type = StpKit.SYS_USER_TYPE)
	@PutMapping
	public Result<Void> updateParcel(@RequestBody @Validated(RequestGroup.Update.class) ParcelDTO parcelDTO) {
		parcelService.updateParcel(parcelDTO);
		return Result.success("更新成功");
	}
	
	/**
	 * 绑定/换绑 RFID 标签
	 */
	@SaCheckRole(value = {RoleCodes.ADMIN, RoleCodes.WAREHOUSE_MANAGER}, mode = SaMode.OR, type = StpKit.SYS_USER_TYPE)
	@PutMapping("/rfid")
	public Result<Void> bindRfid(@RequestBody @Validated ParcelBindRfidDTO parcelBindRfidDTO) {
		parcelService.bindRfid(parcelBindRfidDTO);
		return Result.success("绑定成功");
	}
	
	/**
	 * 分页查询包裹
	 */
	@GetMapping("/page")
	public Result<PageResult<ParcelVO>> getParcelPage(@NotNull(message = "页码不能为空") @Min(value = 1, message = "页码最小为1") Integer number,
	                                                  @NotNull(message = "每页大小不能为空") @Min(value = 1, message = "每页大小最小为1") @Max(value = 100, message = "每页大小最大为100") Integer limit,
	                                                  QueryParcelDTO condition) {
		PageResult<ParcelVO> result = parcelService.getParcelPage(number, limit, condition);
		return Result.success("查询成功", result);
	}
	
	/**
	 * 按 id 批量取包裹简报：前端把入库、分拣、运单里出现的 parcelId 翻成包裹编号
	 */
	@PostMapping("/brief")
	public Result<List<ParcelBriefVO>> listBrief(@RequestBody @Validated BriefIdsDTO briefIdsDTO) {
		return Result.success("查询成功", parcelService.listBrief(briefIdsDTO.ids()));
	}
	
	/**
	 * 包裹详情
	 */
	@GetMapping("/{id}")
	public Result<ParcelVO> getParcelDetails(@PathVariable Long id) {
		return Result.success("查询成功", parcelService.getParcelDetails(id));
	}
	
	/**
	 * 内部接口：按 RFID 标签匹配包裹（无匹配时 data 为 null）
	 */
	@GetMapping("/internal/match-by-rfid")
	public Result<ParcelMatchVO> matchByRfid(@RequestParam("rfidTag") @NotBlank(message = "RFID标签不能为空") String rfidTag) {
		return Result.success("查询成功", parcelService.matchByRfid(rfidTag));
	}
	
	/**
	 * 内部接口：按订单查询包裹简要列表（logistics 发车/签收联动用）
	 */
	@GetMapping("/internal/list-by-order")
	public Result<List<ParcelMatchVO>> listByOrder(@RequestParam("orderId") @NotNull(message = "订单id不能为空") Long orderId) {
		List<ParcelMatchVO> parcels = parcelService.listByOrder(orderId).stream()
				.map(vo -> new ParcelMatchVO(vo.getId(), vo.getOrderId(), vo.getParcelNo(),
						vo.getRfidTag(), vo.getDeclaredWeight(), vo.getStatus()))
				.toList();
		return Result.success("查询成功", parcels);
	}
	
	/**
	 * 内部接口：称重回写（计算偏差、标记异常、推进包裹与订单状态）
	 */
	@PutMapping("/internal/weigh-result")
	public Result<Void> weighResult(@RequestBody @Validated ParcelWeighDTO parcelWeighDTO) {
		parcelService.weighResult(parcelWeighDTO);
		return Result.success("回写成功");
	}
	
	/**
	 * 内部接口：包裹状态推进（入库/分拣/出库/运输/签收）
	 */
	@PutMapping("/internal/advance")
	public Result<Void> advance(@RequestBody @Validated ParcelAdvanceDTO parcelAdvanceDTO) {
		parcelService.advance(parcelAdvanceDTO);
		return Result.success("流转成功");
	}
}
