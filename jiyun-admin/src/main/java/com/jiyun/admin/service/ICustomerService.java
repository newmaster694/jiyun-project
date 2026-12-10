package com.jiyun.admin.service;

import com.jiyun.admin.domain.dto.CustomerDTO;
import com.jiyun.admin.domain.dto.QueryCustomerDTO;
import com.jiyun.admin.domain.vo.CustomerVO;
import com.jiyun.common.model.PageResult;

import java.util.List;

public interface ICustomerService {
	
	/**
	 * 新增客户（管理端创建或客户端注册）
	 */
	void addCustomer(CustomerDTO customerDTO);
	
	/**
	 * 删除客户（逻辑删除并清理唯一字段）
	 *
	 * @param ids 客户id列表
	 */
	void removeCustomer(List<Long> ids);
	
	/**
	 * 更新客户资料
	 */
	void updateCustomer(CustomerDTO customerDTO);
	
	/**
	 * 分页查询客户信息
	 *
	 * @param number    页码
	 * @param limit     每页大小
	 * @param condition 查询条件
	 */
	PageResult<CustomerVO> getCustomerPage(Integer number, Integer limit, QueryCustomerDTO condition);
	
	/**
	 * 查询客户详情
	 */
	CustomerVO getCustomerDetails(Long id);
}
