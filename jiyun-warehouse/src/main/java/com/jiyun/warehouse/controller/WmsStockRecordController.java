package com.jiyun.warehouse.controller;

import com.jiyun.common.model.PageResult;
import com.jiyun.common.model.Result;
import com.jiyun.warehouse.domain.dto.QueryStockRecordDTO;
import com.jiyun.warehouse.domain.entity.WmsStockRecord;
import com.jiyun.warehouse.service.IWmsStockRecordService;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import lombok.RequiredArgsConstructor;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * 出入库流水查询接口
 *
 * @author newmaster
 * @version 1.0.0
 */
@Validated
@RequiredArgsConstructor
@RestController
@RequestMapping("/wms/stock-record")
public class WmsStockRecordController {
	
	private final IWmsStockRecordService wmsStockRecordService;
	
	/**
	 * 分页查询出入库流水
	 */
	@GetMapping("/page")
	public Result<PageResult<WmsStockRecord>> getRecordPage(@NotNull(message = "页码不能为空") @Min(value = 1, message = "页码最小为1") Integer number,
	                                                        @NotNull(message = "每页大小不能为空") @Min(value = 1, message = "每页大小最小为1") @Max(value = 100, message = "每页大小最大为100") Integer limit,
	                                                        QueryStockRecordDTO condition) {
		PageResult<WmsStockRecord> result = wmsStockRecordService.getRecordPage(number, limit, condition);
		return Result.success("查询成功", result);
	}
}
