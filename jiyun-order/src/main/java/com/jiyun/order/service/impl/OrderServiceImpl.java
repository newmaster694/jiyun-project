package com.jiyun.order.service.impl;

import cn.hutool.core.bean.BeanUtil;
import cn.hutool.core.util.StrUtil;
import com.alibaba.excel.EasyExcel;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.jiyun.common.exception.ServiceException;
import com.jiyun.common.model.PageResult;
import com.jiyun.common.security.RoleCodes;
import com.jiyun.common.security.StpKit;
import com.jiyun.order.dao.OmsParcelMapper;
import com.jiyun.order.dao.OrderMapper;
import com.jiyun.order.domain.dto.AuditOrderDTO;
import com.jiyun.order.domain.dto.ComplaintDTO;
import com.jiyun.order.domain.dto.CustomerOrderDTO;
import com.jiyun.order.domain.dto.OrderDTO;
import com.jiyun.order.domain.dto.OrderImportDTO;
import com.jiyun.order.domain.dto.OrderItemDTO;
import com.jiyun.order.domain.dto.QueryOrderDTO;
import com.jiyun.order.domain.entity.Parcel;
import com.jiyun.order.domain.entity.Order;
import com.jiyun.order.domain.enums.OrderAction;
import com.jiyun.order.domain.enums.OrderStatus;
import com.jiyun.order.domain.enums.ParcelStatus;
import com.jiyun.order.domain.vo.ImportResultVO;
import com.jiyun.order.domain.vo.OrderBriefVO;
import com.jiyun.order.domain.vo.OrderDetailsVO;
import com.jiyun.order.domain.vo.OrderVO;
import com.jiyun.order.feign.AdminUserClient;
import com.jiyun.order.feign.AdminWorkOrderClient;
import com.jiyun.order.feign.FeignResult;
import com.jiyun.order.feign.WarehouseClient;
import com.jiyun.order.service.IOrderService;
import com.jiyun.order.service.IParcelService;
import com.jiyun.order.utils.RedisSeqNoGenerator;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.regex.Pattern;
import java.util.stream.Collectors;

@RequiredArgsConstructor
@Service
public class OrderServiceImpl implements IOrderService {
	
	private static final Pattern PHONE_PATTERN = Pattern.compile("1[3-9]\\d{9}");
	
	private final OrderMapper orderMapper;
	private final OmsParcelMapper omsParcelMapper;
	private final IParcelService parcelService;
	private final RedisSeqNoGenerator redisSeqNoGenerator;
	private final AdminWorkOrderClient adminWorkOrderClient;
	private final AdminUserClient adminUserClient;
	private final WarehouseClient warehouseClient;
	
	@Transactional(rollbackFor = Exception.class)
	@Override
	public Long createOrder(OrderDTO orderDTO) {
		assertCustomerExists(orderDTO.customerId());
		assertWarehouseUsable(orderDTO.warehouseId());
		
		Order order = BeanUtil.copyProperties(orderDTO, Order.class, "items");
		order.setId(null);
		order.setDeclaredWeight(resolveDeclaredWeight(orderDTO.declaredWeight(), orderDTO.items()));
		
		insertNewOrder(order, orderDTO.items());
		return order.getId();
	}
	
	@Transactional(rollbackFor = Exception.class)
	@Override
	public Long createByCustomer(CustomerOrderDTO customerOrderDTO) {
		Order order = BeanUtil.copyProperties(customerOrderDTO, Order.class, "items");
		order.setId(null);
		order.setCustomerId(StpKit.SYS_USER.getLoginIdAsLong());
		order.setDeclaredWeight(resolveDeclaredWeight(null, customerOrderDTO.items()));
		
		insertNewOrder(order, customerOrderDTO.items());
		return order.getId();
	}
	
	@Transactional(rollbackFor = Exception.class)
	@Override
	public void updateOrder(OrderDTO orderDTO) {
		Order order = getExisting(orderDTO.id());
		if (order.getStatus() != OrderStatus.PENDING_AUDIT.getCode()) {
			throw new ServiceException("只有待审核订单可以修改");
		}
		
		assertWarehouseUsable(orderDTO.warehouseId());
		
		Order update = BeanUtil.copyProperties(orderDTO, Order.class, "items");
		//客户归属不允许变更
		update.setCustomerId(null);
		update.setStatus(null);
		orderMapper.updateById(update);
	}
	
	@Transactional(rollbackFor = Exception.class)
	@Override
	public void removeOrders(List<Long> ids) {
		List<Order> orders = orderMapper.selectByIds(ids);
		if (orders.isEmpty()) {
			return;
		}
		
		//仅已取消订单允许删除，防止误删进行中的业务数据
		for (Order order : orders) {
			if (order.getStatus() != OrderStatus.CANCELED.getCode()) {
				throw new ServiceException("订单 " + order.getOrderNo() + " 未取消，不允许删除");
			}
		}
		
		orderMapper.deleteByIds(ids);
		
		LambdaQueryWrapper<Parcel> parcelWrapper = new LambdaQueryWrapper<>();
		parcelWrapper.in(Parcel::getOrderId, ids);
		omsParcelMapper.delete(parcelWrapper);
	}
	
	@Transactional(rollbackFor = Exception.class)
	@Override
	public void audit(AuditOrderDTO auditOrderDTO) {
		Order order = getExisting(auditOrderDTO.orderId());
		
		OrderAction action = Boolean.TRUE.equals(auditOrderDTO.pass()) ? OrderAction.AUDIT : OrderAction.CANCEL;
		OrderStatus current = OrderStatus.of(order.getStatus());
		action.transition(current);
		
		LambdaUpdateWrapper<Order> updateWrapper = new LambdaUpdateWrapper<>();
		updateWrapper.eq(Order::getId, order.getId())
				.eq(Order::getStatus, current.getCode())
				.set(Order::getStatus, action.getTo().getCode())
				.set(Order::getAuditUserId, currentUserId())
				.set(Order::getAuditTime, LocalDateTime.now());
		if (StrUtil.isNotBlank(auditOrderDTO.remark())) {
			updateWrapper.set(Order::getRemark, auditOrderDTO.remark());
		}
		
		if (orderMapper.update(null, updateWrapper) == 0) {
			throw new ServiceException("订单状态已被其他操作变更，请刷新后重试");
		}
	}
	
	@Transactional(rollbackFor = Exception.class)
	@Override
	public void cancel(Long id, String remark) {
		doCancel(getExisting(id), remark);
	}
	
	@Transactional(rollbackFor = Exception.class)
	@Override
	public void cancelMyOrder(Long id) {
		Order order = getExisting(id);
		checkOwnership(order);
		
		//客户只能取消待审核订单，已审核进入仓内流程后需联系管理员
		if (order.getStatus() != OrderStatus.PENDING_AUDIT.getCode()) {
			throw new ServiceException("订单已进入处理流程，请联系管理员取消");
		}
		doCancel(order, "客户自主取消");
	}
	
	@Override
	public Long submitComplaint(Long orderId, ComplaintDTO complaintDTO) {
		Order order = getExisting(orderId);
		checkOwnership(order);
		
		// 客户id 与仓库id 都取自订单本身，不接受请求体传值，否则能伪造归属把工单塞进别人的仓库
		FeignResult<Long> result = adminWorkOrderClient.createFromCustomer(
				new AdminWorkOrderClient.CustomerComplaintRequest(
						order.getCustomerId(),
						order.getId(),
						order.getWarehouseId(),
						complaintDTO.title(),
						complaintDTO.content()));
		
		// 这里不能像其他跨服务调用那样只记日志降级：工单没落库却告诉客户提交成功，
		// 客户的投诉就彻底丢了
		if (result == null || !result.isSuccess() || result.data() == null) {
			throw new ServiceException("工单提交失败，请稍后重试");
		}
		return result.data();
	}
	
	@Override
	public PageResult<OrderVO> getOrderPage(Integer number, Integer limit, QueryOrderDTO condition) {
		LambdaQueryWrapper<Order> queryWrapper = new LambdaQueryWrapper<>();
		queryWrapper
				.like(StrUtil.isNotBlank(condition.orderNo()), Order::getOrderNo, condition.orderNo())
				.eq(condition.customerId() != null, Order::getCustomerId, condition.customerId())
				.eq(condition.status() != null, Order::getStatus, condition.status())
				.eq(condition.warehouseId() != null, Order::getWarehouseId, condition.warehouseId())
				.ge(condition.beginTime() != null, Order::getCreateTime, condition.beginTime())
				.le(condition.endTime() != null, Order::getCreateTime, condition.endTime())
				.orderByDesc(Order::getId);
		
		Page<Order> page = orderMapper.selectPage(new Page<>(number, limit), queryWrapper);
		return new PageResult<>(toVOList(page.getRecords()), page.getTotal());
	}
	
	@Override
	public PageResult<OrderVO> getMyOrderPage(Integer number, Integer limit, Byte status) {
		QueryOrderDTO condition = new QueryOrderDTO(null, StpKit.SYS_USER.getLoginIdAsLong(),
				status, null, null, null);
		return getOrderPage(number, limit, condition);
	}
	
	@Override
	public OrderDetailsVO getOrderDetails(Long id) {
		Order order = getExisting(id);
		
		OrderDetailsVO details = BeanUtil.copyProperties(order, OrderDetailsVO.class);
		details.setStatusDesc(OrderStatus.of(order.getStatus()).getDesc());
		details.setParcels(parcelService.listByOrder(id));
		details.setParcelCount((long) details.getParcels().size());
		return details;
	}
	
	@Override
	public OrderBriefVO getOrderBrief(Long id) {
		Order order = orderMapper.selectById(id);
		if (order == null) {
			return null;
		}
		return new OrderBriefVO(order.getId(), order.getOrderNo(), order.getCustomerId(),
				order.getWarehouseId(), order.getStatus());
	}
	
	@Override
	public OrderDetailsVO getMyOrderDetails(Long id) {
		Order order = getExisting(id);
		checkOwnership(order);
		return getOrderDetails(id);
	}
	
	@Override
	public ImportResultVO importExcel(MultipartFile file) {
		List<OrderImportDTO> rows;
		try {
			rows = EasyExcel.read(file.getInputStream())
					.head(OrderImportDTO.class)
					.sheet()
					.doReadSync();
		} catch (IOException e) {
			throw new ServiceException("Excel 文件读取失败，请确认为 xlsx 格式");
		}
		
		if (rows == null || rows.isEmpty()) {
			return new ImportResultVO(0, 0, 0, List.of());
		}
		
		List<String> errors = new ArrayList<>();
		int successCount = 0;
		
		//整份表只校验一次，逐行远程调用会把导入拖成几十次网络往返
		Set<Long> validCustomerIds = loadValidCustomerIds(rows);
		Set<Long> enabledWarehouseIds = loadEnabledWarehouseIds();
		
		for (int i = 0; i < rows.size(); i++) {
			//Excel 第1行是表头，数据从第2行开始
			int rowNo = i + 2;
			OrderImportDTO row = rows.get(i);
			
			String error = validateImportRow(row, validCustomerIds, enabledWarehouseIds);
			if (error != null) {
				errors.add("第" + rowNo + "行：" + error);
				continue;
			}
			
			try {
				importRow(row);
				successCount++;
			} catch (Exception e) {
				errors.add("第" + rowNo + "行：" + e.getMessage());
			}
		}
		
		return new ImportResultVO(rows.size(), successCount, errors.size(), errors);
	}
	
	/**
	 * 订单落库 + 随单包裹建档的公共入口
	 */
	private void insertNewOrder(Order order, List<OrderItemDTO> items) {
		order.setOrderNo(redisSeqNoGenerator.next("OD"));
		order.setStatus(OrderStatus.PENDING_AUDIT.getCode());
		order.setTotalAmount(order.getTotalAmount() == null ? BigDecimal.ZERO : order.getTotalAmount());
		order.setDeleted(false);
		orderMapper.insert(order);
		
		if (items != null) {
			for (OrderItemDTO item : items) {
				Parcel parcel = new Parcel();
				parcel.setParcelNo(redisSeqNoGenerator.next("PK"));
				parcel.setOrderId(order.getId());
				parcel.setRfidTag(StrUtil.blankToDefault(item.rfidTag(), null));
				parcel.setDeclaredWeight(item.declaredWeight());
				parcel.setGoodsName(item.goodsName());
				parcel.setCategory(item.category());
				parcel.setStatus(ParcelStatus.PENDING_INBOUND.getCode());
				parcel.setWeightAbnormal(false);
				// 包裹的仓库归属跟随订单，数据权限插件按这一列过滤包裹行
				parcel.setWarehouseId(order.getWarehouseId());
				parcel.setDeleted(false);
				omsParcelMapper.insert(parcel);
			}
		}
	}
	
	private void doCancel(Order order, String remark) {
		OrderStatus current = OrderStatus.of(order.getStatus());
		OrderAction.CANCEL.transition(current);
		
		LambdaUpdateWrapper<Order> updateWrapper = new LambdaUpdateWrapper<>();
		updateWrapper.eq(Order::getId, order.getId())
				.eq(Order::getStatus, current.getCode())
				.set(Order::getStatus, OrderStatus.CANCELED.getCode());
		if (StrUtil.isNotBlank(remark)) {
			updateWrapper.set(Order::getRemark, remark);
		}
		
		if (orderMapper.update(null, updateWrapper) == 0) {
			throw new ServiceException("订单状态已被其他操作变更，请刷新后重试");
		}
	}
	
	@Override
	public List<OrderBriefVO> listBrief(List<Long> ids) {
		LambdaQueryWrapper<Order> queryWrapper = new LambdaQueryWrapper<>();
		queryWrapper.in(Order::getId, ids)
				.select(Order::getId, Order::getOrderNo, Order::getCustomerId, Order::getWarehouseId, Order::getStatus);
		
		return orderMapper.selectList(queryWrapper).stream()
				.map(item -> new OrderBriefVO(item.getId(), item.getOrderNo(), item.getCustomerId(),
						item.getWarehouseId(), item.getStatus()))
				.toList();
	}
	
	/**
	 * 代客下单前确认客户账号存在且挂了客户角色。	 * <p>
	 * 订单库与 sys_user 分库、没有外键，填错 id 不会报任何错，只会造出
	 * 客户在「我的订单」里永远看不到的孤儿单，所以必须显式问 admin 一次。
	 */
	private void assertCustomerExists(Long customerId) {
		FeignResult<List<Long>> result;
		try {
			result = adminUserClient.filterByRole(
					new AdminUserClient.RoleFilterRequest(List.of(customerId), RoleCodes.CUSTOMER));
		} catch (Exception e) {
			throw new ServiceException("客户校验失败（系统服务不可达）：" + e.getMessage());
		}
		
		if (result == null || !result.isSuccess()) {
			throw new ServiceException("客户校验失败：" + (result == null ? "系统服务无响应" : result.msg()));
		}
		if (result.data() == null || result.data().isEmpty()) {
			throw new ServiceException("客户不存在、已被删除或未挂客户角色");
		}
	}
	
	/**
	 * 确认发货仓库存在且未停用。不填表示暂不指派，直接放过
	 */
	private void assertWarehouseUsable(Long warehouseId) {
		if (warehouseId == null) {
			return;
		}
		
		FeignResult<WarehouseClient.WarehouseBrief> result;
		try {
			result = warehouseClient.getById(warehouseId);
		} catch (Exception e) {
			throw new ServiceException("仓库校验失败（仓库服务不可达）：" + e.getMessage());
		}
		
		if (result == null || !result.isSuccess()) {
			throw new ServiceException("仓库校验失败：" + (result == null ? "仓库服务无响应" : result.msg()));
		}
		
		WarehouseClient.WarehouseBrief warehouse = result.data();
		if (warehouse == null) {
			throw new ServiceException("发货仓库不存在");
		}
		if (warehouse.status() != null && warehouse.status() == 0) {
			throw new ServiceException("发货仓库【" + warehouse.warehouseName() + "】已停用，不能指派新订单");
		}
	}
	
	/**
	 * 批量校验导入行里的客户 id，返回其中真实有效的那部分
	 */
	private Set<Long> loadValidCustomerIds(List<OrderImportDTO> rows) {
		List<Long> ids = rows.stream()
				.map(OrderImportDTO::getCustomerId)
				.filter(java.util.Objects::nonNull)
				.distinct()
				.toList();
		if (ids.isEmpty()) {
			return Set.of();
		}
		
		FeignResult<List<Long>> result;
		try {
			result = adminUserClient.filterByRole(new AdminUserClient.RoleFilterRequest(ids, RoleCodes.CUSTOMER));
		} catch (Exception e) {
			throw new ServiceException("客户校验失败（系统服务不可达）：" + e.getMessage());
		}
		
		if (result == null || !result.isSuccess() || result.data() == null) {
			throw new ServiceException("客户校验失败：" + (result == null ? "系统服务无响应" : result.msg()));
		}
		return new HashSet<>(result.data());
	}
	
	/**
	 * 取启用中的仓库 id 集合，供导入行校验仓库归属
	 */
	private Set<Long> loadEnabledWarehouseIds() {
		FeignResult<List<WarehouseClient.WarehouseBrief>> result;
		try {
			result = warehouseClient.listEnabled();
		} catch (Exception e) {
			throw new ServiceException("仓库校验失败（仓库服务不可达）：" + e.getMessage());
		}
		
		if (result == null || !result.isSuccess() || result.data() == null) {
			throw new ServiceException("仓库校验失败：" + (result == null ? "仓库服务无响应" : result.msg()));
		}
		return result.data().stream().map(WarehouseClient.WarehouseBrief::id).collect(Collectors.toSet());
	}
	
	private String validateImportRow(OrderImportDTO row, Set<Long> validCustomerIds, Set<Long> enabledWarehouseIds) {
		if (row.getCustomerId() == null) {
			return "客户ID不能为空";
		}
		if (!validCustomerIds.contains(row.getCustomerId())) {
			return "客户ID " + row.getCustomerId() + " 不存在、已删除或未挂客户角色";
		}
		if (row.getWarehouseId() != null && !enabledWarehouseIds.contains(row.getWarehouseId())) {
			return "仓库ID " + row.getWarehouseId() + " 不存在或已停用";
		}
		if (StrUtil.isBlank(row.getReceiverName())) {
			return "收货人不能为空";
		}
		if (StrUtil.isBlank(row.getReceiverPhone()) || !PHONE_PATTERN.matcher(row.getReceiverPhone()).matches()) {
			return "收货电话格式不正确";
		}
		if (StrUtil.isBlank(row.getReceiverAddress())) {
			return "收货地址不能为空";
		}
		if (row.getDeclaredWeight() != null && row.getDeclaredWeight().compareTo(BigDecimal.ZERO) < 0) {
			return "申报重量不能为负数";
		}
		if (row.getTotalAmount() != null && row.getTotalAmount().compareTo(BigDecimal.ZERO) < 0) {
			return "订单金额不能为负数";
		}
		return null;
	}
	
	private void importRow(OrderImportDTO row) {
		Order order = BeanUtil.copyProperties(row, Order.class);
		order.setId(null);
		order.setDeclaredWeight(row.getDeclaredWeight());
		order.setTotalAmount(row.getTotalAmount());
		
		OrderItemDTO item = new OrderItemDTO(row.getGoodsName(), row.getCategory(),
				row.getDeclaredWeight(), null);
		insertNewOrder(order, List.of(item));
	}
	
	private BigDecimal resolveDeclaredWeight(BigDecimal declaredWeight, List<OrderItemDTO> items) {
		if (declaredWeight != null) {
			return declaredWeight;
		}
		if (items == null || items.isEmpty()) {
			return null;
		}
		//未填申报总重量时按包裹明细求和
		return items.stream()
				.map(OrderItemDTO::declaredWeight)
				.filter(java.util.Objects::nonNull)
				.reduce(BigDecimal.ZERO, BigDecimal::add);
	}
	
	private Order getExisting(Long id) {
		if (id == null) {
			throw new ServiceException("订单id不能为空");
		}
		Order order = orderMapper.selectById(id);
		if (order == null) {
			throw new ServiceException("订单不存在或者已被删除");
		}
		return order;
	}
	
	/**
	 * 校验订单归属，防止越权查看/操作他人订单。
	 * 客户与员工共用 sys_user 会话，所以这里的 id 就是 sys_user.id，与 order.customer_id 同义。
	 */
	private void checkOwnership(Order order) {
		long customerId = StpKit.SYS_USER.getLoginIdAsLong();
		if (order.getCustomerId() != customerId) {
			throw new ServiceException("无权操作他人订单");
		}
	}
	
	private Long currentUserId() {
		try {
			return StpKit.SYS_USER.isLogin() ? StpKit.SYS_USER.getLoginIdAsLong() : null;
		} catch (Exception e) {
			return null;
		}
	}
	
	private List<OrderVO> toVOList(List<Order> list) {
		if (list.isEmpty()) {
			return List.of();
		}
		
		//批量统计每个订单的包裹数量，避免逐单查询
		Set<Long> orderIds = list.stream().map(Order::getId).collect(Collectors.toSet());
		LambdaQueryWrapper<Parcel> parcelWrapper = new LambdaQueryWrapper<>();
		parcelWrapper.in(Parcel::getOrderId, orderIds);
		
		Map<Long, Long> parcelCounts = omsParcelMapper.selectList(parcelWrapper).stream()
				.collect(Collectors.groupingBy(Parcel::getOrderId, Collectors.counting()));
		
		return list.stream().map(order -> {
			OrderVO vo = BeanUtil.copyProperties(order, OrderVO.class);
			vo.setStatusDesc(OrderStatus.of(order.getStatus()).getDesc());
			vo.setParcelCount(parcelCounts.getOrDefault(order.getId(), 0L));
			return vo;
		}).toList();
	}
}
