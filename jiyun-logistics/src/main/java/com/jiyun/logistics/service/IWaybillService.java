package com.jiyun.logistics.service;

import com.jiyun.common.model.PageResult;
import com.jiyun.logistics.domain.dto.QueryWaybillDTO;
import com.jiyun.logistics.domain.dto.WaybillCreateDTO;
import com.jiyun.logistics.domain.dto.WaybillOledPushDTO;
import com.jiyun.logistics.domain.dto.WaybillVerifyDTO;
import com.jiyun.logistics.domain.entity.LgtWaybill;
import com.jiyun.logistics.domain.entity.LgtWaybillVerify;
import com.jiyun.logistics.domain.vo.VerifyResultVO;
import com.jiyun.logistics.domain.vo.WaybillPrintVO;

import java.util.List;

/**
 * 电子面单与防伪验证（任务书 2.10）
 */
public interface IWaybillService {
	
	/**
	 * 为包裹生成电子面单（一单一面单，AES 加密二维码 + 防伪码 + 有效期）
	 *
	 * @return 新面单id
	 */
	Long createWaybill(WaybillCreateDTO waybillCreateDTO);
	
	/**
	 * 面单内容推送到 OLED 显示设备（经 IoT 服务 MQTT 下发）
	 */
	void pushToOled(WaybillOledPushDTO waybillOledPushDTO);
	
	/**
	 * OLED 显示确认（设备回报）
	 */
	void confirmOled(Long waybillId);
	
	/**
	 * 打印计数 +1
	 */
	void incrementPrint(Long id);
	
	/**
	 * 面单打印/预览数据
	 */
	WaybillPrintVO getPrintData(Long id);
	
	PageResult<LgtWaybill> getWaybillPage(Integer number, Integer limit, QueryWaybillDTO condition);
	
	/**
	 * 扫码防伪验证（公开接口）：判定 真/假/已过期 并落库验证记录
	 *
	 * @param verifyIp 验证来源IP
	 */
	VerifyResultVO verify(WaybillVerifyDTO waybillVerifyDTO, String verifyIp);
	
	/**
	 * 查询某面单的验证记录
	 */
	List<LgtWaybillVerify> listVerifyRecords(Long waybillId);
}
