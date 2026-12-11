package com.jiyun.admin.service.impl;

import com.baomidou.mybatisplus.spring.service.impl.ServiceImpl;
import com.jiyun.admin.dao.SysRoleMapper;
import com.jiyun.admin.dao.SysUserRoleMapper;
import com.jiyun.admin.domain.entity.SysRole;
import com.jiyun.admin.service.IEmployeeScopeService;
import com.jiyun.admin.service.ISysRoleService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Collection;
import java.util.List;
import java.util.Objects;

@RequiredArgsConstructor
@Service
public class SysRoleServiceImpl extends ServiceImpl<SysRoleMapper, SysRole> implements ISysRoleService {
	
	private final SysRoleMapper sysRoleMapper;
	private final SysUserRoleMapper sysUserRoleMapper;
	private final IEmployeeScopeService employeeScopeService;
	
	@Override
	public List<SysRole> getUserRoleById(Long id) {
		return sysRoleMapper.selectListByUserId(id);
	}
	
	/**
	 * 角色的 dataScope / roleCode 变更会同时影响接口鉴权和数据权限范围，
	 * 而这两者在其它服务里都是登录时写进会话的快照，所以改完必须刷新持有者的会话。
	 */
	@Override
	public boolean updateById(SysRole entity) {
		boolean updated = super.updateById(entity);
		if (updated) {
			employeeScopeService.refreshSessions(affectedUserIds(List.of(entity.getId())));
		}
		return updated;
	}
	
	@Transactional(rollbackFor = Exception.class)
	@Override
	public boolean removeByIds(Collection<?> ids) {
		// 必须先取受影响的用户：删掉关联关系之后就查不到了
		List<Long> userIds = affectedUserIds(ids);
		boolean removed = super.removeByIds(ids);
		if (removed) {
			employeeScopeService.refreshSessions(userIds);
		}
		return removed;
	}
	
	private List<Long> affectedUserIds(Collection<?> roleIds) {
		return roleIds.stream()
				.filter(Objects::nonNull)
				.map(id -> Long.valueOf(id.toString()))
				.distinct()
				.map(sysUserRoleMapper::selectUserList)
				.flatMap(Collection::stream)
				.toList();
	}
}
