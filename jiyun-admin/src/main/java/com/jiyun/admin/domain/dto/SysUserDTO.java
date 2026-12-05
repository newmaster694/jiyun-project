package com.jiyun.admin.domain.dto;

import com.jiyun.admin.domain.entity.SysRole;
import com.jiyun.admin.domain.entity.SysUser;
import com.jiyun.common.annotation.CheckUnique;

import java.util.List;

@CheckUnique(entity = SysUser.class)
public record SysUserDTO(
		Long id,
		String username,
		String password,
		String realName,
		String idCard,
		String phone,
		String email,
		String remark,
		List<SysRole> roles
) { }
