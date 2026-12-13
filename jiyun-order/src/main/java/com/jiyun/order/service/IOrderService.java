package com.jiyun.order.service;

import com.jiyun.common.model.PageResult;
import com.jiyun.order.domain.dto.AuditOrderDTO;
import com.jiyun.order.domain.dto.ComplaintDTO;
import com.jiyun.order.domain.dto.CustomerOrderDTO;
import com.jiyun.order.domain.dto.OrderDTO;
import com.jiyun.order.domain.dto.QueryOrderDTO;
import com.jiyun.order.domain.vo.ImportResultVO;
import com.jiyun.order.domain.vo.OrderBriefVO;
import com.jiyun.order.domain.vo.OrderDetailsVO;
import com.jiyun.order.domain.vo.OrderVO;
import org.springframework.web.multipart.MultipartFile;

import java.util.List;

/**
 * 订单全流程管理（任务书 2.4-(1)：下单、审核、入库、分拣、签收全状态流转）
 */
public interface IOrderService {
	
	/**
	 * 管理端创建订单（可携带包裹明细）
	 *
	 * @return 新订单id
	 */
	Long createOrder(OrderDTO orderDTO);
	
	/**
	 * 更新订单（仅待审核状态可改，包裹明细走包裹接口单独维护）
	 */
	void updateOrder(OrderDTO orderDTO);
	
	/**
	 * 删除订单（仅已取消订单可删，级联逻辑删除包裹）
	 */
	void removeOrders(List<Long> ids);
	
	/**
	 * 审核订单：通过 → 已审核；驳回 → 已取消
	 */
	void audit(AuditOrderDTO auditOrderDTO);
	
	/**
	 * 管理端取消订单（待审核/已审核可取消）
	 */
	void cancel(Long id, String remark);
	
	PageResult<OrderVO> getOrderPage(Integer number, Integer limit, QueryOrderDTO condition);
	
	OrderDetailsVO getOrderDetails(Long id);
	
	/**
	 * 订单归属简报（服务间内部接口用），订单不存在返回 null
	 */
	OrderBriefVO getOrderBrief(Long id);
	
	/**
	 * Excel 批量导入订单（一行 = 一个订单 + 单包裹明细，逐行校验并反馈）
	 */
	ImportResultVO importExcel(MultipartFile file);
	
	/**
	 * 客户下单（客户身份，客户id取自 sys_user 登录态）
	 *
	 * @return 新订单id
	 */
	Long createByCustomer(CustomerOrderDTO customerOrderDTO);
	
	/**
	 * 我的订单分页（客户身份）
	 */
	PageResult<OrderVO> getMyOrderPage(Integer number, Integer limit, Byte status);
	
	/**
	 * 我的订单详情（客户身份，校验归属）
	 */
	OrderDetailsVO getMyOrderDetails(Long id);
	
	/**
	 * 客户取消自己的订单（仅待审核可取消）
	 */
	void cancelMyOrder(Long id);
	
	/**
	 * 客户就自己的订单提交客诉工单：先校验订单归属，再转发 jiyun-admin 落库
	 *
	 * @return 新工单id
	 */
	Long submitComplaint(Long orderId, ComplaintDTO complaintDTO);
	
	/**
	 * 按 id 批量取订单简报，供前端把包裹、运单、轨迹里出现的 orderId 翻成订单号。
	 * <p>
	 * 查询会经过数据权限插件，仓管员拿到的只有自己仓库的订单，
	 * 查不到的 id 由前端回退显示原始主键。
	 */
	List<OrderBriefVO> listBrief(List<Long> ids);
}
