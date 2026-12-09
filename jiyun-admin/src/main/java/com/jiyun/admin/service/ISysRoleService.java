package com.jiyun.admin.service;

import com.baomidou.mybatisplus.spring.service.IService;
import com.jiyun.admin.domain.dto.SysRoleDTO;
import com.jiyun.admin.domain.entity.SysRole;

import java.util.List;

public interface ISysRoleService extends IService<SysRole> {
	
	List<SysRole> getUserRoleById(Long id);
	
	void createRole(SysRoleDTO sysRoleDTO);
	
	void updateRole(SysRoleDTO sysRoleDTO);
	
	void deleteRole(List<Long> ids);
}
