package com.jiyun.common.datapermission;

import com.baomidou.mybatisplus.extension.plugins.handler.MultiDataPermissionHandler;
import com.jiyun.common.exception.ReLoginException;
import com.jiyun.common.security.DataScope;
import com.jiyun.common.security.JiyunSessions;
import com.jiyun.common.security.UserScope;
import lombok.extern.slf4j.Slf4j;
import net.sf.jsqlparser.expression.Expression;
import net.sf.jsqlparser.expression.LongValue;
import net.sf.jsqlparser.expression.operators.conditional.OrExpression;
import net.sf.jsqlparser.expression.operators.relational.EqualsTo;
import net.sf.jsqlparser.expression.operators.relational.ParenthesedExpressionList;
import net.sf.jsqlparser.schema.Column;
import net.sf.jsqlparser.schema.Table;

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
 *   <li>只挂「客户」角色的账号 → customer 列 = 当前 sys_user.id；该表没有 customer 列时继续按数据范围裁</li>
 *   <li>ALL → 不过滤</li>
 *   <li>WAREHOUSE → warehouse 列 = 快照里的仓库 id；未绑定仓库则 {@code 1 = 0} 拒绝</li>
 *   <li>SELF → self 列 OR 匹配当前用户 id；该表未声明 self 列则拒绝</li>
 * </ul>
 * 值一律用 {@link LongValue} 拼进表达式树，不拼接字符串，天然没有 SQL 注入面。
 * <p>
 * 生成效果举例（WAREHOUSE 范围、绑定到 3 号仓库的员工查库存）：
 * <pre>
 * 原 SQL：SELECT * FROM wms_inventory WHERE sku_code = ? AND deleted = 0
 * 实际执行：SELECT * FROM wms_inventory WHERE sku_code = ? AND deleted = 0 AND wms_inventory.warehouse_id = 3
 * </pre>
 * 也就是说业务代码里完全不用手写 warehouse_id 条件，插件在 SQL 层统一追加。
 */
@Slf4j
public class JiyunDataPermissionHandler implements MultiDataPermissionHandler {
	
	private static final String STALE_SESSION_HINT = "登录凭证缺少数据范围信息，请重新登录";
	
	private final DataScopeRules rules;
	
	public JiyunDataPermissionHandler(DataScopeRules rules) {
		this.rules = rules;
	}
	
	/**
	 * 一条 SQL 里每出现一张表，MyBatis-Plus 就回调本方法一次，各表拿到自己的过滤条件。
	 *
	 * @param table             SQL 中当前出现的表（自带别名信息）
	 * @param where             原 SQL 已有的 where 条件；这里只读不写，插件负责把返回值 AND 上去
	 * @param mappedStatementId Mapper 方法全限定名，仅用于异常/日志定位是哪条 SQL 被拦了
	 * @return 追加到 where 的条件；返回 null 表示这张表不参与数据隔离
	 */
	@Override
	public Expression getSqlSegment(Table table, Expression where, String mappedStatementId) {
		// 本服务没注册任何隔离规则 → 不处理。正常情况下插件此时根本不会挂载（见JiyunMybatisPlusAutoConfiguration），留着只是防御空规则被手工挂载的场景
		if (rules.isEmpty()) {
			return null;
		}
		
		//表未在各服务 DataScopeConfig 里显式注册 → 不过滤。主数据（角色、绩效规则、工单规则）走这条分支，否则仓管员连自己的角色都查不出来
		DataScopeRule rule = rules.find(table.getName());
		if (rule == null) {
			return null;
		}

		//取不到用户 id，说明当前线程没有登录态：定时任务、MQTT 消费、设备回调、Same-Token 服务间调用都属于「系统身份」，本就不该按某个人的范围裁数据，直接放行
		Long userId = JiyunSessions.currentUserId();
		if (userId == null) {
			return null;
		}

		//走到这里说明用户已登录，但没有快照
		UserScope scope = JiyunSessions.currentUserScope();
		if (scope == null) {
			// 升级前签发的 token 没有快照；静默放行等于绕过数据权限，静默拒绝又难以排查，所以直接报错引导重新登录
			log.warn("用户 {} 的会话缺少数据范围快照，mapper={}", userId, mappedStatementId);
			throw new ReLoginException(STALE_SESSION_HINT);
		}

		//纯客户身份优先：只能看到自己名下的单据。该表没有 customer 列时不在这里放行，
		//继续走下面的数据范围分支——客户的角色默认是 SELF，无 self 列的表会被 1 = 0 拒绝
		if (scope.isCustomerOnly() && rule.customerColumn() != null) {
			return eq(table, rule.customerColumn(), userId);
		}

		//ALL：全部数据可见
		if (scope.dataScope() == DataScope.ALL) {
			return null;
		}
		
		//SELF：只看与本人相关的行，按 self 列做 OR 匹配
		if (scope.dataScope() == DataScope.SELF) {
			return selfExpression(table, rule, userId);
		}
		
		//WAREHOUSE（默认）：只看所属仓库的行
		return warehouseExpression(table, rule, scope);
	}
	
	/**
	 * 仓库范围：表里没声明隔离列就不裁（如按主键查单条的辅助表）；
	 * 声明了列但员工没绑仓库 → 用 1 = 0 拒绝，而不是放开成全量，
	 * 否则「忘记分配仓库」会变成一个静默的越权口子。
	 */
	private Expression warehouseExpression(Table table, DataScopeRule rule, UserScope scope) {
		if (rule.warehouseColumn() == null) {
			return null;
		}
		if (scope.warehouseId() == null) {
			return deny();
		}
		return eq(table, rule.warehouseColumn(), scope.warehouseId());
	}
	
	/**
	 * 本人范围：assignee_id = me OR creator_id = me 这类多列或匹配。
	 * 表没声明 self 列时无列可匹配，同样按拒绝处理（放开等于把 ALL 漏给 SELF 角色）。
	 */
	private Expression selfExpression(Table table, DataScopeRule rule, Long userId) {
		if (rule.selfColumns().isEmpty()) {
			return deny();
		}
		Expression result = null;
		for (String column : rule.selfColumns()) {
			Expression current = eq(table, column, userId);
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
	
	/**
	 * 恒假条件 {@code 1 = 0}：用来「查不到任何行」而不是抛异常，
	 * 让未绑仓库、无 self 列这类场景表现为空列表而非接口报错。
	 */
	private Expression deny() {
		return new EqualsTo(new LongValue(1), new LongValue(0));
	}
}
