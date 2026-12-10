package com.jiyun.warehouse.dao;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.jiyun.warehouse.domain.entity.WmsInventory;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Update;

import java.math.BigDecimal;

public interface WmsInventoryMapper extends BaseMapper<WmsInventory> {
	
	/**
	 * 原子增减库存：where 条件带上 quantity + delta >= 0，
	 * 用数据库行级原子性防止并发出库把库存扣成负数（超卖），
	 * 返回 0 表示库存不足或记录不存在，由调用方回滚事务
	 */
	@Update("update wms_inventory set quantity = quantity + #{delta}, " +
			"total_weight = total_weight + #{weightDelta}, version = version + 1 " +
			"where id = #{id} and quantity + #{delta} >= 0 and deleted = 0")
	int changeQuantity(@Param("id") Long id, @Param("delta") int delta, @Param("weightDelta") BigDecimal weightDelta);
}
