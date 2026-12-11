package com.jiyun.common.datapermission;

import java.util.HashMap;
import java.util.Locale;
import java.util.Map;

/**
 * 表名到隔离规则的映射，由各服务以 Bean 形式贡献，装配时合并。
 */
public final class DataScopeRules {
	
	private final Map<String, DataScopeRule> byTable;
	
	private DataScopeRules(Map<String, DataScopeRule> byTable) {
		this.byTable = byTable;
	}
	
	public static Builder builder() {
		return new Builder();
	}
	
	public static DataScopeRules empty() {
		return new DataScopeRules(Map.of());
	}
	
	public DataScopeRule find(String rawTableName) {
		if (rawTableName == null) {
			return null;
		}
		return byTable.get(normalize(rawTableName));
	}
	
	public boolean isEmpty() {
		return byTable.isEmpty();
	}
	
	/**
	 * 表名归一化：去掉反引号、库名前缀和大小写差异，
	 * 这样 {@code `jiyun-warehourse`.`wms_inventory`} 与 {@code WMS_INVENTORY} 都能命中。
	 */
	public static String normalize(String rawTableName) {
		String name = rawTableName.trim();
		int dot = name.lastIndexOf('.');
		if (dot >= 0) {
			name = name.substring(dot + 1);
		}
		return name.replace("`", "").toLowerCase(Locale.ROOT);
	}
	
	public static final class Builder {
		
		private final Map<String, DataScopeRule> byTable = new HashMap<>();
		
		public Builder put(String table, DataScopeRule rule) {
			byTable.put(normalize(table), rule);
			return this;
		}
		
		public Builder putAll(DataScopeRules other) {
			byTable.putAll(other.byTable);
			return this;
		}
		
		public DataScopeRules build() {
			return new DataScopeRules(Map.copyOf(byTable));
		}
	}
}
