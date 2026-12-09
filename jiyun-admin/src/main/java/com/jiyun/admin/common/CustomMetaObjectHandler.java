package com.jiyun.admin.common;

import com.baomidou.mybatisplus.core.handlers.MetaObjectHandler;
import org.apache.ibatis.reflection.MetaObject;
import org.springframework.stereotype.Component;

import java.time.LocalDateTime;

@Component
public class CustomMetaObjectHandler implements MetaObjectHandler {
	@Override
	public void insertFill(MetaObject metaObject) {
		this.strictInsertFill(metaObject, "createAt", LocalDateTime.class, LocalDateTime.now());
		this.strictInsertFill(metaObject, "updateAt", LocalDateTime.class, LocalDateTime.now());
	}
	
	@Override
	public void updateFill(MetaObject metaObject) {
		this.strictUpdateFill(metaObject, "updateAt", LocalDateTime.class, LocalDateTime.now());
	}
}
