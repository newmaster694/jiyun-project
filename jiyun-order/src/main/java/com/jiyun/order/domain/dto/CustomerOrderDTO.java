package com.jiyun.order.domain.dto;

import jakarta.validation.Valid;
import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

import java.math.BigDecimal;
import java.util.List;

/**
 * 客户端下单入参：客户id取自 sys_user 登录态，不由前端传入。
 * <p>
 * warehouseId 是必填的：它同时是订单及其包裹的数据权限归属列，留空会让这些行对
 * WAREHOUSE 范围的仓管员完全不可见（插件按 1 = 0 拒绝），等于隔离形同虚设。
 */
public record CustomerOrderDTO(@NotNull(message = "请选择寄件仓库") Long warehouseId,
                               @NotBlank(message = "收货人不能为空")
                               @Size(max = 50, message = "收货人最大支持50个字符") String receiverName,
                               @NotBlank(message = "收货电话不能为空")
                               @Pattern(regexp = "1[3-9]\\d{9}", message = "收货电话格式不正确") String receiverPhone,
                               @NotBlank(message = "收货地址不能为空")
                               @Size(max = 255, message = "收货地址最大支持255个字符") String receiverAddress,
                               @DecimalMin(value = "-180", message = "经度取值范围为[-180,180]")
                               @DecimalMax(value = "180", message = "经度取值范围为[-180,180]") BigDecimal receiverLng,
                               @DecimalMin(value = "-90", message = "纬度取值范围为[-90,90]")
                               @DecimalMax(value = "90", message = "纬度取值范围为[-90,90]") BigDecimal receiverLat,
                               @Size(max = 255, message = "备注最大支持255个字符") String remark,
                               @NotEmpty(message = "至少需要一个包裹明细") @Valid List<OrderItemDTO> items) {
}
