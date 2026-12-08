package com.jiyun.admin.service;

import com.jiyun.admin.domain.entity.SysPermission;

import java.util.List;

public interface ISysPermissionService {
	List<SysPermission> getPerListByRoleIds(List<Long> ids);
}
