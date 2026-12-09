package com.jiyun.admin.domain.dto;

import com.jiyun.admin.domain.entity.SysPermission;
import com.jiyun.admin.domain.entity.SysRole;
import lombok.Data;
import lombok.EqualsAndHashCode;

import java.util.List;

@EqualsAndHashCode(callSuper = true)
@Data
public class SysRoleDTO extends SysRole {
	
	/**
	 * 关联的权限id
	 */
	private List<SysPermission> perList;
}
