package com.jiyun.order.domain.vo;

/**
 * 包裹简报：前端把 parcelId 翻成包裹编号用，不含收货与重量信息。
 */
public record ParcelBriefVO(Long id, String parcelNo, Long orderId, String goodsName) {
}
