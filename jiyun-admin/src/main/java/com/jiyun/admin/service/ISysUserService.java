package com.jiyun.admin.service;

import com.jiyun.admin.domain.dto.QuerySysUserDTO;
import com.jiyun.admin.domain.dto.SysUserDTO;
import com.jiyun.admin.domain.dto.WarehouseBindingDTO;
import com.jiyun.admin.domain.vo.SysUserDetailsVO;
import com.jiyun.admin.domain.vo.SysUserVO;
import com.jiyun.admin.domain.vo.UserOptionVO;
import com.jiyun.common.model.PageResult;

import java.util.List;

public interface ISysUserService {
	
	/**
	 * 新增用户接口
	 */
	void addSysUser(SysUserDTO sysUserDTO);
	
	/**
	 * 删除用户接口
	 *
	 * @param ids 用户id 列表
	 */
	void removeUser(List<Long> ids);
	
	/**
	 * 更新用户信息接口
	 *
	 * @param sysUserDTO 更新的用户信息
	 */
	void updateUser(SysUserDTO sysUserDTO);
	
	/**
	 * 分页查询用户信息接口
	 *
	 * @param number    页码
	 * @param limit     每页大小
	 * @param condition 查询条件
	 * @return {@code SysUserVO}
	 */
	PageResult<SysUserVO> getUserPage(Integer number, Integer limit, QuerySysUserDTO condition);
	
	SysUserDetailsVO getUserDetails(Long id);
	
	/**
	 * 按角色码取选择器用的用户精简列表。
	 * <p>
	 * 与 {@link #getUserPage} 的区别是这个接口只给登录级入口用（例如仓管员也要在
	 * 仓库页看到同事姓名），所以字段裁到 id/用户名/真名/所属仓库，且不分页。
	 *
	 * @param roleCode 角色码，与 {@code sys_role.role_code} 一致
	 * @return 该角色下的用户，角色不存在时返回空列表
	 */
	List<UserOptionVO> listUsersByRoleCode(String roleCode);
	
	/**
	 * 全量替换某仓库下指定岗位的人员。
	 * <p>
	 * 差异只在持有该角色的用户里计算，所以把仓库的仓管员换成另一批人
	 * 不会动到同仓库里只挂设备运维角色的账号。
	 * <p>
	 * 但一个人同时挂了仓管员和设备运维时，从仓管员名单里移除他会连带清空
	 * warehouse_id（一个用户只有一个所属仓库），他的设备运维范围也就跟着没了。
	 * 这是「一人一仓库」这个模型的固有约束，不是本方法的分支。
	 * <p>
	 * 改完刷新会话快照，被改绑的人无需重新登录。
	 */
	void bindWarehouseUsers(WarehouseBindingDTO warehouseBindingDTO);
	
	/**
	 * 仓库被删除后解除人员归属：清空这些仓库下所有员工的 warehouse_id，不分角色。
	 * <p>
	 * 两库之间没有外键，删仓库不会级联，所以这一步必须由仓库服务显式调过来。
	 * 同样要刷新会话快照，否则被解绑的人还会按旧仓库读到已经不存在的仓库的数据。
	 *
	 * @param warehouseIds 已删除的仓库 id
	 * @return 被解除归属的用户数
	 */
	int unbindWarehouses(List<Long> warehouseIds);
}
