package com.jiyun.logistics.route;

import cn.hutool.core.util.StrUtil;
import cn.hutool.http.HttpUtil;
import cn.hutool.json.JSONArray;
import cn.hutool.json.JSONObject;
import cn.hutool.json.JSONUtil;
import com.jiyun.logistics.configuration.BaiduMapProperties;
import jakarta.annotation.Resource;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.util.Locale;

/**
 * 百度地图方向服务 v2 驾车路线规划客户端
 * <p>
 * 文档：https://lbsyun.baidu.com/docs/webapi/directionv2/direction-api-v2
 * 失败语义统一为返回 null（ak 未配置/网络异常/status 非 0/无路线），由调用方决定降级策略。
 */
@Slf4j
@Component
public class BaiduDirectionClient {
	
	@Resource
	private BaiduMapProperties baiduMapProperties;
	
	/**
	 * 规划两点间驾车路线，返回实际行驶里程(km)
	 *
	 * @return 路线里程；ak 未配置、调用失败或无可用路线时为 null
	 */
	public Double drivingDistanceKm(double lng1, double lat1, double lng2, double lat2) {
		if (StrUtil.isBlank(baiduMapProperties.ak())) {
			log.debug("百度地图ak未配置，跳过驾车路线规划");
			return null;
		}
		
		//注意：百度接口的坐标书写顺序为 纬度,经度
		String origin = coordinate(lat1, lng1);
		String destination = coordinate(lat2, lng2);
		try {
			String body = HttpUtil.createGet(baiduMapProperties.drivingUrl())
					.form("ak", baiduMapProperties.ak())
					.form("origin", origin)
					.form("destination", destination)
					.form("coord_type", baiduMapProperties.coordType())
					.form("tactics", baiduMapProperties.tactics())
					.timeout(baiduMapProperties.timeoutMillis())
					.execute()
					.body();
			
			JSONObject json = JSONUtil.parseObj(body);
			int status = json.getInt("status", -1);
			if (status != 0) {
				log.warn("百度驾车路线规划失败：status={}，message={}，origin={}，destination={}",
						status, json.getStr("message"), origin, destination);
				return null;
			}
			
			JSONObject result = json.getJSONObject("result");
			JSONArray routes = result == null ? null : result.getJSONArray("routes");
			if (routes == null || routes.isEmpty()) {
				log.warn("百度驾车路线规划无可用路线：origin={}，destination={}", origin, destination);
				return null;
			}
			
			//routes[0].distance 为方案距离，单位：米
			return routes.getJSONObject(0).getInt("distance", 0) / 1000.0;
		} catch (Exception e) {
			log.warn("调用百度驾车路线规划异常：origin={}，destination={}", origin, destination, e);
			return null;
		}
	}
	
	/**
	 * 百度接口要求经纬度小数点后不超过6位
	 */
	private String coordinate(double lat, double lng) {
		return String.format(Locale.ROOT, "%.6f,%.6f", lat, lng);
	}
}
