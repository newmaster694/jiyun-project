package com.jiyun.admin.domain.dto;

import com.jiyun.admin.domain.entity.SysRole;
import com.jiyun.admin.domain.entity.SysUser;
import com.jiyun.common.annotation.CheckUnique;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import org.apache.ibatis.annotations.Insert;

import java.util.List;

@CheckUnique(entity = SysUser.class)
public record SysUserDTO(Long id,
                         @Size(max = 32, message = "用户名最大支持32个字符") @NotBlank(message = "用户名不能为空", groups = Insert.class) String username,
                         @NotBlank(message = "密码不能为空", groups = Insert.class) String password,
                         String realName,
                         @NotBlank(message = "身份证号不能为空", groups = Insert.class) String idCard,
                         String phone,
                         @Email(message = "不受支持的邮箱格式") String email,
                         String remark,
                         List<SysRole> roles
) {
}
