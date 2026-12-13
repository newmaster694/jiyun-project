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
	 * 仓库页看到同事姓名），所以字段裁到 id/用户名/真名/所属仓库。
	 *
	 * @param roleCode 角色码，与 {@code sys_role.role_code} 一致
	 * @param keyword  用户名或真名的模糊匹配词，空表示不过滤
	 * @return 该角色下的用户，最多 {@code OPTION_LIMIT} 条；角色不存在时返回空列表
	 */
	List<UserOptionVO> listUsersByRoleCode(String roleCode, String keyword);
	
	/**
	 * 按 id 批量取用户展示信息，供前端把列表里的主键翻成姓名。
	 * <p>
	 * 已删除的用户不会出现在结果里，调用方需要自己处理「查不到就显示原 id」的回退。
	 */
	List<UserOptionVO> listUsersByIds(List<Long> ids);
	
	/**
	 * 筛出这批用户里持有指定角色、且账号未被删除的那部分。
	 * <p>
	 * 只回 id 不回资料：调用方要的是「这个客户存不存在」这个判定，
	 * 顺带返回姓名等于把用户资料开放给了所有能发起内部调用的服务。
	 *
	 * @return 命中的用户 id，未命中的自然缺席
	 */
	List<Long> filterUserIdsByRole(List<Long> userIds, String roleCode);
	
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
