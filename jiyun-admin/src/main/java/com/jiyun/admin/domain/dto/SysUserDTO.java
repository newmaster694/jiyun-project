package com.jiyun.admin.domain.dto;

import com.jiyun.admin.domain.entity.SysRole;
import com.jiyun.admin.domain.entity.SysUser;
import com.jiyun.common.annotation.CheckUnique;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.Size;

import java.util.List;

@CheckUnique(entity = SysUser.class)
public record SysUserDTO(Long id,
                         @Size(max = 32, message = "用户名最大支持32个字符") String username, String password, String realName, String idCard, String phone,
                         @Email(message = "不受支持的邮箱格式") String email, String remark,
                         List<SysRole> roles
) {
}
