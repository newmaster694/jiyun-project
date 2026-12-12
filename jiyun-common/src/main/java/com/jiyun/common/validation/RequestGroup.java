package com.jiyun.common.validation;

/**
 * Bean Validation 分组标记，配合 {@code @Validated(RequestGroup.Insert.class)} 使用。
 * <p>
 * 新增和更新对同一个 DTO 的校验要求不同（新增时 id 必须为空、更新时必填），
 * 用分组可以让一份 DTO 同时服务两种场景。原先各服务在自家 common 包里各写一份，
 * 内容完全相同，统一收敛到这里。
 */
public class RequestGroup {
	
	/**
	 * 新增分组
	 */
	public interface Insert {}
	
	/**
	 * 更新分组
	 */
	public interface Update {}
}
