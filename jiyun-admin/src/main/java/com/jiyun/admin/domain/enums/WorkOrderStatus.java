package com.jiyun.admin.domain.enums;

import com.baomidou.mybatisplus.annotation.EnumValue;
import com.fasterxml.jackson.annotation.JsonValue;
import com.jiyun.common.exception.ServiceException;
import lombok.Getter;
import lombok.RequiredArgsConstructor;

import java.util.Arrays;

/**
 * 工单流程状态（work_order.status）
 */
@Getter
@RequiredArgsConstructor
public enum WorkOrderStatus {
	
	PENDING_ASSIGN((byte) 0, "待分配"),
	PENDING_PROCESS((byte) 1, "待处理"),
	PROCESSING((byte) 2, "处理中"),
	PENDING_REVIEW((byte) 3, "待复核"),
	FINISHED((byte) 4, "已完成"),
	CLOSED((byte) 5, "已关闭"),
	REJECTED((byte) 6, "已驳回");
	
	@EnumValue
	@JsonValue
	private final byte code;
	private final String desc;
	
	public static WorkOrderStatus of(Byte code) {
		return Arrays.stream(values())
				.filter(item -> item.code == code)
				.findFirst()
				.orElseThrow(() -> new ServiceException("未知的工单状态：" + code));
	}
}
