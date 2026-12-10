package com.jiyun.logistics.domain.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.time.LocalDateTime;

/**
 * 轨迹节点上报入参（服务间内部接口，order/warehouse 在业务节点调用）
 */
public record TrackReportDTO(@NotNull(message = "包裹id不能为空") Long parcelId,
                             @NotNull(message = "订单id不能为空") Long orderId,
                             @NotBlank(message = "轨迹节点不能为空") String node,
                             @Size(max = 200, message = "节点描述最大支持200个字符") String nodeDesc,
                             Long warehouseId,
                             Long deviceId,
                             Long operatorId,
                             String operatorName,
                             @Size(max = 255, message = "位置描述最大支持255个字符") String locationDesc,
                             LocalDateTime trackTime) {
}
