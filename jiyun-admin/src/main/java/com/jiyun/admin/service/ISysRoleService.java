package com.jiyun.admin.service;

import com.baomidou.mybatisplus.spring.service.IService;
import com.jiyun.admin.domain.entity.SysRole;

import java.util.List;

public interface ISysRoleService extends IService<SysRole> {
	
	/**
	 * 添加角色
	 */
	void createRole(SysRole sysRole);
	
	/**
	 * 更新角色
	 */
	void updateRole(SysRole sysRole);
	
	List<SysRole> getUserRoleById(Long id);
}
