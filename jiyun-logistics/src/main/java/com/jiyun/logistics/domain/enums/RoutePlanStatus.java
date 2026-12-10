package com.jiyun.logistics.domain.enums;

import com.jiyun.common.exception.ServiceException;
import lombok.Getter;
import lombok.RequiredArgsConstructor;

import java.util.Arrays;
import java.util.Map;
import java.util.Set;

/**
 * 配送方案状态（lgt_route_plan.status），集中定义合法流转：
 * <pre>
 * 已生成 → 配送中(发车) → 已完成(全部途经点签收)
 * 已生成 → 已取消
 * </pre>
 */
@Getter
@RequiredArgsConstructor
public enum RoutePlanStatus {
	
	GENERATED((byte) 0, "已生成"),
	DELIVERING((byte) 1, "配送中"),
	FINISHED((byte) 2, "已完成"),
	CANCELED((byte) 3, "已取消");
	
	private static final Map<RoutePlanStatus, Set<RoutePlanStatus>> TRANSITIONS = Map.of(
			GENERATED, Set.of(DELIVERING, CANCELED),
			DELIVERING, Set.of(FINISHED),
			FINISHED, Set.of(),
			CANCELED, Set.of());
	
	private final byte code;
	private final String desc;
	
	public static RoutePlanStatus of(Byte code) {
		return Arrays.stream(values())
				.filter(item -> item.code == code)
				.findFirst()
				.orElseThrow(() -> new ServiceException("未知的配送方案状态：" + code));
	}
	
	public void checkTransition(RoutePlanStatus target) {
		if (!TRANSITIONS.get(this).contains(target)) {
			throw new ServiceException("当前方案状态[" + desc + "]不允许流转为[" + target.getDesc() + "]");
		}
	}
}
