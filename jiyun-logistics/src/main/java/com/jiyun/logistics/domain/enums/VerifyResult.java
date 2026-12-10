package com.jiyun.logistics.domain.enums;

import lombok.Getter;
import lombok.RequiredArgsConstructor;

/**
 * 面单防伪验证结果（lgt_waybill_verify.verify_result，任务书 2.10-(2)）
 */
@Getter
@RequiredArgsConstructor
public enum VerifyResult {
	
	REAL((byte) 1, "真"),
	FAKE((byte) 2, "假(解密失败/不匹配)"),
	EXPIRED((byte) 3, "已过期");
	
	private final byte code;
	private final String desc;
}
