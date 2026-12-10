package com.jiyun.logistics.domain.entity;

import com.baomidou.mybatisplus.annotation.FieldFill;
import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

/**
 * 面单防伪验证记录表
 */
@Data
@TableName(value = "lgt_waybill_verify")
public class LgtWaybillVerify {
	
	@TableId(value = "id", type = IdType.AUTO)
	private Long id;
	
	private Long waybillId;
	
	/**
	 * 扫码原始内容
	 */
	private String verifyCode;
	
	/**
	 * 1真 2假(解密失败/不匹配) 3已过期
	 */
	private Byte verifyResult;
	
	/**
	 * 验证来源IP
	 */
	private String verifyIp;
	
	/**
	 * 来源 PDA/PHONE/WEB
	 */
	private String verifySource;
	
	@TableField(fill = FieldFill.INSERT)
	private LocalDateTime createTime;
}
