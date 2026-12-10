package com.jiyun.admin.service.authentication.impl;

import cn.dev33.satoken.stp.StpLogic;
import cn.hutool.core.util.StrUtil;
import cn.hutool.crypto.digest.BCrypt;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.jiyun.admin.utils.StpCustomerUtil;
import com.jiyun.admin.dao.CustomerMapper;
import com.jiyun.admin.domain.dto.AuthDTO;
import com.jiyun.admin.domain.entity.Customer;
import com.jiyun.admin.service.authentication.IAuthTemplate;
import com.jiyun.common.exception.ServiceException;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

/**
 * 客户账号密码认证，登录成功后进入客户端会话体系（loginType=customer）
 */
@RequiredArgsConstructor
@Service(value = "customer")
public class CustomerPasswordImpl implements IAuthTemplate {
	
	private final CustomerMapper customerMapper;
	
	@Override
	public Long authentication(AuthDTO authDTO) {
		String username = authDTO.principal();
		String password = authDTO.certificate();
		
		if (StrUtil.isBlank(username) || StrUtil.isBlank(password)) {
			throw new ServiceException("用户名和密码不能为空");
		}
		
		LambdaQueryWrapper<Customer> queryWrapper = new LambdaQueryWrapper<>();
		queryWrapper.eq(Customer::getUsername, username);
		
		Customer customer = customerMapper.selectOne(queryWrapper);
		if (customer == null) {
			throw new ServiceException("用户名或密码错误");
		}
		
		if (!BCrypt.checkpw(password, customer.getPasswordHash())) {
			throw new ServiceException("用户名或密码错误");
		}
		
		return customer.getId();
	}
	
	@Override
	public StpLogic stpLogic() {
		return StpCustomerUtil.STP_LOGIC;
	}
}
