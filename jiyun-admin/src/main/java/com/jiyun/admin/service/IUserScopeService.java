package com.jiyun.admin.service;

import com.jiyun.common.security.UserScope;

import java.util.Collection;

public interface IUserScopeService {
	
	/**
	 * 汇总某个账号（员工或客户）的角色码、数据范围与所属仓库。
	 */
	UserScope resolve(Long userId);
	
	/**
	 * 重新计算并写回该用户的会话快照；会话不存在（未登录）时什么也不做。
	 */
	void refreshSession(Long userId);
	
	void refreshSessions(Collection<Long> userIds);
}
