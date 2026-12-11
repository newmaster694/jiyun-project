package com.jiyun.common.datapermission;

import com.baomidou.mybatisplus.extension.plugins.handler.MultiDataPermissionHandler;
import com.jiyun.common.exception.ReLoginException;
import com.jiyun.common.security.DataScope;
import com.jiyun.common.security.EmployeeScope;
import com.jiyun.common.security.JiyunSessions;
import net.sf.jsqlparser.expression.Expression;
import net.sf.jsqlparser.expression.LongValue;
import net.sf.jsqlparser.expression.operators.conditional.OrExpression;
import net.sf.jsqlparser.expression.operators.relational.EqualsTo;
import net.sf.jsqlparser.expression.operators.relational.ParenthesedExpressionList;
import net.sf.jsqlparser.schema.Column;
import net.sf.jsqlparser.schema.Table;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * 数据权限条件生成器。
 * <p>
 * 实现 {@link MultiDataPermissionHandler} 而不是旧的 DataPermissionHandler：
 * 前者由 MyBatis-Plus 对 SQL 里出现的**每张表**分别回调，并告知表别名，
 * 我们只需返回该表的追加条件，插件负责用 AND 拼到原 where 后面（不会覆盖原条件）。
 * <p>
 * 生效矩阵：
 * <ul>
 *   <li>未注册的表 → 不过滤</li>
 *   <li>无请求上下文（定时任务/MQTT 消费/设备回调/服务间 Same-Token 调用）→ 不过滤，视为系统身份</li>
 *   <li>客户会话 → customer 列 = 当前客户 id</li>
 *   <li>员工 ALL → 不过滤</li>
 *   <li>员工 WAREHOUSE → warehouse 列 = 快照里的仓库 id；未绑定仓库则 {@code 1 = 0} 拒绝</li>
 *   <li>员工 SELF → self 列 OR 匹配当前员工 id；该表未声明 self 列则拒绝</li>
 * </ul>
 * 值一律用 {@link LongValue} 拼进表达式树，不拼接字符串，天然没有 SQL 注入面。
 */
public class JiyunDataPermissionHandler implements MultiDataPermissionHandler {
	
	private static final Logger log = LoggerFactory.getLogger(JiyunDataPermissionHandler.class);
	
	private static final String STALE_SESSION_HINT = "登录凭证缺少数据范围信息，请重新登录";
	
	private final DataScopeRules rules;
	
	public JiyunDataPermissionHandler(DataScopeRules rules) {
		this.rules = rules;
	}
	
	@Override
	public Expression getSqlSegment(Table table, Expression where, String mappedStatementId) {
		if (rules.isEmpty()) {
			return null;
		}
		DataScopeRule rule = rules.find(table.getName());
		if (rule == null) {
			return null;
		}
		
		Long customerId = JiyunSessions.currentCustomerId();
		if (customerId != null) {
			return rule.customerColumn() == null ? null : eq(table, rule.customerColumn(), customerId);
		}
		
		Long employeeId = JiyunSessions.currentEmployeeId();
		if (employeeId == null) {
			return null;
		}
		
		EmployeeScope scope = JiyunSessions.currentEmployeeScope();
		if (scope == null) {
			// 升级前签发的 token 没有快照；静默放行等于绕过数据权限，静默拒绝又难以排查，
			// 所以直接报错引导重新登录
			log.warn("员工 {} 的会话缺少数据范围快照，mapper={}", employeeId, mappedStatementId);
			throw new ReLoginException(STALE_SESSION_HINT);
		}
		
		if (scope.dataScope() == DataScope.ALL) {
			return null;
		}
		if (scope.dataScope() == DataScope.SELF) {
			return selfExpression(table, rule, employeeId);
		}
		return warehouseExpression(table, rule, scope);
	}
	
	private Expression warehouseExpression(Table table, DataScopeRule rule, EmployeeScope scope) {
		if (rule.warehouseColumn() == null) {
			return null;
		}
		if (scope.warehouseId() == null) {
			return deny();
		}
		return eq(table, rule.warehouseColumn(), scope.warehouseId());
	}
	
	private Expression selfExpression(Table table, DataScopeRule rule, Long employeeId) {
		if (rule.selfColumns().isEmpty()) {
			return deny();
		}
		Expression result = null;
		for (String column : rule.selfColumns()) {
			Expression current = eq(table, column, employeeId);
			result = result == null ? current : new OrExpression(result, current);
		}
		// 多列 OR 必须加括号，否则插件把它 AND 到原 where 后面时会被 OR 打断优先级
		return rule.selfColumns().size() > 1 ? new ParenthesedExpressionList<>(result) : result;
	}
	
	/**
	 * 用别名限定列名，避免多表 join 时列名歧义；无别名时退回原表名
	 * （保留反引号，否则 order 这类保留字表名会拼出非法 SQL）。
	 */
	private String qualifier(Table table) {
		if (table.getAlias() != null && table.getAlias().getName() != null) {
			return table.getAlias().getName();
		}
		return table.getName();
	}
	
	private Expression eq(Table table, String columnName, Long value) {
		return new EqualsTo(new Column(new Table(qualifier(table)), columnName), new LongValue(value));
	}
	
	private Expression deny() {
		return new EqualsTo(new LongValue(1), new LongValue(0));
	}
}
