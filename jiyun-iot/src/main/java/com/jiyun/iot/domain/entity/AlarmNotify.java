package com.jiyun.iot.domain.entity;

import com.baomidou.mybatisplus.annotation.FieldFill;
import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.jiyun.iot.domain.enums.NotifyChannel;
import lombok.Data;

import java.time.LocalDateTime;

/**
 * 告警通知表(多渠道下发记录)
 */
@Data
@TableName(value = "alarm_notify")
public class AlarmNotify {
	
	@TableId(value = "id", type = IdType.AUTO)
	private Long id;
	
	/**
	 * 告警ID
	 */
	private Long alarmId;
	
	/**
	 * SITE/EMAIL/SMS/BUZZER
	 */
	private NotifyChannel channel;
	
	/**
	 * 接收用户(站内信)
	 */
	private Long receiverId;
	
	/**
	 * 邮箱/手机号
	 */
	private String receiverAddr;
	
	private String title;
	
	private String content;
	
	/**
	 * 0待发送 1成功 2失败
	 */
	private Byte sendStatus;
	
	/**
	 * 站内信已读 0未读 1已读
	 */
	private Byte readFlag;
	
	@TableField(fill = FieldFill.INSERT)
	private LocalDateTime createTime;
}
