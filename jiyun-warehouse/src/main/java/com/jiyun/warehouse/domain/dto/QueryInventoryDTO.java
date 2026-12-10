package com.jiyun.warehouse.domain.dto;

public record QueryInventoryDTO(Long warehouseId, Long locationId, String skuCode, String skuName, String category, Boolean belowSafety) {
}
