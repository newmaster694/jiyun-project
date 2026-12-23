package com.jiyun.admin.domain.dto;

import com.jiyun.admin.domain.entity.SysRole;
import com.jiyun.admin.domain.entity.SysUser;
import com.jiyun.common.annotation.CheckUnique;
import com.jiyun.common.annotation.Unique;
import com.jiyun.common.validation.RequestGroup;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

import java.util.List;

@CheckUnique(entity = SysUser.class, groups = {RequestGroup.Insert.class, RequestGroup.Update.class},
        unique = {@Unique(column = "username", msg = "用户名已被注册"),
                @Unique(column = "idCard", msg = "身份证号已被注册"),
                @Unique(column = "phone", msg = "手机号已被注册"),
                @Unique(column = "email", msg = "邮箱号已被注册")})
public record SysUserDTO(Long id,
                         @Size(max = 32, message = "用户名最大支持32个字符", groups = {RequestGroup.Insert.class, RequestGroup.Update.class})
                         @NotBlank(message = "用户名不能为空", groups = RequestGroup.Insert.class) String username,
                         @NotBlank(message = "密码不能为空", groups = RequestGroup.Insert.class) String password,
                         String realName,
                         /** 员工岗位才需要；客户账号没有身份证，仓库同理不填 */
                         String idCard,
                         String phone,
                         @Email(message = "不受支持的邮箱格式", groups = {RequestGroup.Insert.class, RequestGroup.Update.class}) String email,
                         Long warehouseId,
                         String remark,
                         List<SysRole> roles
) {
}
