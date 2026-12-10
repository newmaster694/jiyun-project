package com.jiyun.logistics.domain.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/**
 * 扫码防伪验证入参（公开接口，消费者/PDA 扫码）
 */
public record WaybillVerifyDTO(@NotBlank(message = "验证码不能为空") String code,
                               @Size(max = 20, message = "来源标识最大支持20个字符") String source) {
}
