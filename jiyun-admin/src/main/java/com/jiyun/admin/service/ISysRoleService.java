package com.jiyun.admin.service;

import com.jiyun.admin.domain.entity.SysRole;

import java.util.List;

public interface ISysRoleService {
	
	List<SysRole> getUserRoleById(Long id);
}
