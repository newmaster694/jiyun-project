package com.jiyun.logistics.service.impl;

import cn.hutool.core.bean.BeanUtil;
import cn.hutool.core.util.RandomUtil;
import cn.hutool.core.util.StrUtil;
import cn.hutool.crypto.symmetric.AES;
import cn.hutool.json.JSONUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.jiyun.common.exception.ServiceException;
import com.jiyun.common.model.PageResult;
import com.jiyun.logistics.configuration.WaybillProperties;
import com.jiyun.logistics.dao.LgtWaybillMapper;
import com.jiyun.logistics.dao.LgtWaybillVerifyMapper;
import com.jiyun.logistics.domain.dto.QueryWaybillDTO;
import com.jiyun.logistics.domain.dto.WaybillCreateDTO;
import com.jiyun.logistics.domain.dto.WaybillOledPushDTO;
import com.jiyun.logistics.domain.dto.WaybillVerifyDTO;
import com.jiyun.logistics.domain.entity.LgtWaybill;
import com.jiyun.logistics.domain.entity.LgtWaybillVerify;
import com.jiyun.logistics.domain.enums.VerifyResult;
import com.jiyun.logistics.domain.vo.VerifyResultVO;
import com.jiyun.logistics.domain.vo.WaybillPrintVO;
import com.jiyun.logistics.feign.FeignResult;
import com.jiyun.logistics.feign.IotCommandClient;
import com.jiyun.logistics.service.IWaybillService;
import com.jiyun.logistics.utils.RedisSeqNoGenerator;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.nio.charset.StandardCharsets;
import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Slf4j
@Service
public class WaybillServiceImpl implements IWaybillService {
	
	private final LgtWaybillMapper lgtWaybillMapper;
	private final LgtWaybillVerifyMapper lgtWaybillVerifyMapper;
	private final RedisSeqNoGenerator redisSeqNoGenerator;
	private final IotCommandClient iotCommandClient;
	private final AES qrCrypto;
	private final WaybillProperties waybillProperties;
	
	public WaybillServiceImpl(LgtWaybillMapper lgtWaybillMapper,
	                          LgtWaybillVerifyMapper lgtWaybillVerifyMapper,
	                          RedisSeqNoGenerator redisSeqNoGenerator,
	                          IotCommandClient iotCommandClient,
	                          WaybillProperties waybillProperties) {
		this.lgtWaybillMapper = lgtWaybillMapper;
		this.lgtWaybillVerifyMapper = lgtWaybillVerifyMapper;
		this.redisSeqNoGenerator = redisSeqNoGenerator;
		this.iotCommandClient = iotCommandClient;
		this.waybillProperties = waybillProperties;
		//二维码内容 = AES(包裹ID:生成时间戳)，无密钥无法伪造合法码
		this.qrCrypto = new AES(waybillProperties.aesKey().getBytes(StandardCharsets.UTF_8));
	}
	
	@Transactional(rollbackFor = Exception.class)
	@Override
	public Long createWaybill(WaybillCreateDTO waybillCreateDTO) {
		//一个包裹只允许一张有效面单
		LambdaQueryWrapper<LgtWaybill> existsWrapper = new LambdaQueryWrapper<>();
		existsWrapper.eq(LgtWaybill::getParcelId, waybillCreateDTO.parcelId());
		if (lgtWaybillMapper.exists(existsWrapper)) {
			throw new ServiceException("该包裹已生成面单，请勿重复生成");
		}
		
		LgtWaybill waybill = new LgtWaybill();
		waybill.setWaybillNo(redisSeqNoGenerator.next("WB"));
		waybill.setParcelId(waybillCreateDTO.parcelId());
		waybill.setOrderId(waybillCreateDTO.orderId());
		waybill.setQrContent(qrCrypto.encryptBase64(
				waybillCreateDTO.parcelId() + ":" + System.currentTimeMillis()));
		waybill.setAntiFakeCode(RandomUtil.randomStringUpper(12));
		waybill.setOledPushStatus((byte) 0);
		waybill.setPrintCount(0);
		waybill.setExpireTime(LocalDateTime.now().plusHours(waybillProperties.expireHours()));
		waybill.setDeleted(false);
		
		lgtWaybillMapper.insert(waybill);
		return waybill.getId();
	}
	
	@Transactional(rollbackFor = Exception.class)
	@Override
	public void pushToOled(WaybillOledPushDTO waybillOledPushDTO) {
		LgtWaybill waybill = getExisting(waybillOledPushDTO.waybillId());
		
		Map<String, Object> payload = new HashMap<>();
		payload.put("waybillId", waybill.getId());
		payload.put("waybillNo", waybill.getWaybillNo());
		payload.put("parcelId", waybill.getParcelId());
		payload.put("antiFakeCode", waybill.getAntiFakeCode());
		payload.put("action", "SHOW_WAYBILL");
		
		FeignResult<Boolean> result;
		try {
			result = iotCommandClient.publish(new IotCommandClient.CommandPublishRequest(
					"oled/cmd/" + waybillOledPushDTO.oledDeviceId(), JSONUtil.toJsonStr(payload)));
		} catch (Exception e) {
			throw new ServiceException("IoT服务不可用，OLED推送失败");
		}
		
		if (result == null || !result.isSuccess()) {
			throw new ServiceException("IoT服务返回异常，OLED推送失败");
		}
		if (!Boolean.TRUE.equals(result.data())) {
			throw new ServiceException("MQTT通道未启用，OLED推送失败");
		}
		
		waybill.setOledDeviceId(waybillOledPushDTO.oledDeviceId());
		waybill.setOledPushStatus((byte) 1);
		lgtWaybillMapper.updateById(waybill);
	}
	
	@Override
	public void confirmOled(Long waybillId) {
		LgtWaybill waybill = getExisting(waybillId);
		if (waybill.getOledPushStatus() != 1) {
			throw new ServiceException("面单尚未下发到OLED设备，无法确认显示");
		}
		
		waybill.setOledPushStatus((byte) 2);
		lgtWaybillMapper.updateById(waybill);
	}
	
	@Override
	public void incrementPrint(Long id) {
		LgtWaybill waybill = getExisting(id);
		waybill.setPrintCount(waybill.getPrintCount() + 1);
		lgtWaybillMapper.updateById(waybill);
	}
	
	@Override
	public WaybillPrintVO getPrintData(Long id) {
		return BeanUtil.copyProperties(getExisting(id), WaybillPrintVO.class);
	}
	
	@Override
	public PageResult<LgtWaybill> getWaybillPage(Integer number, Integer limit, QueryWaybillDTO condition) {
		LambdaQueryWrapper<LgtWaybill> queryWrapper = new LambdaQueryWrapper<>();
		queryWrapper
				.like(StrUtil.isNotBlank(condition.waybillNo()), LgtWaybill::getWaybillNo, condition.waybillNo())
				.eq(condition.parcelId() != null, LgtWaybill::getParcelId, condition.parcelId())
				.eq(condition.orderId() != null, LgtWaybill::getOrderId, condition.orderId())
				.eq(condition.oledPushStatus() != null, LgtWaybill::getOledPushStatus, condition.oledPushStatus())
				.orderByDesc(LgtWaybill::getId);
		
		Page<LgtWaybill> page = lgtWaybillMapper.selectPage(new Page<>(number, limit), queryWrapper);
		return new PageResult<>(page.getRecords(), page.getTotal());
	}
	
	@Transactional(rollbackFor = Exception.class)
	@Override
	public VerifyResultVO verify(WaybillVerifyDTO waybillVerifyDTO, String verifyIp) {
		String code = waybillVerifyDTO.code();
		
		//按二维码密文精确匹配；伪造码无法命中（无 AES 密钥无法生成合法密文）
		LambdaQueryWrapper<LgtWaybill> queryWrapper = new LambdaQueryWrapper<>();
		queryWrapper.eq(LgtWaybill::getQrContent, code);
		LgtWaybill waybill = lgtWaybillMapper.selectOne(queryWrapper);
		
		VerifyResult result;
		if (waybill == null) {
			result = VerifyResult.FAKE;
		} else if (waybill.getExpireTime() != null && LocalDateTime.now().isAfter(waybill.getExpireTime())) {
			result = VerifyResult.EXPIRED;
		} else {
			result = VerifyResult.REAL;
		}
		
		//验证记录落库（waybill_id 非空约束，伪码未知面单时以 0 占位）
		LgtWaybillVerify verify = new LgtWaybillVerify();
		verify.setWaybillId(waybill == null ? 0L : waybill.getId());
		verify.setVerifyCode(StrUtil.maxLength(code, 190));
		verify.setVerifyResult(result.getCode());
		verify.setVerifyIp(verifyIp);
		verify.setVerifySource(StrUtil.blankToDefault(waybillVerifyDTO.source(), "UNKNOWN"));
		lgtWaybillVerifyMapper.insert(verify);
		
		return new VerifyResultVO(result.getCode(), result.getDesc(),
				result == VerifyResult.REAL ? waybill.getWaybillNo() : null,
				result == VerifyResult.REAL ? waybill.getExpireTime() : null);
	}
	
	@Override
	public List<LgtWaybillVerify> listVerifyRecords(Long waybillId) {
		LambdaQueryWrapper<LgtWaybillVerify> queryWrapper = new LambdaQueryWrapper<>();
		queryWrapper.eq(LgtWaybillVerify::getWaybillId, waybillId)
				.orderByDesc(LgtWaybillVerify::getId);
		return lgtWaybillVerifyMapper.selectList(queryWrapper);
	}
	
	private LgtWaybill getExisting(Long id) {
		if (id == null) {
			throw new ServiceException("面单id不能为空");
		}
		LgtWaybill waybill = lgtWaybillMapper.selectById(id);
		if (waybill == null) {
			throw new ServiceException("面单不存在或者已被删除");
		}
		return waybill;
	}
}
