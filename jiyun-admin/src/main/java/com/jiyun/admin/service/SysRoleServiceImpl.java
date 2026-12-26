package com.jiyun.admin.service;

import cn.hutool.core.util.StrUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.spring.service.impl.ServiceImpl;
import com.jiyun.admin.dao.SysRoleMapper;
import com.jiyun.admin.dao.SysUserRoleMapper;
import com.jiyun.admin.domain.entity.SysRole;
import com.jiyun.common.exception.ServiceException;
import jakarta.annotation.Resource;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Collection;
import java.util.List;
import java.util.Objects;

@Service
public class SysRoleServiceImpl extends ServiceImpl<SysRoleMapper, SysRole> implements SysRoleService {
	
	@Resource
	private SysRoleMapper sysRoleMapper;
	@Resource
	private SysUserRoleMapper sysUserRoleMapper;
	@Resource
	private UserScopeService userScopeService;
	
	@Override
	public List<SysRole> getUserRoleById(Long id) {
		return sysRoleMapper.selectListByUserId(id);
	}
	
	@Override
	public void createRole(SysRole sysRole) {
		checkRoleCodeUnique(sysRole.getRoleCode(), null);
		this.save(sysRole);
	}
	
	@Override
	public void updateRole(SysRole sysRole) {
		checkRoleCodeUnique(sysRole.getRoleCode(), sysRole.getId());
		this.updateById(sysRole);
	}
	
	/**
	 * 校验角色代码唯一，更新场景排除自身
	 */
	private void checkRoleCodeUnique(String roleCode, Long excludeId) {
		if (StrUtil.isBlank(roleCode)) {
			return;
		}
		
		LambdaQueryWrapper<SysRole> queryWrapper = new LambdaQueryWrapper<>();
		queryWrapper.eq(SysRole::getRoleCode, roleCode)
				.ne(excludeId != null, SysRole::getId, excludeId);
		
		if (this.count(queryWrapper) > 0) {
			throw new ServiceException("角色代码已被注册");
		}
	}
	
	/**
	 * 更新与删除用户都需要重新刷新会话以确认新的用户数据范围
	 */
	@Override
	public boolean updateById(SysRole entity) {
		boolean updated = super.updateById(entity);
		if (updated) {
			userScopeService.refreshSessions(affectedUserIds(List.of(entity.getId())));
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
			userScopeService.refreshSessions(userIds);
		}
		return removed;
	}
	
	private List<Long> affectedUserIds(Collection<?> roleIds) {
		return roleIds.stream()
				.filter(Objects::nonNull)//将空值过滤掉
				.map(id -> Long.valueOf(id.toString()))
				.distinct()
				.map(sysUserRoleMapper::selectUserList)
				.flatMap(Collection::stream)
				.toList();
	}
}
