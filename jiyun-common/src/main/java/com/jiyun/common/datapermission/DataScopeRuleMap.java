package com.jiyun.common.datapermission;

import java.util.HashMap;
import java.util.Locale;
import java.util.Map;

/**
 * 表名到隔离规则的映射，由各服务以 Bean 形式贡献，装配时合并。
 * <p>
 * 数据权限的三块拼图，本类是其中的「配置表」：
 * <ol>
 *   <li>{@code DataScopeConfig}（每个服务一份）声明本服务哪些表参与隔离、按哪列隔离 → 产出本对象</li>
 *   <li>{@code JiyunMybatisPlusAutoConfiguration} 把它注入 {@code DataPermissionInterceptor}</li>
 *   <li>{@link JiyunDataPermissionHandler} 在 SQL 解析时按表名来这里查规则</li>
 * </ol>
 * 表名没出现在这张 map 里 = 该服务不做行级隔离，与「注册了但条件是空」是两回事。
 */
public final class DataScopeRuleMap {
	
	private final Map<String, DataScopeRule> byTable;
	
	private DataScopeRuleMap(Map<String, DataScopeRule> byTable) {
		this.byTable = byTable;
	}
	
	public static Builder builder() {
		return new Builder();
	}
	
	/**
	 * 空规则：用于没有数据权限需求的服务，{@code isEmpty()} 为真时插件干脆不挂载。
	 */
	public static DataScopeRuleMap empty() {
		return new DataScopeRuleMap(Map.of());
	}
	
	/**
	 * 按 SQL 里解析出的原始表名查规则，查不到返回 null 表示不过滤。
	 */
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
		
		/**
		 * 登记一张表的隔离规则；同一个表重复 put 以后写的为准（key 已归一化）。
		 */
		public Builder put(String table, DataScopeRule rule) {
			byTable.put(normalize(table), rule);
			return this;
		}
		
		/**
		 * 合并其它来源的规则集，供需要跨模块拼装规则的场景使用。
		 */
		public Builder putAll(DataScopeRuleMap other) {
			byTable.putAll(other.byTable);
			return this;
		}
		
		/**
		 * 冻结为不可变 Map：规则在运行期只读，避免请求线程里被改出动静。
		 */
		public DataScopeRuleMap build() {
			return new DataScopeRuleMap(Map.copyOf(byTable));
		}
	}
}
