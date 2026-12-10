package com.jiyun.warehouse.domain.enums;

import com.jiyun.common.exception.ServiceException;
import lombok.Getter;
import lombok.RequiredArgsConstructor;

import java.util.Arrays;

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
	
	private final byte code;
	private final String desc;
	
	public static SortTaskStatus of(Byte code) {
		return Arrays.stream(values())
				.filter(item -> item.code == code)
				.findFirst()
				.orElseThrow(() -> new ServiceException("未知的分拣任务状态：" + code));
	}
	
	/**
	 * 是否为终态（成功/人工介入/取消）
	 */
	public boolean isFinal() {
		return this == SUCCESS || this == INTERVENED || this == CANCELED;
	}
}
