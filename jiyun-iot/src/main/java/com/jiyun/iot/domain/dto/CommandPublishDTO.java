package com.jiyun.iot.domain.dto;

import jakarta.validation.constraints.NotBlank;

/**
 * MQTT 指令发布入参（服务间内部接口，供 warehouse 下发分拣指令等）
 */
public record CommandPublishDTO(@NotBlank(message = "topic不能为空") String topic,
                                @NotBlank(message = "payload不能为空") String payload) {
}
