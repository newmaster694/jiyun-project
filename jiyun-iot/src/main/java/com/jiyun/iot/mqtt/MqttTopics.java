package com.jiyun.iot.mqtt;

/**
 * MQTT 主题约定（任务书 2.5：EMQX 主题订阅/发布）
 */
public final class MqttTopics {
	
	/**
	 * 环境数据上报 warehouse/env/{nodeId}，5s 周期
	 */
	public static final String ENV_REPORT_PREFIX = "warehouse/env/";
	
	/**
	 * 入库称重/RFID 上报 warehouse/inbound/{deviceId}
	 */
	public static final String INBOUND_REPORT_PREFIX = "warehouse/inbound/";
	
	/**
	 * 分拣结果回报 sort/result/{deviceId}
	 */
	public static final String SORT_RESULT_PREFIX = "sort/result/";
	
	private MqttTopics() {
	}
	
	/**
	 * 分拣指令下发 sort/cmd/{deviceId}
	 */
	public static String sortCmd(long deviceId) {
		return "sort/cmd/" + deviceId;
	}
	
	/**
	 * 环境联动控制下发 env/control/{deviceId}（排风扇/声光报警继电器）
	 */
	public static String envControl(long deviceId) {
		return "env/control/" + deviceId;
	}
	
	/**
	 * OTA 升级指令下发 ota/cmd/{deviceId}
	 */
	public static String otaCmd(long deviceId) {
		return "ota/cmd/" + deviceId;
	}
}
