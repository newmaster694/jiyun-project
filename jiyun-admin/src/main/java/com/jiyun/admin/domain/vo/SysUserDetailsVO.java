package com.jiyun.admin.domain.vo;

import com.jiyun.admin.domain.entity.SysPermission;
import com.jiyun.admin.domain.entity.SysRole;
import lombok.Data;
import lombok.EqualsAndHashCode;

import java.util.List;

@EqualsAndHashCode(callSuper = true)
@Data
public class SysUserDetailsVO extends SysUserVO{
	private List<SysRole> roleList;
	private List<SysPermission> permissionList;
}
