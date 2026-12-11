package com.jiyun.admin.service;

import com.jiyun.common.security.EmployeeScope;

import java.util.Collection;

public interface IEmployeeScopeService {
	
	/**
	 * 汇总某个员工的角色码、数据范围与所属仓库。
	 */
	EmployeeScope resolve(Long userId);
	
	/**
	 * 重新计算并写回该员工的会话快照；会话不存在（未登录）时什么也不做。
	 */
	void refreshSession(Long userId);
	
	void refreshSessions(Collection<Long> userIds);
}
