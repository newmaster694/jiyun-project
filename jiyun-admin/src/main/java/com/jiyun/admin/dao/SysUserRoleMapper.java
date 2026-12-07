package com.jiyun.admin.dao;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.jiyun.admin.domain.entity.SysUserRole;
import org.apache.ibatis.annotations.Select;

import java.util.List;

public interface SysUserRoleMapper extends BaseMapper<SysUserRole> {
	
	@Select("select * from sys_user_role where role_id = (select id from sys_role where role_code = #{roleCode})")
	List<Long> selectUserIdByRoleCode(String roleCode);
}