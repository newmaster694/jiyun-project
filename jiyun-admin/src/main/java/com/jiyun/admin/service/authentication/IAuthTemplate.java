package com.jiyun.admin.service.authentication;

import com.jiyun.admin.domain.dto.AuthDTO;

public interface IAuthTemplate {
	
	Long authentication(AuthDTO authDTO);
}
