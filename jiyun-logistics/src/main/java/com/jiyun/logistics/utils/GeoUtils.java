package com.jiyun.logistics.utils;

import java.math.BigDecimal;

/**
 * 地理距离计算工具
 */
public final class GeoUtils {
	
	/**
	 * 地球平均半径(km)
	 */
	private static final double EARTH_RADIUS_KM = 6371.0;
	
	private GeoUtils() {
	}
	
	/**
	 * Haversine 公式计算两经纬度点球面距离(km)
	 */
	public static double distanceKm(double lng1, double lat1, double lng2, double lat2) {
		double radLat1 = Math.toRadians(lat1);
		double radLat2 = Math.toRadians(lat2);
		double deltaLat = radLat1 - radLat2;
		double deltaLng = Math.toRadians(lng1) - Math.toRadians(lng2);
		
		double a = Math.pow(Math.sin(deltaLat / 2), 2)
				+ Math.cos(radLat1) * Math.cos(radLat2) * Math.pow(Math.sin(deltaLng / 2), 2);
		
		return 2 * EARTH_RADIUS_KM * Math.asin(Math.sqrt(a));
	}
	
	/**
	 * 距离保留两位小数
	 */
	public static BigDecimal round(double km) {
		return BigDecimal.valueOf(km).setScale(2, java.math.RoundingMode.HALF_UP);
	}
}
