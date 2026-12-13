package com.jiyun.order.service;

import com.jiyun.common.model.PageResult;
import com.jiyun.order.domain.dto.ParcelAdvanceDTO;
import com.jiyun.order.domain.dto.ParcelBindRfidDTO;
import com.jiyun.order.domain.dto.ParcelDTO;
import com.jiyun.order.domain.dto.ParcelWeighDTO;
import com.jiyun.order.domain.dto.QueryParcelDTO;
import com.jiyun.order.domain.vo.ParcelBriefVO;
import com.jiyun.order.domain.vo.ParcelMatchVO;
import com.jiyun.order.domain.vo.ParcelVO;

import java.util.List;

/**
 * 包裹管理（任务书 2.2：RFID 绑定、称重校验；2.4：包裹全状态流转）
 */
public interface IParcelService {
	
	/**
	 * 包裹建档（订单需存在且未终态）
	 *
	 * @return 新包裹id
	 */
	Long createParcel(ParcelDTO parcelDTO);
	
	/**
	 * 更新包裹基础资料（仅待入库状态可改）
	 */
	void updateParcel(ParcelDTO parcelDTO);
	
	/**
	 * 绑定/换绑 RFID 标签（全局唯一）
	 */
	void bindRfid(ParcelBindRfidDTO parcelBindRfidDTO);
	
	PageResult<ParcelVO> getParcelPage(Integer number, Integer limit, QueryParcelDTO condition);
	
	ParcelVO getParcelDetails(Long id);
	
	/**
	 * 按订单查询包裹列表
	 */
	List<ParcelVO> listByOrder(Long orderId);
	
	/**
	 * RFID 匹配包裹（服务间内部接口，warehouse 入库质检自动匹配用）
	 *
	 * @return 匹配结果，无此标签时返回 null
	 */
	ParcelMatchVO matchByRfid(String rfidTag);
	
	/**
	 * 称重回写（服务间内部接口）：计算与申报重量的偏差，>5% 标记异常，
	 * 状态推进为"称重完成"，并联动推进订单状态
	 */
	void weighResult(ParcelWeighDTO parcelWeighDTO);
	
	/**
	 * 状态推进（服务间内部接口）：按 ParcelAction 状态机流转并联动订单状态
	 */
	void advance(ParcelAdvanceDTO parcelAdvanceDTO);
	
	/**
	 * 按 id 批量取包裹简报，供前端把入库、分拣、运单里出现的 parcelId 翻成包裹编号
	 */
	List<ParcelBriefVO> listBrief(List<Long> ids);
}
