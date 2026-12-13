package com.jiyun.admin.domain.vo;

import lombok.Data;

/**
 * 下拉选择器用的用户精简信息。
 * <p>
 * 单独开一个 VO 而不是复用 {@link SysUserVO}：这个接口是登录级而不是管理员级，
 * 身份证、手机号这些字段一旦跟着 VO 全量返回，任何登录员工都能拖走全员名册。
 */
@Data
public class UserOptionVO {
	
	private Long id;
	
	private String username;
	
	private String realName;
	
	/**
	 * 当前所属仓库，前端用它标出「改绑会从别的仓库把人抢过来」
	 */
	private Long warehouseId;
}
