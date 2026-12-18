package com.jiyun.order.domain.vo;

import com.jiyun.order.domain.enums.OrderStatus;

/**
 * 订单归属简报（服务间内部接口用）。
 * <p>
 * 只暴露归属判定和仓库回填需要的字段，不含收货人隐私信息。
 * 目前的消费方是 jiyun-admin：客户提交客诉工单时要校验订单确实属于该客户，
 * 并把订单的发货仓库写进工单，让对应仓管员能看到这张工单。
 */
public record OrderBriefVO(Long id,
                           String orderNo,
                           Long customerId,
                           Long warehouseId,
                           OrderStatus status) {
}
