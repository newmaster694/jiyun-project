package com.jiyun.admin.dao;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.jiyun.admin.domain.entity.SysPermission;
import org.apache.ibatis.annotations.Param;

import java.util.List;

public interface SysPermissionMapper extends BaseMapper<SysPermission> {
	
	List<SysPermission> selectListByRoleIds(@Param("ids") List<Long> ids);
}