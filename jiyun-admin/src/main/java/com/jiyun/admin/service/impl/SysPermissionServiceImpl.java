package com.jiyun.admin.service.impl;

import com.jiyun.admin.dao.SysPermissionMapper;
import com.jiyun.admin.domain.entity.SysPermission;
import com.jiyun.admin.service.ISysPermissionService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.List;

@RequiredArgsConstructor
@Service
public class SysPermissionServiceImpl implements ISysPermissionService {
	private final SysPermissionMapper sysPermissionMapper;
	
	@Override
	public List<SysPermission> getPerListByRoleIds(List<Long> ids) {
		return sysPermissionMapper.selectListByRoleIds(ids);
	}
}
