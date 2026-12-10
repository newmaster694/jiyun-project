package com.jiyun.logistics.domain.vo;

import lombok.AllArgsConstructor;
import lombok.Data;

import java.time.LocalDateTime;

/**
 * 防伪验证结果（公开接口返回，假码时不携带面单信息防探测）
 */
@Data
@AllArgsConstructor
public class VerifyResultVO {
	private Byte result;
	private String resultDesc;
	private String waybillNo;
	private LocalDateTime expireTime;
}
