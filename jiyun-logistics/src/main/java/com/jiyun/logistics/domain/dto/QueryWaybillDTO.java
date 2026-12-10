package com.jiyun.logistics.domain.dto;

public record QueryWaybillDTO(String waybillNo, Long parcelId, Long orderId, Byte oledPushStatus) {
}
