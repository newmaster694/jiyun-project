package com.jiyun.iot.service.impl;

import cn.hutool.core.util.StrUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.jiyun.common.exception.ServiceException;
import com.jiyun.common.model.PageResult;
import com.jiyun.common.security.StpKit;
import com.jiyun.iot.configuration.NotifyProperties;
import com.jiyun.iot.dao.AlarmNotifyMapper;
import com.jiyun.iot.domain.entity.AlarmNotify;
import com.jiyun.iot.domain.entity.AlarmRecord;
import com.jiyun.iot.domain.entity.AlarmRule;
import com.jiyun.iot.domain.enums.AlarmLevel;
import com.jiyun.iot.domain.enums.ControlType;
import com.jiyun.iot.domain.enums.NotifyChannel;
import com.jiyun.iot.service.IAlarmNotifyService;
import com.jiyun.iot.service.IIotEnvControlService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Slf4j
@RequiredArgsConstructor
@Service
public class AlarmNotifyServiceImpl implements IAlarmNotifyService {
	
	/**
	 * 发送状态：0待发送 1成功 2失败
	 */
	private static final byte SEND_SUCCESS = 1;
	private static final byte SEND_FAILED = 2;
	
	private final AlarmNotifyMapper alarmNotifyMapper;
	private final NotifyProperties notifyProperties;
	private final IIotEnvControlService envControlService;
	
	@Transactional(rollbackFor = Exception.class)
	@Override
	public void dispatch(AlarmRecord record, AlarmRule rule) {
		String title = "【" + AlarmLevel.of(record.getAlarmLevel()).getDesc() + "】" + rule.getRuleName();
		String content = StrUtil.maxLength(record.getAlarmContent(), 990);
		
		for (String rawChannel : rule.getNotifyChannels().split(",")) {
			NotifyChannel channel;
			try {
				channel = NotifyChannel.of(rawChannel.trim());
			} catch (ServiceException e) {
				log.warn("告警规则[{}]配置了未知通知渠道：{}", rule.getRuleName(), rawChannel);
				continue;
			}
			
			switch (channel) {
				case SITE -> saveNotify(record, channel, null, null, title, content, SEND_SUCCESS);
				case EMAIL -> {
					//当前为日志模拟发送，接入真实邮件网关后替换此处
					for (String email : nullSafe(notifyProperties.emails())) {
						log.info("[模拟邮件] 收件人={}，标题={}，内容={}", email, title, content);
						saveNotify(record, channel, null, email, title, content, SEND_SUCCESS);
					}
				}
				case SMS -> {
					//当前为日志模拟发送，接入真实短信网关后替换此处
					for (String phone : nullSafe(notifyProperties.phones())) {
						log.info("[模拟短信] 手机号={}，内容={}", phone, content);
						saveNotify(record, channel, null, phone, title, content, SEND_SUCCESS);
					}
				}
				case BUZZER -> {
					boolean published = envControlService.executeControl(record.getDeviceId(), record.getBizId(),
							ControlType.ALARM_ON, content);
					saveNotify(record, channel, null, null, title, content, published ? SEND_SUCCESS : SEND_FAILED);
				}
			}
		}
	}
	
	@Override
	public PageResult<AlarmNotify> getMyNotifyPage(Integer number, Integer limit, Byte readFlag) {
		long userId = StpKit.SYS_USER.getLoginIdAsLong();
		
		LambdaQueryWrapper<AlarmNotify> queryWrapper = new LambdaQueryWrapper<>();
		queryWrapper.eq(AlarmNotify::getChannel, NotifyChannel.SITE.name())
				//站内信包含定向消息与广播消息（receiver_id 为空）
				.and(w -> w.isNull(AlarmNotify::getReceiverId).or().eq(AlarmNotify::getReceiverId, userId))
				.eq(readFlag != null, AlarmNotify::getReadFlag, readFlag)
				.orderByDesc(AlarmNotify::getId);
		
		Page<AlarmNotify> page = alarmNotifyMapper.selectPage(new Page<>(number, limit), queryWrapper);
		return new PageResult<>(page.getRecords(), page.getTotal());
	}
	
	@Transactional(rollbackFor = Exception.class)
	@Override
	public void markRead(Long id) {
		AlarmNotify notify = alarmNotifyMapper.selectById(id);
		if (notify == null) {
			throw new ServiceException("通知不存在");
		}
		if (!NotifyChannel.SITE.name().equals(notify.getChannel())) {
			throw new ServiceException("仅站内信支持标记已读");
		}
		
		long userId = StpKit.SYS_USER.getLoginIdAsLong();
		if (notify.getReceiverId() != null && notify.getReceiverId() != userId) {
			throw new ServiceException("无权操作他人的站内信");
		}
		
		notify.setReadFlag((byte) 1);
		alarmNotifyMapper.updateById(notify);
	}
	
	@Transactional(rollbackFor = Exception.class)
	@Override
	public void markAllRead() {
		long userId = StpKit.SYS_USER.getLoginIdAsLong();
		
		LambdaUpdateWrapper<AlarmNotify> updateWrapper = new LambdaUpdateWrapper<>();
		updateWrapper.eq(AlarmNotify::getChannel, NotifyChannel.SITE.name())
				.eq(AlarmNotify::getReadFlag, (byte) 0)
				.and(w -> w.isNull(AlarmNotify::getReceiverId).or().eq(AlarmNotify::getReceiverId, userId))
				.set(AlarmNotify::getReadFlag, (byte) 1);
		
		alarmNotifyMapper.update(null, updateWrapper);
	}
	
	private void saveNotify(AlarmRecord record, NotifyChannel channel, Long receiverId, String receiverAddr,
	                        String title, String content, byte sendStatus) {
		AlarmNotify notify = new AlarmNotify();
		notify.setAlarmId(record.getId());
		notify.setChannel(channel.name());
		notify.setReceiverId(receiverId);
		notify.setReceiverAddr(receiverAddr);
		notify.setTitle(title);
		notify.setContent(content);
		notify.setSendStatus(sendStatus);
		notify.setReadFlag((byte) 0);
		
		alarmNotifyMapper.insert(notify);
	}
	
	private List<String> nullSafe(List<String> list) {
		return list == null ? List.of() : list;
	}
}
