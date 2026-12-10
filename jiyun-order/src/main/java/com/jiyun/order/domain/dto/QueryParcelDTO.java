package com.jiyun.order.domain.dto;

public record QueryParcelDTO(String parcelNo, Long orderId, String rfidTag, Byte status, String category,
                             Boolean weightAbnormal) {
}
