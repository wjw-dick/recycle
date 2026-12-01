package com.cycle.trade.service;

import com.cycle.common.AuthContext;
import lombok.RequiredArgsConstructor;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;

import java.time.LocalDate;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@Service
@RequiredArgsConstructor
public class ReportService {
    private final JdbcTemplate jdbcTemplate;

    public Map<String, Object> daily(String startDate, String endDate) {
        Long tenantId = AuthContext.tenantId();
        String start = startDate == null || startDate.isBlank() ? LocalDate.now().toString() : startDate;
        String end = endDate == null || endDate.isBlank() ? LocalDate.now().toString() : endDate;
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("summary", jdbcTemplate.queryForMap(
                "select count(*) orders, coalesce(sum(total_weight),0) weight, coalesce(sum(total_amount),0) amount, " +
                        "case when count(*) = 0 then 0 else round(sum(total_amount) / count(*), 2) end avgAmount " +
                        "from t_order where tenant_id = ? and status = 'COMPLETED' and date(completed_at) between ? and ?",
                tenantId, start, end));
        m.put("byDate", jdbcTemplate.queryForList(
                "select date(completed_at) date, count(*) orders, sum(total_weight) weight, sum(total_amount) amount " +
                        "from t_order where tenant_id = ? and status = 'COMPLETED' and date(completed_at) between ? and ? " +
                        "group by date(completed_at) order by date", tenantId, start, end));
        m.put("byStation", jdbcTemplate.queryForList(
                "select s.name, count(o.id) orders, coalesce(sum(o.total_weight),0) weight, coalesce(sum(o.total_amount),0) amount " +
                        "from t_station s left join t_order o on o.station_id = s.id and o.tenant_id = s.tenant_id and o.status='COMPLETED' " +
                        "and date(o.completed_at) between ? and ? where s.tenant_id = ? group by s.id, s.name order by amount desc",
                start, end, tenantId));
        m.put("byCollector", jdbcTemplate.queryForList(
                "select c.name, count(o.id) orders, coalesce(sum(o.total_weight),0) weight, coalesce(sum(o.total_amount),0) amount " +
                        "from t_collector c left join t_order o on o.collector_id = c.id and o.tenant_id = c.tenant_id and o.status='COMPLETED' " +
                        "and date(o.completed_at) between ? and ? where c.tenant_id = ? group by c.id, c.name order by weight desc",
                start, end, tenantId));
        m.put("byCategory", jdbcTemplate.queryForList(
                "select category_name name, sum(net_weight) weight, sum(amount) amount, count(*) records " +
                        "from t_weighing where tenant_id = ? and date(created_at) between ? and ? " +
                        "group by category_name order by weight desc", tenantId, start, end));
        return m;
    }

    public Map<String, Object> collector(String startDate, String endDate) {
        Long tenantId = AuthContext.tenantId();
        String start = startDate == null || startDate.isBlank() ? LocalDate.now().withDayOfMonth(1).toString() : startDate;
        String end = endDate == null || endDate.isBlank() ? LocalDate.now().toString() : endDate;
        List<Map<String, Object>> rows = jdbcTemplate.queryForList(
                "select c.id, c.name, c.credit_score, c.total_orders, c.total_weight, " +
                        "count(o.id) period_orders, coalesce(sum(o.total_weight),0) period_weight, coalesce(sum(o.total_amount),0) period_amount, " +
                        "sum(case when o.status = 'COMPLETED' then 1 else 0 end) completed " +
                        "from t_collector c left join t_order o on o.collector_id = c.id and o.tenant_id = c.tenant_id " +
                        "and date(o.created_at) between ? and ? where c.tenant_id = ? group by c.id, c.name, c.credit_score, c.total_orders, c.total_weight " +
                        "order by period_weight desc", start, end, tenantId);
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("rows", rows);
        m.put("totalWeight", rows.stream().map(r -> r.get("period_weight")).filter(v -> v != null)
                .map(v -> new java.math.BigDecimal(String.valueOf(v))).reduce(java.math.BigDecimal.ZERO, java.math.BigDecimal::add));
        return m;
    }

    public Map<String, Object> category(String startDate, String endDate) {
        Long tenantId = AuthContext.tenantId();
        String start = startDate == null || startDate.isBlank() ? LocalDate.now().minusDays(30).toString() : startDate;
        String end = endDate == null || endDate.isBlank() ? LocalDate.now().toString() : endDate;
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("rows", jdbcTemplate.queryForList(
                "select category_name name, sum(net_weight) weight, sum(amount) amount, count(*) records " +
                        "from t_weighing where tenant_id = ? and date(created_at) between ? and ? group by category_name order by weight desc",
                tenantId, start, end));
        m.put("totalWeight", jdbcTemplate.queryForObject(
                "select coalesce(sum(net_weight),0) from t_weighing where tenant_id = ? and date(created_at) between ? and ?",
                java.math.BigDecimal.class, tenantId, start, end));
        return m;
    }
}
