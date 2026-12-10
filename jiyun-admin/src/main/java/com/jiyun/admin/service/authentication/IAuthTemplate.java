package com.jiyun.admin.service.authentication;

import cn.dev33.satoken.stp.StpLogic;
import cn.dev33.satoken.stp.StpUtil;
import com.jiyun.admin.domain.dto.AuthDTO;

public interface IAuthTemplate {
	
	/**
	 * 认证并返回登录账号 id
	 */
	Long authentication(AuthDTO authDTO);
	
	/**
	 * 该认证方式对应的会话体系，默认走员工端（StpUtil）；
	 * 客户端等其他账号体系的实现类覆写此方法
	 */
	default StpLogic stpLogic() {
		return StpUtil.stpLogic;
	}
}
