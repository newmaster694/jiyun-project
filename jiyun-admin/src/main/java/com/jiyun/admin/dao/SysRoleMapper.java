package com.jiyun.admin.dao;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.jiyun.admin.domain.entity.SysRole;

import java.util.List;

public interface SysRoleMapper extends BaseMapper<SysRole> {
	
	List<SysRole> selectListByUserId(Long id);
}