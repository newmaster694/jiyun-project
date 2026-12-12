package com.jiyun.admin.service.impl;

import cn.dev33.satoken.session.SaSession;
import com.jiyun.admin.dao.SysRoleMapper;
import com.jiyun.admin.dao.SysUserMapper;
import com.jiyun.admin.domain.entity.SysRole;
import com.jiyun.admin.domain.entity.SysUser;
import com.jiyun.admin.service.IEmployeeScopeService;
import com.jiyun.common.security.DataScope;
import com.jiyun.common.security.EmployeeScope;
import com.jiyun.common.security.StpKit;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.Collection;
import java.util.List;
import java.util.Objects;

@RequiredArgsConstructor
@Service
public class EmployeeScopeServiceImpl implements IEmployeeScopeService {
	
	private final SysUserMapper sysUserMapper;
	private final SysRoleMapper sysRoleMapper;
	
	@Override
	public EmployeeScope resolve(Long userId) {
		SysUser user = sysUserMapper.selectById(userId);
		List<SysRole> roles = sysRoleMapper.selectListByUserId(userId);
		
		List<String> roleCodes = roles.stream()
				.map(SysRole::getRoleCode)
				.filter(Objects::nonNull)
				.toList();
		
		// 多角色取范围最大的，避免「仓管员 + 管理员」被降级成只看自己仓库；
		// 一个角色都没挂时落到最保守的 SELF
		DataScope dataScope = roles.stream()
				.map(role -> DataScope.parse(role.getDataScope()))
				.reduce(DataScope.SELF, DataScope::widest);
		
		return new EmployeeScope(roleCodes, dataScope, user == null ? null : user.getWarehouseId());
	}
	
	@Override
	public void refreshSession(Long userId) {
		if (userId == null) {
			return;
		}
		// false 表示不创建会话：该员工当前没登录，重算也没有落点，等他下次登录自然拿到新快照
		SaSession session = StpKit.SYS_USER.getSessionByLoginId(userId, false);
		if (session == null) {
			return;
		}
		resolve(userId).write(session);
	}
	
	@Override
	public void refreshSessions(Collection<Long> userIds) {
		userIds.stream().filter(Objects::nonNull).distinct().forEach(this::refreshSession);
	}
}
