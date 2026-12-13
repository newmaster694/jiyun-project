package com.jiyun.admin.service.authentication;

import com.jiyun.admin.domain.dto.AuthDTO;

/**
 * 登录方式模板：把请求里的凭据换成 sys_user.id。
 * <p>
 * 会话体系不在这里决定——员工和客户都是 sys_user 的行，登录态统一由
 * {@code StpKit.SYS_USER} 签发，新增「手机验证码」「微信授权」等方式时只需要多一个
 * authentication 实现，不需要再拆一套会话。
 */
public interface IAuthTemplate {
	
	/**
	 * 认证并返回登录账号 id
	 */
	Long authentication(AuthDTO authDTO);
}
