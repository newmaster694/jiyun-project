package com.jiyun.admin.domain.vo;

import lombok.Data;

import java.time.LocalDate;
import java.time.LocalDateTime;

@Data
public class CustomerVO {
	private Long id;
	private String username;
	private String phone;
	private String email;
	private String wechatUnionid;
	private String role;
	private String avatar;
	private LocalDate birthday;
	private String remark;
	private LocalDateTime createAt;
	private LocalDateTime updateAt;
}
