package com.jiyun.admin.service;

import com.jiyun.admin.domain.dto.SysUserDTO;

import java.util.List;

public interface ISysUserService {
	
	/**
	 * 新增用户接口
	 */
	void addSysUser(SysUserDTO sysUserDTO);
	
	/**
	 * 删除用户接口
	 *
	 * @param ids 用户id 列表
	 */
	void removeUser(List<Long> ids);
	
	/**
	 * 更新用户信息接口
	 *
	 * @param sysUserDTO 更新的用户信息
	 */
	void updateUser(SysUserDTO sysUserDTO);
}
