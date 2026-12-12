package com.jiyun.admin.domain.dto;

import com.jiyun.admin.domain.entity.Customer;
import com.jiyun.common.annotation.CheckUnique;
import com.jiyun.common.validation.RequestGroup;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

import java.time.LocalDate;

@CheckUnique(entity = Customer.class, groups = {RequestGroup.Insert.class, RequestGroup.Update.class})
public record CustomerDTO(Long id,
                          @NotBlank(message = "用户名不能为空", groups = RequestGroup.Insert.class)
                          @Size(max = 32, message = "用户名最大支持32个字符", groups = {RequestGroup.Insert.class, RequestGroup.Update.class}) String username,
                          @NotBlank(message = "密码不能为空", groups = RequestGroup.Insert.class) String password,
                          @Size(max = 32, message = "手机号最大支持32个字符", groups = {RequestGroup.Insert.class, RequestGroup.Update.class}) String phone,
                          @Email(message = "不受支持的邮箱格式", groups = {RequestGroup.Insert.class, RequestGroup.Update.class}) String email,
                          String wechatUnionid,
                          String role,
                          String avatar,
                          LocalDate birthday,
                          String remark) {
}
