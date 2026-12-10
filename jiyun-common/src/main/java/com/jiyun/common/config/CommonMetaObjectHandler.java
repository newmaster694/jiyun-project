package com.jiyun.common.config;

import com.baomidou.mybatisplus.core.handlers.MetaObjectHandler;
import org.apache.ibatis.reflection.MetaObject;

import java.time.LocalDateTime;

/**
 * 统一元数据填充：兼容两种时间字段命名
 * <ul>
 *   <li>jiyun-system 库：create_at / update_at</li>
 *   <li>其余业务库（wms/iot/order/logistics）：create_time / update_time</li>
 * </ul>
 * strictFill 只对实体上存在且标注了对应 FieldFill 的字段生效，缺失字段自动跳过。
 */
public class CommonMetaObjectHandler implements MetaObjectHandler {
	
	@Override
	public void insertFill(MetaObject metaObject) {
		LocalDateTime now = LocalDateTime.now();
		this.strictInsertFill(metaObject, "createAt", LocalDateTime.class, now);
		this.strictInsertFill(metaObject, "updateAt", LocalDateTime.class, now);
		this.strictInsertFill(metaObject, "createTime", LocalDateTime.class, now);
		this.strictInsertFill(metaObject, "updateTime", LocalDateTime.class, now);
	}
	
	@Override
	public void updateFill(MetaObject metaObject) {
		LocalDateTime now = LocalDateTime.now();
		this.strictUpdateFill(metaObject, "updateAt", LocalDateTime.class, now);
		this.strictUpdateFill(metaObject, "updateTime", LocalDateTime.class, now);
	}
}
