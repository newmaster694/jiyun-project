package com.jiyun.admin.service.authentication.impl;

import cn.hutool.core.util.StrUtil;
import cn.hutool.crypto.digest.BCrypt;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.jiyun.admin.dao.SysUserMapper;
import com.jiyun.admin.domain.dto.AuthDTO;
import com.jiyun.admin.domain.entity.SysUser;
import com.jiyun.admin.service.authentication.IAuthTemplate;
import com.jiyun.common.exception.ServiceException;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

@RequiredArgsConstructor
@Service(value = "username")
public class UsernamePasswordImpl implements IAuthTemplate {
	
	private final SysUserMapper sysUserMapper;
	
	@Override
	public Long authentication(AuthDTO authDTO) {
		String username = authDTO.principal();
		String password = authDTO.certificate();
		
		if (StrUtil.isBlank(username) || StrUtil.isBlank(password)) {
			throw new ServiceException("用户名和密码不能为空");
		}
		
		LambdaQueryWrapper<SysUser> queryWrapper = new LambdaQueryWrapper<>();
		queryWrapper.eq(SysUser::getUsername, username);
		
		SysUser user = sysUserMapper.selectOne(queryWrapper);
		if (user == null) {
			throw new ServiceException("用户名或密码错误");
		}
		
		if (!BCrypt.checkpw(password, user.getPasswordHash())) {
			throw new ServiceException("用户名或密码错误");
		}
		
		return user.getId();
	}
}
