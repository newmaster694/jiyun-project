package com.jiyun.iot.feign.dto;

/**
 * warehouse 服务分拣任务回报入参（与 jiyun-warehouse 的 HandleSortTaskDTO 对齐）
 */
public record SortTaskHandleRequest(Long taskId, String reason) {
}
