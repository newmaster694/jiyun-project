package com.jiyun.admin.domain.dto;

import jakarta.validation.constraints.NotNull;

import java.util.Map;

/**
 * 规则引擎自动建单入参（供环境监测、入库质检等模块上报异常事实数据）
 */
public record TriggerWorkOrderDTO(String bizType,
                                  Long bizId,
                                  Long alarmId,
                                  Long warehouseId,
                                  String title,
                                  String content,
                                  @NotNull(message = "事实数据不能为空") Map<String, Object> facts) {
}
