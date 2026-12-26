package com.jiyun.logistics.configuration;

import org.springframework.boot.context.properties.ConfigurationProperties;

/**
 * 百度地图开放平台配置（方向服务 v2 驾车路线规划）
 *
 * @param ak            开发者密钥，https://lbsyun.baidu.com/ 申请；留空时 MAP_API 自动降级为直线距离
 * @param drivingUrl    驾车路线规划 v2 接口地址
 * @param coordType     传入坐标类型：bd09ll(百度经纬度)/bd09mc/gcj02(国测局)/wgs84(GPS原始)
 * @param tactics       算路策略：0 默认（综合时间、距离、拥堵的最优路线）
 * @param timeoutMillis 单次请求超时（毫秒）
 */
@ConfigurationProperties(prefix = "logistics.baidu-map")
public record BaiduMapProperties(String ak, String drivingUrl, String coordType, Integer tactics, Integer timeoutMillis) {
}
