package com.jiyun.logistics.domain.vo;

import com.jiyun.logistics.domain.enums.VerifyResult;
import lombok.AllArgsConstructor;
import lombok.Data;

import java.time.LocalDateTime;

/**
 * 防伪验证结果（公开接口返回，假码时不携带面单信息防探测）
 */
@Data
@AllArgsConstructor
public class VerifyResultVO {
	private VerifyResult result;
	private String waybillNo;
	private LocalDateTime expireTime;

	/**
	 * 验证结果中文描述
	 */
	public String getResultDesc() {
		return result == null ? null : result.getDesc();
	}
}
