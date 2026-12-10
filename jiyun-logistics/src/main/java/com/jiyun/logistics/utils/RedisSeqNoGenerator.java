package com.jiyun.logistics.utils;

import lombok.RequiredArgsConstructor;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Component;

import java.time.Duration;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;

/**
 * 业务单号生成器：前缀 + yyyyMMdd + 4位当日自增序号（Redis INCR 保证多实例不重复）
 */
@RequiredArgsConstructor
@Component
public class RedisSeqNoGenerator {
	
	private static final DateTimeFormatter DATE_FORMATTER = DateTimeFormatter.BASIC_ISO_DATE;
	
	private final StringRedisTemplate stringRedisTemplate;
	
	public String next(String prefix) {
		String date = LocalDate.now().format(DATE_FORMATTER);
		String key = "jiyun:lgt:no:" + prefix + ":" + date;
		
		Long seq = stringRedisTemplate.opsForValue().increment(key);
		stringRedisTemplate.expire(key, Duration.ofDays(2));
		
		return prefix + date + String.format("%04d", seq);
	}
}
