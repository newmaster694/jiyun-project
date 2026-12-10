package com.jiyun.warehouse.service.impl;

import cn.dev33.satoken.stp.StpUtil;
import cn.hutool.core.bean.BeanUtil;
import cn.hutool.core.util.StrUtil;
import cn.hutool.json.JSONUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.jiyun.common.exception.ServiceException;
import com.jiyun.common.model.PageResult;
import com.jiyun.warehouse.dao.WmsSortChannelMapper;
import com.jiyun.warehouse.dao.WmsSortTaskMapper;
import com.jiyun.warehouse.domain.dto.HandleSortTaskDTO;
import com.jiyun.warehouse.domain.dto.QuerySortTaskDTO;
import com.jiyun.warehouse.domain.dto.SortTaskCreateDTO;
import com.jiyun.warehouse.domain.entity.WmsSortChannel;
import com.jiyun.warehouse.domain.entity.WmsSortTask;
import com.jiyun.warehouse.domain.enums.SortTaskAction;
import com.jiyun.warehouse.domain.enums.SortTaskStatus;
import com.jiyun.warehouse.domain.vo.SortTaskVO;
import com.jiyun.warehouse.feign.FeignResult;
import com.jiyun.warehouse.feign.IotCommandClient;
import com.jiyun.warehouse.feign.OrderParcelClient;
import com.jiyun.warehouse.service.IWmsPerformanceService;
import com.jiyun.warehouse.service.IWmsSortTaskService;
import com.jiyun.warehouse.utils.RedisSeqNoGenerator;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Consumer;
import java.util.stream.Collectors;

@Slf4j
@RequiredArgsConstructor
@Service
public class WmsSortTaskServiceImpl implements IWmsSortTaskService {
	
	private final WmsSortTaskMapper wmsSortTaskMapper;
	private final WmsSortChannelMapper wmsSortChannelMapper;
	private final RedisSeqNoGenerator redisSeqNoGenerator;
	private final IWmsPerformanceService wmsPerformanceService;
	private final IotCommandClient iotCommandClient;
	private final OrderParcelClient orderParcelClient;
	
	@Transactional(rollbackFor = Exception.class)
	@Override
	public Long createTask(SortTaskCreateDTO sortTaskCreateDTO) {
		WmsSortChannel channel = getAvailableChannel(sortTaskCreateDTO.deviceId(), sortTaskCreateDTO.channelNo());
		
		WmsSortTask task = new WmsSortTask();
		task.setTaskNo(redisSeqNoGenerator.next("ST"));
		task.setParcelId(sortTaskCreateDTO.parcelId());
		task.setDeviceId(sortTaskCreateDTO.deviceId());
		task.setChannelNo(sortTaskCreateDTO.channelNo());
		task.setCmdTopic("sort/cmd/" + sortTaskCreateDTO.deviceId());
		task.setResultTopic("sort/result/" + sortTaskCreateDTO.deviceId());
		task.setStatus(SortTaskStatus.QUEUED.getCode());
		
		wmsSortTaskMapper.insert(task);
		
		//指令内容依赖落库后的任务id，创建后回填
		Map<String, Object> payload = new HashMap<>();
		payload.put("taskId", task.getId());
		payload.put("taskNo", task.getTaskNo());
		payload.put("parcelId", task.getParcelId());
		payload.put("channelNo", task.getChannelNo());
		payload.put("channelName", channel.getChannelName());
		payload.put("action", "SORT");
		
		task.setCmdPayload(JSONUtil.toJsonStr(payload));
		wmsSortTaskMapper.updateById(task);
		
		//联动订单服务：包裹进入分拣队列（称重完成 → 待分拣）
		tryAdvanceParcel(task.getParcelId(), "TO_SORT", task.getChannelNo());
		
		return task.getId();
	}
	
	@Transactional(rollbackFor = Exception.class)
	@Override
	public void issue(HandleSortTaskDTO handleSortTaskDTO) {
		WmsSortTask task = getExisting(handleSortTaskDTO.taskId());
		transition(task, SortTaskAction.ISSUE, handleSortTaskDTO.reason(), t -> t.setIssuedAt(LocalDateTime.now()));
		
		//经 jiyun-iot 服务把指令发布到 EMQX（sort/cmd/{deviceId}），STM32 订阅后驱动舵机
		//IoT 服务不可用时不阻断流转，任务保持"已下发"状态，可重新调用本接口重试
		try {
			FeignResult<Boolean> result = iotCommandClient.publish(
					new IotCommandClient.CommandPublishRequest(task.getCmdTopic(), task.getCmdPayload()));
			if (result == null || !result.isSuccess() || !Boolean.TRUE.equals(result.data())) {
				log.warn("分拣指令未真实下发到MQTT：taskNo={}，iot响应={}", task.getTaskNo(), result);
			}
		} catch (Exception e) {
			log.warn("调用IoT服务下发分拣指令失败：taskNo={}", task.getTaskNo(), e);
		}
		
		//联动订单服务：包裹开始分拣（待分拣 → 分拣中）
		tryAdvanceParcel(task.getParcelId(), "SORT_START", null);
	}
	
	@Transactional(rollbackFor = Exception.class)
	@Override
	public void start(HandleSortTaskDTO handleSortTaskDTO) {
		WmsSortTask task = getExisting(handleSortTaskDTO.taskId());
		transition(task, SortTaskAction.START, handleSortTaskDTO.reason(), null);
	}
	
	@Transactional(rollbackFor = Exception.class)
	@Override
	public void finish(HandleSortTaskDTO handleSortTaskDTO) {
		WmsSortTask task = getExisting(handleSortTaskDTO.taskId());
		transition(task, SortTaskAction.FINISH, handleSortTaskDTO.reason(), t -> t.setFinishedAt(LocalDateTime.now()));
		
		//联动订单服务：包裹分拣完成（分拣中 → 已分拣）
		tryAdvanceParcel(task.getParcelId(), "SORT_DONE", null);
	}
	
	@Transactional(rollbackFor = Exception.class)
	@Override
	public void jam(HandleSortTaskDTO handleSortTaskDTO) {
		WmsSortTask task = getExisting(handleSortTaskDTO.taskId());
		transition(task, SortTaskAction.JAM, handleSortTaskDTO.reason(),
				t -> t.setFailReason(StrUtil.blankToDefault(handleSortTaskDTO.reason(), "设备上报卡货")));
	}
	
	@Transactional(rollbackFor = Exception.class)
	@Override
	public void intervene(HandleSortTaskDTO handleSortTaskDTO) {
		Long operatorId = currentUserId();
		if (operatorId == null) {
			throw new ServiceException("人工介入必须登录后操作");
		}
		
		WmsSortTask task = getExisting(handleSortTaskDTO.taskId());
		transition(task, SortTaskAction.INTERVENE, handleSortTaskDTO.reason(), t -> {
			t.setInterveneUserId(operatorId);
			t.setFinishedAt(LocalDateTime.now());
			if (StrUtil.isNotBlank(handleSortTaskDTO.reason())) {
				t.setFailReason(handleSortTaskDTO.reason());
			}
		});
		
		//人工介入完成分拣，计入介入人的分拣量与正确数（任务书 2.9-(1)）
		wmsPerformanceService.incrementSort(operatorId, 1, 1);
	}
	
	@Transactional(rollbackFor = Exception.class)
	@Override
	public void cancel(HandleSortTaskDTO handleSortTaskDTO) {
		WmsSortTask task = getExisting(handleSortTaskDTO.taskId());
		transition(task, SortTaskAction.CANCEL, handleSortTaskDTO.reason(), null);
	}
	
	@Override
	public PageResult<SortTaskVO> getTaskPage(Integer number, Integer limit, QuerySortTaskDTO condition) {
		LambdaQueryWrapper<WmsSortTask> queryWrapper = new LambdaQueryWrapper<>();
		queryWrapper
				.like(StrUtil.isNotBlank(condition.taskNo()), WmsSortTask::getTaskNo, condition.taskNo())
				.eq(condition.parcelId() != null, WmsSortTask::getParcelId, condition.parcelId())
				.eq(condition.deviceId() != null, WmsSortTask::getDeviceId, condition.deviceId())
				.eq(condition.status() != null, WmsSortTask::getStatus, condition.status())
				.ge(condition.beginTime() != null, WmsSortTask::getCreateTime, condition.beginTime())
				.le(condition.endTime() != null, WmsSortTask::getCreateTime, condition.endTime())
				.orderByDesc(WmsSortTask::getId);
		
		Page<WmsSortTask> page = wmsSortTaskMapper.selectPage(new Page<>(number, limit), queryWrapper);
		return new PageResult<>(toVOList(page.getRecords()), page.getTotal());
	}
	
	@Override
	public SortTaskVO getTaskDetails(Long id) {
		WmsSortTask task = getExisting(id);
		return toVOList(List.of(task)).get(0);
	}
	
	/**
	 * 执行一次状态流转：枚举校验合法性 → CAS 更新（防并发互相覆盖）
	 */
	private void transition(WmsSortTask task, SortTaskAction action, String remark, Consumer<WmsSortTask> mutator) {
		Byte fromStatus = task.getStatus();
		SortTaskStatus to = action.transition(SortTaskStatus.of(fromStatus));
		
		task.setStatus(to.getCode());
		if (mutator != null) {
			mutator.accept(task);
		}
		
		//卡货/人工介入/取消的说明写入 failReason（必须在 update 之前赋值才能落库）
		if (StrUtil.isNotBlank(remark) && task.getFailReason() == null
				&& (action == SortTaskAction.JAM || action == SortTaskAction.INTERVENE || action == SortTaskAction.CANCEL)) {
			task.setFailReason(remark);
		}
		
		LambdaUpdateWrapper<WmsSortTask> updateWrapper = new LambdaUpdateWrapper<>();
		updateWrapper.eq(WmsSortTask::getId, task.getId())
				.eq(WmsSortTask::getStatus, fromStatus);
		
		if (wmsSortTaskMapper.update(task, updateWrapper) == 0) {
			throw new ServiceException("分拣任务状态已被其他操作变更，请刷新后重试");
		}
	}
	
	private WmsSortTask getExisting(Long id) {
		if (id == null) {
			throw new ServiceException("任务id不能为空");
		}
		WmsSortTask task = wmsSortTaskMapper.selectById(id);
		if (task == null) {
			throw new ServiceException("分拣任务不存在");
		}
		return task;
	}
	
	private WmsSortChannel getAvailableChannel(Long deviceId, Byte channelNo) {
		LambdaQueryWrapper<WmsSortChannel> queryWrapper = new LambdaQueryWrapper<>();
		queryWrapper.eq(WmsSortChannel::getDeviceId, deviceId)
				.eq(WmsSortChannel::getChannelNo, channelNo);
		
		WmsSortChannel channel = wmsSortChannelMapper.selectOne(queryWrapper);
		if (channel == null) {
			throw new ServiceException("设备 " + deviceId + " 的 " + channelNo + " 号通道不存在");
		}
		if (channel.getStatus() != 1) {
			throw new ServiceException("通道 " + channel.getChannelName() + " 已停用，无法下发分拣任务");
		}
		return channel;
	}
	
	/**
	 * 联动订单服务推进包裹状态；订单服务不可用或包裹状态不满足前置条件时
	 * 仅记录日志，不阻断分拣主流程（可人工在订单侧补偿）
	 */
	private void tryAdvanceParcel(Long parcelId, String action, Byte sortChannel) {
		if (parcelId == null) {
			return;
		}
		try {
			FeignResult<Void> result = orderParcelClient.advance(
					new OrderParcelClient.ParcelAdvanceRequest(parcelId, action, null, sortChannel));
			if (result == null || !result.isSuccess()) {
				log.warn("包裹状态联动未生效：parcelId={}，action={}，order响应={}", parcelId, action, result);
			}
		} catch (Exception e) {
			log.warn("包裹状态联动失败（order服务不可用）：parcelId={}，action={}", parcelId, action, e);
		}
	}
	
	private Long currentUserId() {
		try {
			return StpUtil.isLogin() ? StpUtil.getLoginIdAsLong() : null;
		} catch (Exception e) {
			return null;
		}
	}
	
	private List<SortTaskVO> toVOList(List<WmsSortTask> list) {
		if (list.isEmpty()) {
			return List.of();
		}
		
		//批量解析通道名称：按设备id查通道后以 deviceId:channelNo 建映射
		Set<Long> deviceIds = list.stream().map(WmsSortTask::getDeviceId).collect(Collectors.toSet());
		LambdaQueryWrapper<WmsSortChannel> channelWrapper = new LambdaQueryWrapper<>();
		channelWrapper.in(WmsSortChannel::getDeviceId, deviceIds);
		
		Map<String, String> channelNames = wmsSortChannelMapper.selectList(channelWrapper).stream()
				.collect(Collectors.toMap(c -> c.getDeviceId() + ":" + c.getChannelNo(),
						WmsSortChannel::getChannelName, (a, b) -> a));
		
		return list.stream().map(task -> {
			SortTaskVO vo = BeanUtil.copyProperties(task, SortTaskVO.class);
			vo.setStatusDesc(SortTaskStatus.of(task.getStatus()).getDesc());
			vo.setChannelName(channelNames.get(task.getDeviceId() + ":" + task.getChannelNo()));
			return vo;
		}).toList();
	}
}
