package com.jiyun.iot.service.alarm;

import com.jiyun.iot.domain.entity.AlarmRecord;
import com.jiyun.iot.domain.enums.AlarmSourceType;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;

/**
 * 告警规则引擎：对各业务源上报的指标值评估启用的告警规则
 */
public interface AlarmEngine {
	
	/**
	 * 评估指定告警源的一批指标值，命中规则时产生告警
	 * <p>
	 * 内置两道防告警风暴机制：
	 * <ul>
	 *   <li>duration_sec：指标需持续超阈值 N 秒才触发（Redis 记录首次超阈值时间）</li>
	 *   <li>冷却：同规则同设备存在"未处理"告警时不重复产生</li>
	 * </ul>
	 *
	 * @param source      告警源
	 * @param metrics     指标值集合（如 temperature=42.5、smoke=800）
	 * @param deviceId    相关设备（可空）
	 * @param warehouseId 相关仓库（可空）
	 * @param bizId       相关业务ID（可空）
	 * @return 本次新产生的告警记录
	 */
	List<AlarmRecord> evaluate(AlarmSourceType source, Map<String, BigDecimal> metrics,
	                           Long deviceId, Long warehouseId, Long bizId);
}
