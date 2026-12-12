package com.jiyun.admin.service.authentication;

import cn.dev33.satoken.stp.StpLogic;
import com.jiyun.admin.domain.dto.AuthDTO;
import com.jiyun.common.security.StpKit;

public interface IAuthTemplate {
	
	/**
	 * 认证并返回登录账号 id
	 */
	Long authentication(AuthDTO authDTO);
	
	/**
	 * 该认证方式对应的会话体系，默认走员工端（{@link StpKit#SYS_USER}）；
	 * 客户端等其他账号体系的实现类覆写此方法
	 */
	default StpLogic stpLogic() {
		return StpKit.SYS_USER;
	}
}
