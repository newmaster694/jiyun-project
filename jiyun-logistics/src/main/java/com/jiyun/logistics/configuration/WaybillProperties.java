package com.jiyun.logistics.configuration;

import org.springframework.boot.context.properties.ConfigurationProperties;

/**
 * 电子面单配置
 *
 * @param aesKey      二维码内容 AES 密钥（16字节）
 * @param expireHours 防伪码有效期（小时）
 */
@ConfigurationProperties(prefix = "logistics.waybill")
public record WaybillProperties(String aesKey, int expireHours) {
}
