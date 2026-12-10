package com.jiyun.logistics.domain.dto;

public record QueryRiderDTO(String riderName, String phone, Long warehouseId, Byte workStatus) {
}
