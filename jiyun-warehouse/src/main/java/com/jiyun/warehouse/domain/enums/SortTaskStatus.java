package com.jiyun.warehouse.domain.enums;

import com.baomidou.mybatisplus.annotation.EnumValue;
import com.fasterxml.jackson.annotation.JsonValue;
import lombok.Getter;
import lombok.RequiredArgsConstructor;

/**
 * 分拣任务状态（wms_sort_task.status）
 */
@Getter
@RequiredArgsConstructor
public enum SortTaskStatus {
	
	QUEUED((byte) 0, "排队中"),
	ISSUED((byte) 1, "已下发"),
	EXECUTING((byte) 2, "执行中"),
	SUCCESS((byte) 3, "成功"),
	JAMMED((byte) 4, "卡货"),
	INTERVENED((byte) 5, "人工介入"),
	CANCELED((byte) 6, "取消");
	
	@EnumValue
	@JsonValue
	private final byte code;
	private final String desc;
	
	/**
	 * 是否为终态（成功/人工介入/取消）
	 */
	public boolean isFinal() {
		return this == SUCCESS || this == INTERVENED || this == CANCELED;
	}
}
