package com.jiyun.common.config;

import com.fasterxml.jackson.databind.ser.std.ToStringSerializer;
import com.fasterxml.jackson.datatype.jsr310.deser.LocalDateDeserializer;
import com.fasterxml.jackson.datatype.jsr310.deser.LocalDateTimeDeserializer;
import com.fasterxml.jackson.datatype.jsr310.deser.LocalTimeDeserializer;
import com.fasterxml.jackson.datatype.jsr310.ser.LocalDateSerializer;
import com.fasterxml.jackson.datatype.jsr310.ser.LocalDateTimeSerializer;
import com.fasterxml.jackson.datatype.jsr310.ser.LocalTimeSerializer;
import org.springframework.boot.autoconfigure.AutoConfiguration;
import org.springframework.boot.autoconfigure.condition.ConditionalOnClass;
import org.springframework.boot.autoconfigure.jackson.Jackson2ObjectMapperBuilderCustomizer;
import org.springframework.context.annotation.Bean;
import org.springframework.http.converter.json.Jackson2ObjectMapperBuilder;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;

/**
 * Jackson 公共序列化配置：
 * <ul>
 *   <li>Long → String：雪花ID 19 位超出 JS Number 安全整数范围，按字符串下发防前端丢精度</li>
 *   <li>LocalDateTime/LocalDate/LocalTime ↔ 固定格式字符串，前后端格式统一</li>
 * </ul>
 */
@AutoConfiguration
@ConditionalOnClass(Jackson2ObjectMapperBuilder.class)
public class JiyunJacksonAutoConfiguration {
	
	private static final DateTimeFormatter DATE_TIME_FORMATTER = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");
	private static final DateTimeFormatter DATE_FORMATTER = DateTimeFormatter.ofPattern("yyyy-MM-dd");
	private static final DateTimeFormatter TIME_FORMATTER = DateTimeFormatter.ofPattern("HH:mm:ss");
	
	@Bean
	public Jackson2ObjectMapperBuilderCustomizer jiyunJacksonCustomizer() {
		return builder -> builder
				.serializerByType(Long.class, ToStringSerializer.instance)
				.serializerByType(Long.TYPE, ToStringSerializer.instance)
				.serializerByType(LocalDateTime.class, new LocalDateTimeSerializer(DATE_TIME_FORMATTER))
				.serializerByType(LocalDate.class, new LocalDateSerializer(DATE_FORMATTER))
				.serializerByType(LocalTime.class, new LocalTimeSerializer(TIME_FORMATTER))
				.deserializerByType(LocalDateTime.class, new LocalDateTimeDeserializer(DATE_TIME_FORMATTER))
				.deserializerByType(LocalDate.class, new LocalDateDeserializer(DATE_FORMATTER))
				.deserializerByType(LocalTime.class, new LocalTimeDeserializer(TIME_FORMATTER));
	}
}
