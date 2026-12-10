package com.jiyun.admin.service.impl;

import cn.hutool.core.bean.BeanUtil;
import cn.hutool.core.util.StrUtil;
import cn.hutool.crypto.digest.BCrypt;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.jiyun.admin.dao.CustomerMapper;
import com.jiyun.admin.domain.dto.CustomerDTO;
import com.jiyun.admin.domain.dto.QueryCustomerDTO;
import com.jiyun.admin.domain.entity.Customer;
import com.jiyun.admin.domain.enums.CustomerRole;
import com.jiyun.admin.domain.vo.CustomerVO;
import com.jiyun.admin.service.ICustomerService;
import com.jiyun.common.exception.ServiceException;
import com.jiyun.common.model.PageResult;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@RequiredArgsConstructor
@Service
public class CustomerServiceImpl implements ICustomerService {
	
	private final CustomerMapper customerMapper;
	
	@Transactional(rollbackFor = Exception.class)
	@Override
	public void addCustomer(CustomerDTO customerDTO) {
		Customer customer = BeanUtil.copyProperties(customerDTO, Customer.class);
		customer.setPasswordHash(BCrypt.hashpw(customerDTO.password(), BCrypt.gensalt(10)));
		
		//角色默认为个人，指定时必须是合法枚举值
		String role = customer.getRole();
		if (StrUtil.isBlank(role)) {
			customer.setRole(CustomerRole.PERSONAL.getValue());
		} else if (!CustomerRole.isValid(role)) {
			throw new ServiceException("不受支持的客户角色：" + role);
		}
		
		customer.setIsDelete(false);
		customerMapper.insert(customer);
	}
	
	@Transactional(rollbackFor = Exception.class)
	@Override
	public void removeCustomer(List<Long> ids) {
		List<Customer> customerList = customerMapper.selectByIds(ids);
		if (customerList.isEmpty()) {
			return;
		}
		
		//与系统用户一致：注销前清理唯一字段，释放用户名/手机号/邮箱的占用
		for (Customer item : customerList) {
			LambdaUpdateWrapper<Customer> updateWrapper = new LambdaUpdateWrapper<>();
			updateWrapper.eq(Customer::getId, item.getId())
					.set(Customer::getUsername, "账号已注销")
					.set(Customer::getPhone, null)
					.set(Customer::getEmail, null)
					.set(Customer::getWechatUnionid, null);
			
			customerMapper.update(updateWrapper);
		}
		
		customerMapper.deleteByIds(ids);
	}
	
	@Transactional(rollbackFor = Exception.class)
	@Override
	public void updateCustomer(CustomerDTO customerDTO) {
		Customer customer = BeanUtil.copyProperties(customerDTO, Customer.class);
		
		//密码为空表示不修改密码，传入新密码时才重新加密
		if (StrUtil.isNotBlank(customerDTO.password())) {
			customer.setPasswordHash(BCrypt.hashpw(customerDTO.password(), BCrypt.gensalt(10)));
		}
		
		customerMapper.updateById(customer);
	}
	
	@Override
	public PageResult<CustomerVO> getCustomerPage(Integer number, Integer limit, QueryCustomerDTO condition) {
		LambdaQueryWrapper<Customer> queryWrapper = new LambdaQueryWrapper<>();
		queryWrapper
				.like(StrUtil.isNotBlank(condition.username()), Customer::getUsername, condition.username())
				.like(StrUtil.isNotBlank(condition.phone()), Customer::getPhone, condition.phone())
				.eq(StrUtil.isNotBlank(condition.role()), Customer::getRole, condition.role())
				.orderByDesc(Customer::getId);
		
		Page<Customer> page = customerMapper.selectPage(new Page<>(number, limit), queryWrapper);
		
		List<CustomerVO> records = page.getRecords().stream()
				.map(item -> BeanUtil.copyProperties(item, CustomerVO.class))
				.toList();
		
		return new PageResult<>(records, page.getTotal());
	}
	
	@Override
	public CustomerVO getCustomerDetails(Long id) {
		Customer customer = customerMapper.selectById(id);
		if (customer == null) {
			throw new ServiceException("客户不存在或者已被删除");
		}
		return BeanUtil.copyProperties(customer, CustomerVO.class);
	}
}
