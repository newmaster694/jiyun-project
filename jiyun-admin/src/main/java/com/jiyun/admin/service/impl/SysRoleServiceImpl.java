package com.jiyun.admin.service.impl;

import com.baomidou.mybatisplus.spring.service.impl.ServiceImpl;
import com.jiyun.admin.dao.SysRoleMapper;
import com.jiyun.admin.domain.entity.SysRole;
import com.jiyun.admin.service.ISysRoleService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.List;

@RequiredArgsConstructor
@Service
public class SysRoleServiceImpl extends ServiceImpl<SysRoleMapper, SysRole> implements ISysRoleService {
	
	private final SysRoleMapper sysRoleMapper;
	
	@Override
	public List<SysRole> getUserRoleById(Long id) {
		return sysRoleMapper.selectListByUserId(id);
	}
}
