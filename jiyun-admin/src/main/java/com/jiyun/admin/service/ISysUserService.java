package com.jiyun.admin.service;

import com.jiyun.admin.domain.dto.QuerySysUserDTO;
import com.jiyun.admin.domain.dto.SysUserDTO;
import com.jiyun.admin.domain.vo.SysUserDetailsVO;
import com.jiyun.admin.domain.vo.SysUserVO;
import com.jiyun.common.model.PageResult;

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
	
	/**
	 * 分页查询用户信息接口
	 *
	 * @param number    页码
	 * @param limit     每页大小
	 * @param condition 查询条件
	 * @return {@code SysUserVO}
	 */
	PageResult<SysUserVO> getUserPage(Integer number, Integer limit, QuerySysUserDTO condition);
	
	SysUserDetailsVO getUserDetails(Long id);
}
