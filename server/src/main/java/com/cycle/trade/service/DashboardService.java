package com.cycle.trade.service;

import lombok.RequiredArgsConstructor;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@Service
@RequiredArgsConstructor
public class DashboardService {
    private final JdbcTemplate jdbcTemplate;

    public Map<String, Object> dashboard(Long tenantId) {
        Map<String, Object> m = new LinkedHashMap<>();
        Map<String, Object> today = jdbcTemplate.queryForMap(
                "select count(*) order_count, coalesce(sum(case when status='COMPLETED' then total_weight end),0) weight, " +
                        "coalesce(sum(case when status='COMPLETED' then total_amount end),0) amount, " +
                        "sum(case when status='COMPLETED' then 1 else 0 end) completed " +
                        "from t_order where tenant_id = ? and date(created_at) = curdate()", tenantId);
        long orderCount = num(today.get("order_count"));
        long completed = num(today.get("completed"));
        m.put("todayOrders", orderCount);
        m.put("todayWeight", today.get("weight"));
        m.put("todayAmount", today.get("amount"));
        m.put("completionRate", orderCount == 0 ? 0 : Math.round(completed * 1000.0 / orderCount) / 10.0);
        m.put("newMembers", jdbcTemplate.queryForObject(
                "select count(*) from t_member where tenant_id = ? and date(created_at) = curdate()", Long.class, tenantId));
        m.put("pendingAssign", jdbcTemplate.queryForObject(
                "select count(*) from t_order where tenant_id = ? and status = 'PENDING_ASSIGN'", Long.class, tenantId));
        m.put("pendingConfirm", jdbcTemplate.queryForObject(
                "select count(*) from t_order where tenant_id = ? and status in ('ARRIVED','WEIGHING','PENDING_CONFIRM')", Long.class, tenantId));
        m.put("pendingWithdraw", jdbcTemplate.queryForObject(
                "select count(*) from t_withdraw where tenant_id = ? and status = 'PENDING'", Long.class, tenantId));
        m.put("todayProfit", jdbcTemplate.queryForObject(
                "select coalesce(sum(profit),0) from t_sales where tenant_id = ? and date(created_at) = curdate()", BigDecimal.class, tenantId));

        Map<String, Map<String, Object>> byDate = new HashMap<>();
        for (Map<String, Object> row : jdbcTemplate.queryForList(
                "select date(created_at) d, sum(total_weight) weight, sum(total_amount) amount from t_order " +
                        "where tenant_id = ? and status = 'COMPLETED' and created_at >= date_sub(curdate(), interval 13 day) " +
                        "group by date(created_at)", tenantId)) {
            byDate.put(String.valueOf(row.get("d")), row);
        }
        List<Map<String, Object>> trend = new ArrayList<>();
        for (int i = 13; i >= 0; i--) {
            LocalDate d = LocalDate.now().minusDays(i);
            Map<String, Object> row = byDate.get(d.toString());
            Map<String, Object> item = new LinkedHashMap<>();
            item.put("date", d.toString());
            item.put("weight", row == null ? BigDecimal.ZERO : row.get("weight"));
            item.put("amount", row == null ? BigDecimal.ZERO : row.get("amount"));
            trend.add(item);
        }
        m.put("trend", trend);
        m.put("categoryStruct", jdbcTemplate.queryForList(
                "select category_name name, round(sum(net_weight),2) weight from t_weighing where tenant_id = ? " +
                        "and created_at >= date_sub(curdate(), interval 30 day) group by category_name order by weight desc limit 6", tenantId));
        m.put("stationRank", jdbcTemplate.queryForList(
                "select s.name, count(o.id) orders, coalesce(sum(o.total_weight),0) weight from t_station s " +
                        "left join t_order o on o.station_id = s.id and o.tenant_id = s.tenant_id and o.status = 'COMPLETED' " +
                        "and o.created_at >= date_sub(curdate(), interval 30 day) where s.tenant_id = ? group by s.id, s.name order by weight desc limit 5", tenantId));
        m.put("collectorRank", jdbcTemplate.queryForList(
                "select c.name, count(o.id) orders, coalesce(sum(o.total_weight),0) weight from t_collector c " +
                        "left join t_order o on o.collector_id = c.id and o.tenant_id = c.tenant_id and o.status = 'COMPLETED' " +
                        "and o.created_at >= date_sub(curdate(), interval 30 day) where c.tenant_id = ? group by c.id, c.name order by weight desc limit 5", tenantId));
        m.put("recentOrders", jdbcTemplate.queryForList(
                "select id, order_no, contact, status, total_weight, total_amount, created_at from t_order where tenant_id = ? order by id desc limit 6", tenantId));
        Long priceUpdatedDays = jdbcTemplate.queryForObject(
                "select datediff(curdate(), coalesce(max(effective_at), now())) from t_price where tenant_id = ?", Long.class, tenantId);
        m.put("priceAgeDays", priceUpdatedDays);
        return m;
    }

    private long num(Object value) {
        return value == null ? 0 : Long.parseLong(String.valueOf(value));
    }
}
