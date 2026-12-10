package com.jiyun.logistics.domain.vo;

import lombok.Data;
import lombok.EqualsAndHashCode;

import java.util.List;

@EqualsAndHashCode(callSuper = true)
@Data
public class RoutePlanDetailsVO extends RoutePlanVO {
	/**
	 * 途经点列表（按配送顺序，前端地图动态连线数据源）
	 */
	private List<RouteStopVO> stops;
}
