package com.jiyun.iot.feign.dto;

import java.util.Map;

/**
 * admin 服务规则引擎自动建单入参（与 jiyun-admin 的 TriggerWorkOrderDTO 对齐）
 */
public record TriggerWorkOrderRequest(String bizType,
                                      Long bizId,
                                      Long alarmId,
                                      Long warehouseId,
                                      String title,
                                      String content,
                                      Map<String, Object> facts) {
}
