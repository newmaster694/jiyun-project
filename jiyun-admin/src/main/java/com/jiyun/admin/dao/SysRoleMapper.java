package com.jiyun.admin.dao;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.jiyun.admin.domain.entity.SysRole;
import org.apache.ibatis.annotations.Select;

import java.util.List;

public interface SysRoleMapper extends BaseMapper<SysRole> {
	
	@Select("select * from sys_role where id in (select role_id from sys_user_role where user_id = #{id})")
	List<SysRole> selectListByUserId(Long id);
}