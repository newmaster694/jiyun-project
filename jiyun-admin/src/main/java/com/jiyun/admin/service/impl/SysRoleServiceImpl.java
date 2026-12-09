package com.jiyun.admin.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.spring.service.impl.ServiceImpl;
import com.jiyun.admin.dao.SysRoleMapper;
import com.jiyun.admin.dao.SysRolePermissionMapper;
import com.jiyun.admin.domain.dto.SysRoleDTO;
import com.jiyun.admin.domain.entity.SysPermission;
import com.jiyun.admin.domain.entity.SysRole;
import com.jiyun.admin.domain.entity.SysRolePermission;
import com.jiyun.admin.service.ISysRoleService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@RequiredArgsConstructor
@Service
public class SysRoleServiceImpl extends ServiceImpl<SysRoleMapper, SysRole> implements ISysRoleService {
	
	private final SysRoleMapper sysRoleMapper;
	
	private final SysRolePermissionMapper sysRolePermissionMapper;
	
	@Override
	public List<SysRole> getUserRoleById(Long id) {
		return sysRoleMapper.selectListByUserId(id);
	}
	
	@Override
	public void createRole(SysRoleDTO sysRoleDTO) {
		save(sysRoleDTO);
		
		List<SysPermission> perList = sysRoleDTO.getPerList();
		if (perList != null && !perList.isEmpty()) {
			List<SysRolePermission> list = perList.stream()
					.map(item -> new SysRolePermission(sysRoleDTO.getId(), item.getId())).toList();
			sysRolePermissionMapper.insert(list);
		}
	}
	
	@Transactional
	@Override
	public void updateRole(SysRoleDTO sysRoleDTO) {
		updateById(sysRoleDTO);
		
		List<SysPermission> perList = sysRoleDTO.getPerList();
		if (perList != null && !perList.isEmpty()) {
			//删掉原来的角色-权限记录
			LambdaQueryWrapper<SysRolePermission> queryWrapper = new LambdaQueryWrapper<>();
			queryWrapper.eq(SysRolePermission::getRoleId, sysRoleDTO.getId());
			
			sysRolePermissionMapper.delete(queryWrapper);
			
			//插入新的记录
			List<SysRolePermission> list = perList.stream()
					.map(item -> new SysRolePermission(sysRoleDTO.getId(), item.getId())).toList();
			sysRolePermissionMapper.insert(list);
		}
	}
	
	@Transactional
	@Override
	public void deleteRole(List<Long> ids) {
		removeByIds(ids);
		
		LambdaQueryWrapper<SysRolePermission> queryWrapper = new LambdaQueryWrapper<>();
		queryWrapper.in(SysRolePermission::getRoleId, ids);
		
		sysRolePermissionMapper.delete(queryWrapper);
	}
}
