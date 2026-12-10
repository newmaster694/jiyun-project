package com.jiyun.logistics.domain.enums;

import com.jiyun.common.exception.ServiceException;
import lombok.Getter;
import lombok.RequiredArgsConstructor;

import java.util.Arrays;

/**
 * 物流轨迹节点（lgt_track.node，任务书 2.5-(1)：入库→称重→分拣→出库→运输→签收）
 */
@Getter
@RequiredArgsConstructor
public enum TrackNode {
	
	INBOUND("入库"),
	WEIGH("称重质检"),
	SORT("分拣"),
	OUTBOUND("出库"),
	TRANSPORT("运输"),
	SIGN("签收");
	
	private final String desc;
	
	public static TrackNode of(String name) {
		return Arrays.stream(values())
				.filter(item -> item.name().equals(name))
				.findFirst()
				.orElseThrow(() -> new ServiceException("未知的轨迹节点：" + name));
	}
}
