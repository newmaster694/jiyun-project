package com.jiyun.admin.service;

import com.baomidou.mybatisplus.spring.service.IService;
import com.jiyun.admin.domain.entity.SysPermission;

import java.util.List;

public interface ISysPermissionService extends IService<SysPermission> {
	List<SysPermission> getPerListByRoleIds(List<Long> ids);
}
