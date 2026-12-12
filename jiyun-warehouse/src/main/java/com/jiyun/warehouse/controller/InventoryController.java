package com.jiyun.warehouse.controller;

import cn.dev33.satoken.annotation.SaCheckRole;
import cn.dev33.satoken.annotation.SaMode;
import com.jiyun.common.security.RoleCodes;
import com.alibaba.excel.EasyExcel;
import com.jiyun.common.exception.ServiceException;
import com.jiyun.common.model.PageResult;
import com.jiyun.common.model.Result;
import com.jiyun.common.security.StpKit;
import com.jiyun.common.validation.RequestGroup;
import com.jiyun.warehouse.domain.dto.InventoryDTO;
import com.jiyun.warehouse.domain.dto.InventoryImportDTO;
import com.jiyun.warehouse.domain.dto.QueryInventoryDTO;
import com.jiyun.warehouse.domain.dto.StockAdjustDTO;
import com.jiyun.warehouse.domain.dto.StockChangeDTO;
import com.jiyun.warehouse.domain.dto.StockTransferDTO;
import com.jiyun.warehouse.domain.vo.ImportResultVO;
import com.jiyun.warehouse.domain.vo.InventoryVO;
import com.jiyun.warehouse.service.IInventoryService;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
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
 * 库存管理接口
 *
 * @author newmaster
 * @version 1.0.0
 */
@Validated
@RequiredArgsConstructor
@RestController
@RequestMapping("/wms/inventory")
public class InventoryController {
	
	private final IInventoryService wmsInventoryService;
	
	/**
	 * 库存建档
	 */
	@SaCheckRole(value = {RoleCodes.ADMIN, RoleCodes.WAREHOUSE_MANAGER}, mode = SaMode.OR, type = StpKit.SYS_USER_TYPE)
	@PostMapping
	public Result<Void> createInventory(@RequestBody @Validated(RequestGroup.Insert.class) InventoryDTO inventoryDTO) {
		wmsInventoryService.createInventory(inventoryDTO);
		return Result.success("建档成功");
	}
	
	/**
	 * 更新库存基础资料
	 */
	@SaCheckRole(value = {RoleCodes.ADMIN, RoleCodes.WAREHOUSE_MANAGER}, mode = SaMode.OR, type = StpKit.SYS_USER_TYPE)
	@PutMapping
	public Result<Void> updateInventory(@RequestBody @Validated(RequestGroup.Update.class) InventoryDTO inventoryDTO) {
		wmsInventoryService.updateInventory(inventoryDTO);
		return Result.success("更新成功");
	}
	
	/**
	 * 删除库存档案
	 */
	@SaCheckRole(value = {RoleCodes.ADMIN, RoleCodes.WAREHOUSE_MANAGER}, mode = SaMode.OR, type = StpKit.SYS_USER_TYPE)
	@DeleteMapping("/{id}")
	public Result<Void> deleteInventory(@PathVariable Long id) {
		wmsInventoryService.removeInventory(id);
		return Result.success("删除成功");
	}
	
	/**
	 * 入库
	 */
	@SaCheckRole(value = {RoleCodes.ADMIN, RoleCodes.WAREHOUSE_MANAGER}, mode = SaMode.OR, type = StpKit.SYS_USER_TYPE)
	@PostMapping("/stock-in")
	public Result<Void> stockIn(@RequestBody @Validated StockChangeDTO stockChangeDTO) {
		wmsInventoryService.stockIn(stockChangeDTO);
		return Result.success("入库成功");
	}
	
	/**
	 * 出库
	 */
	@SaCheckRole(value = {RoleCodes.ADMIN, RoleCodes.WAREHOUSE_MANAGER}, mode = SaMode.OR, type = StpKit.SYS_USER_TYPE)
	@PostMapping("/stock-out")
	public Result<Void> stockOut(@RequestBody @Validated StockChangeDTO stockChangeDTO) {
		wmsInventoryService.stockOut(stockChangeDTO);
		return Result.success("出库成功");
	}
	
	/**
	 * 移库
	 */
	@SaCheckRole(value = {RoleCodes.ADMIN, RoleCodes.WAREHOUSE_MANAGER}, mode = SaMode.OR, type = StpKit.SYS_USER_TYPE)
	@PostMapping("/transfer")
	public Result<Void> transfer(@RequestBody @Validated StockTransferDTO stockTransferDTO) {
		wmsInventoryService.transfer(stockTransferDTO);
		return Result.success("移库成功");
	}
	
	/**
	 * 盘点调整
	 */
	@SaCheckRole(value = {RoleCodes.ADMIN, RoleCodes.WAREHOUSE_MANAGER}, mode = SaMode.OR, type = StpKit.SYS_USER_TYPE)
	@PostMapping("/adjust")
	public Result<Void> adjust(@RequestBody @Validated StockAdjustDTO stockAdjustDTO) {
		wmsInventoryService.adjust(stockAdjustDTO);
		return Result.success("盘点调整成功");
	}
	
	/**
	 * 分页查询库存
	 */
	@GetMapping("/page")
	public Result<PageResult<InventoryVO>> getInventoryPage(@NotNull(message = "页码不能为空") @Min(value = 1, message = "页码最小为1") Integer number,
	                                                        @NotNull(message = "每页大小不能为空") @Min(value = 1, message = "每页大小最小为1") @Max(value = 100, message = "每页大小最大为100") Integer limit,
	                                                        QueryInventoryDTO condition) {
		PageResult<InventoryVO> result = wmsInventoryService.getInventoryPage(number, limit, condition);
		return Result.success("查询成功", result);
	}
	
	/**
	 * 安全库存告警列表
	 */
	@GetMapping("/alerts")
	public Result<List<InventoryVO>> getSafetyAlerts(@RequestParam(value = "warehouseId", required = false) Long warehouseId) {
		return Result.success("查询成功", wmsInventoryService.getSafetyAlerts(warehouseId));
	}
	
	/**
	 * Excel 批量导入库存
	 */
	@SaCheckRole(value = {RoleCodes.ADMIN, RoleCodes.WAREHOUSE_MANAGER}, mode = SaMode.OR, type = StpKit.SYS_USER_TYPE)
	@PostMapping("/import")
	public Result<ImportResultVO> importExcel(@RequestParam("file") MultipartFile file) {
		if (file.isEmpty()) {
			throw new ServiceException("上传文件不能为空");
		}
		ImportResultVO result = wmsInventoryService.importExcel(file);
		return Result.success("导入完成", result);
	}
	
	/**
	 * 下载库存导入模板
	 */
	@GetMapping("/import/template")
	public void downloadTemplate(HttpServletResponse response) throws IOException {
		response.setContentType("application/vnd.openxmlformats-officedocument.spreadsheetml.sheet");
		response.setCharacterEncoding("utf-8");
		
		String fileName = URLEncoder.encode("库存导入模板", StandardCharsets.UTF_8).replaceAll("\\+", "%20");
		response.setHeader("Content-Disposition", "attachment;filename*=utf-8''" + fileName + ".xlsx");
		
		EasyExcel.write(response.getOutputStream(), InventoryImportDTO.class)
				.sheet("库存导入")
				.doWrite(List.of());
	}
}
