package com.jiyun.logistics.domain.dto;

public record QueryVehicleDTO(String plateNo, Byte vehicleType, Long warehouseId, Byte status) {
}
