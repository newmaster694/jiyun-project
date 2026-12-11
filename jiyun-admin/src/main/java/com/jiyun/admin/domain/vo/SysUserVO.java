package com.jiyun.admin.domain.vo;

import lombok.Data;

import java.time.LocalDateTime;

@Data
public class SysUserVO {
	private Long id;
	private String username;
	private String realName;
	private String idCard;
	private String phone;
	private String email;
	private Long warehouseId;
	private LocalDateTime createAt;
	private LocalDateTime updateAt;
}
