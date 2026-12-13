package com.jiyun.admin.controller;

import cn.dev33.satoken.annotation.SaCheckRole;
import cn.dev33.satoken.annotation.SaMode;
import com.jiyun.common.security.RoleCodes;
import com.jiyun.admin.anno.OperLog;
import com.jiyun.admin.domain.enums.OperationType;
import com.jiyun.admin.domain.dto.AuthDTO;
import com.jiyun.admin.domain.dto.QuerySysUserDTO;
import com.jiyun.admin.domain.dto.RoleFilterDTO;
import com.jiyun.admin.domain.dto.SysUserDTO;
import com.jiyun.admin.domain.dto.UnbindWarehouseDTO;
import com.jiyun.admin.domain.dto.UserBriefDTO;
import com.jiyun.admin.domain.dto.WarehouseBindingDTO;
import com.jiyun.admin.domain.vo.SysUserDetailsVO;
import com.jiyun.admin.domain.vo.SysUserVO;
import com.jiyun.admin.domain.vo.UserOptionVO;
import com.jiyun.admin.service.ISysUserService;
import com.jiyun.admin.service.impl.AuthService;
import com.jiyun.common.model.PageResult;
import com.jiyun.common.model.Result;
import com.jiyun.common.security.StpKit;
import com.jiyun.common.validation.RequestGroup;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import lombok.RequiredArgsConstructor;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;

import java.util.List;

/**
 * 系统用户管理接口
 *
 * @author newmaster
 * @version 1.0.0
 */
@Validated
@RequiredArgsConstructor
@RestController
@RequestMapping("/sys/user")
public class SysUserController {
	
	private final ISysUserService sysUserService;
	
	private final AuthService authService;
	
	@OperLog(module = "认证", type = OperationType.LOGIN, content = "系统用户登录")
	@PostMapping("/login/{type}")
	public Result<Void> login(@PathVariable String type, @RequestBody AuthDTO authDTO) {
		authService.createAuthHandler(type, authDTO);
		return Result.success("登录成功");
	}
	
	/**
	 * 退出登录
	 */
	@OperLog(module = "认证", type = OperationType.LOGOUT, content = "系统用户退出登录")
	@PostMapping("/logout")
	public Result<Void> logout() {
		StpKit.SYS_USER.logout();
		return Result.success("退出成功");
	}
	
	/**
	 * 获取当前登录用户的详情信息
	 */
	@GetMapping("/me")
	public Result<SysUserDetailsVO> getCurrentUser() {
		SysUserDetailsVO userDetails = sysUserService.getUserDetails(StpKit.SYS_USER.getLoginIdAsLong());
		return Result.success("查询成功", userDetails);
	}
	
	/**
	 * 创建系统用户
	 *
	 * @param sysUserDTO 用户信息
	 * @return 操作成功消息
	 */
	@OperLog(module = "系统用户", type = OperationType.CREATE, content = "创建系统用户")
	@SaCheckRole(value = RoleCodes.ADMIN, type = StpKit.SYS_USER_TYPE)
	@PostMapping
	public Result<Void> createUser(@RequestBody @Validated(RequestGroup.Insert.class) SysUserDTO sysUserDTO) {
		sysUserService.addSysUser(sysUserDTO);
		return Result.success("操作成功");
	}
	
	/**
	 * 删除系统用户资料
	 *
	 * @param ids 系统用户id
	 * @return 操作成功消息
	 */
	@OperLog(module = "系统用户", type = OperationType.DELETE, content = "删除系统用户")
	@SaCheckRole(value = RoleCodes.ADMIN, type = StpKit.SYS_USER_TYPE)
	@DeleteMapping
	public Result<Void> removeUser(@RequestParam("ids") @NotEmpty(message = "传入的id值不能为空") List<Long> ids) {
		sysUserService.removeUser(ids);
		return Result.success("操作成功");
	}
	
	/**
	 * 更新系统用户资料
	 *
	 * @return 操作成功消息
	 */
	@OperLog(module = "系统用户", type = OperationType.UPDATE, content = "更新系统用户资料")
	@SaCheckRole(value = RoleCodes.ADMIN, type = StpKit.SYS_USER_TYPE)
	@PutMapping
	public Result<Void> updateUser(@RequestBody @Validated(RequestGroup.Update.class) SysUserDTO sysUserDTO) {
		sysUserService.updateUser(sysUserDTO);
		return Result.success("操作成功");
	}
	
	/**
	 * 分页查询系统用户信息
	 */
	@SaCheckRole(value = RoleCodes.ADMIN, type = StpKit.SYS_USER_TYPE)
	@GetMapping("/page")
	public Result<PageResult<SysUserVO>> getUserPage(@NotNull(message = "页码不能为空") @Min(value = 1, message = "页码最小为1") Integer number, @NotNull(message = "每页大小不能为空") @Min(value = 1, message = "每页大小最小为1") @Max(value = 100, message = "每页大小最大为100") Integer limit, QuerySysUserDTO condition) {
		PageResult<SysUserVO> result = sysUserService.getUserPage(number, limit, condition);
		return Result.success("查询成功", result);
	}
	
	/**
	 * 获取系统用户详情接口
	 *
	 * @param id 用户id
	 * @return 用户详情信息
	 */
	@SaCheckRole(value = RoleCodes.ADMIN, type = StpKit.SYS_USER_TYPE)
	@GetMapping("/{id}")
	public Result<SysUserDetailsVO> getUserDetails(@PathVariable Long id) {
		SysUserDetailsVO userDetails = sysUserService.getUserDetails(id);
		return Result.success("查询成功", userDetails);
	}
	
	/**
	 * 按角色取选择器用的用户列表（登录级）
	 * <p>
	 * 刻意不要求 ADMIN：仓库列表页对仓管员、设备运维、客服都是开放的，
	 * 他们也要能把「负责人」看成姓名而不是主键。纯客户账号拿不到这个接口，
	 * 员工名册不对下单方开放。
	 *
	 * @param keyword 用户名/真名的模糊匹配词，客户这类人数多的角色靠它远程搜
	 */
	@SaCheckRole(value = {RoleCodes.ADMIN, RoleCodes.WAREHOUSE_MANAGER, RoleCodes.DEVICE_OPS,
			RoleCodes.CUSTOMER_SERVICE}, mode = SaMode.OR, type = StpKit.SYS_USER_TYPE)
	@GetMapping("/options")
	public Result<List<UserOptionVO>> getUserOptions(@RequestParam("roleCode")
	@NotBlank(message = "角色码不能为空") String roleCode,
	                                                   @RequestParam(value = "keyword", required = false) String keyword) {
		return Result.success("查询成功", sysUserService.listUsersByRoleCode(roleCode, keyword));
	}
	
	/**
	 * 按 id 批量取用户展示信息（登录级）：前端把列表和详情里的主键翻成姓名用
	 */
	@SaCheckRole(value = {RoleCodes.ADMIN, RoleCodes.WAREHOUSE_MANAGER, RoleCodes.DEVICE_OPS,
			RoleCodes.CUSTOMER_SERVICE}, mode = SaMode.OR, type = StpKit.SYS_USER_TYPE)
	@PostMapping("/brief")
	public Result<List<UserOptionVO>> getUserBrief(@RequestBody @Validated UserBriefDTO userBriefDTO) {
		return Result.success("查询成功", sysUserService.listUsersByIds(userBriefDTO.ids()));
	}
	
	/**
	 * 筛出这批用户里持有指定角色的那部分（服务间内部接口，仅 Same-Token 凭证，见 SaTokenConfig）
	 * <p>
	 * 给订单服务代客下单和 Excel 导入校验「这个客户 id 是不是真的存在」：
	 * sys_user 在 jiyun-system 库，订单库没有外键也查不到，只能问过来。
	 *
	 * @return 命中的用户 id
	 */
	@PostMapping("/internal/check-role")
	public Result<List<Long>> checkUserRole(@RequestBody @Validated RoleFilterDTO roleFilterDTO) {
		return Result.success("校验完成",
				sysUserService.filterUserIdsByRole(roleFilterDTO.userIds(), roleFilterDTO.roleCode()));
	}
	
	/**
	 * 全量替换某仓库下指定岗位的人员
	 * <p>
	 * 归属只写 sys_user.warehouse_id 这一列，也就是数据权限插件读的那一列，
	 * 所以换绑完当场生效，不需要被绑的人重新登录。
	 */
	@OperLog(module = "系统用户", type = OperationType.UPDATE, content = "换绑仓库人员")
	@SaCheckRole(value = RoleCodes.ADMIN, type = StpKit.SYS_USER_TYPE)
	@PutMapping("/warehouse-binding")
	public Result<Void> bindWarehouseUsers(@RequestBody @Validated WarehouseBindingDTO warehouseBindingDTO) {
		sysUserService.bindWarehouseUsers(warehouseBindingDTO);
		return Result.success("操作成功");
	}
	
	/**
	 * 仓库删除后解除人员归属（服务间内部接口，仅 Same-Token 凭证，见 SaTokenConfig）
	 * <p>
	 * 由 jiyun-warehouse 在删本地行之前调用：sys_user 和 wms_warehouse 分属两个库，
	 * 没有外键也就没有级联，不显式清就会留下一批指向已删仓库的归属，
	 * 而那批人在仓库页上已经没有入口修了。
	 *
	 * @return 被解除归属的用户数
	 */
	@OperLog(module = "系统用户", type = OperationType.UPDATE, content = "仓库删除后解除归属")
	@PostMapping("/internal/unbind-warehouse")
	public Result<Integer> unbindWarehouse(@RequestBody @Validated UnbindWarehouseDTO unbindWarehouseDTO) {
		int unbound = sysUserService.unbindWarehouses(unbindWarehouseDTO.warehouseIds());
		return Result.success("解绑成功", unbound);
	}
}
