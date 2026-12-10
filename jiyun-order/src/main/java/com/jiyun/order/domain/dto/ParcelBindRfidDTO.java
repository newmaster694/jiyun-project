package com.jiyun.order.domain.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

/**
 * 包裹绑定 RFID 标签入参（RC522 现场写卡后登记）
 */
public record ParcelBindRfidDTO(@NotNull(message = "包裹id不能为空") Long parcelId,
                                @NotBlank(message = "RFID标签不能为空") String rfidTag) {
}
