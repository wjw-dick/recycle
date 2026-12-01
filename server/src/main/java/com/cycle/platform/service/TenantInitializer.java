package com.cycle.platform.service;

import lombok.RequiredArgsConstructor;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.support.GeneratedKeyHolder;
import org.springframework.jdbc.support.KeyHolder;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.sql.PreparedStatement;
import java.sql.Statement;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

/**
 * 租户初始化模板：默认站点、品类树、基准价与系统参数。
 */
@Service
@RequiredArgsConstructor
public class TenantInitializer {
    private final JdbcTemplate jdbcTemplate;

    private record Cat(String name, List<Leaf> leaves) {
    }

    private record Leaf(String name, String unit, BigDecimal price, int hazmat) {
    }

    public void init(Long tenantId) {
        Long stationId = jdbcTemplate.query(
                "select id from t_station where tenant_id = ? order by id limit 1",
                rs -> rs.next() ? rs.getLong(1) : null, tenantId);
        if (stationId == null) {
            stationId = insertStation(tenantId);
        }

        Integer categoryCount = jdbcTemplate.queryForObject(
                "select count(*) from t_category where tenant_id = ?", Integer.class, tenantId);
        if (categoryCount == null || categoryCount == 0) {
            List<Cat> tree = new ArrayList<>();
            tree.add(new Cat("废纸", List.of(
                    new Leaf("纸箱", "kg", new BigDecimal("1.1500"), 0),
                    new Leaf("报纸", "kg", new BigDecimal("1.3500"), 0),
                    new Leaf("书本", "kg", new BigDecimal("0.9500"), 0))));
            tree.add(new Cat("废金属", List.of(
                    new Leaf("废铁", "kg", new BigDecimal("2.3500"), 0),
                    new Leaf("废铜", "kg", new BigDecimal("62.0000"), 0),
                    new Leaf("废铝", "kg", new BigDecimal("17.2000"), 0))));
            tree.add(new Cat("废塑料", List.of(
                    new Leaf("饮料瓶", "kg", new BigDecimal("2.8000"), 0),
                    new Leaf("硬塑料", "kg", new BigDecimal("4.6000"), 0))));
            tree.add(new Cat("家电", List.of(
                    new Leaf("冰箱", "台", new BigDecimal("55.0000"), 0),
                    new Leaf("洗衣机", "台", new BigDecimal("45.0000"), 0),
                    new Leaf("空调", "台", new BigDecimal("320.0000"), 0))));
            tree.add(new Cat("危废", List.of(
                    new Leaf("废电池", "kg", BigDecimal.ZERO, 1))));

            int parentSort = 1;
            for (Cat cat : tree) {
                Long parentId = insertCategory(tenantId, 0L, cat.name(), 1, "kg", 0, parentSort++, 1);
                int childSort = 1;
                for (Leaf leaf : cat.leaves()) {
                    boolean hazmat = leaf.hazmat() == 1;
                    Long childId = insertCategory(tenantId, parentId, leaf.name(), 2, leaf.unit(),
                            leaf.hazmat(), childSort++, hazmat ? 0 : 1);
                    if (!hazmat) {
                        jdbcTemplate.update(
                                "insert into t_price(tenant_id, category_id, station_id, price, version, status, effective_at, created_at) values(?,?,?,?,1,1,?,now())",
                                tenantId, childId, 0L, leaf.price(), LocalDateTime.now());
                    }
                }
            }
        }

        Integer configCount = jdbcTemplate.queryForObject(
                "select count(*) from t_sys_config where tenant_id = ?", Integer.class, tenantId);
        if (configCount == null || configCount == 0) {
            config(tenantId, "company.name", "绿循再生资源有限公司", "企业信息", "企业名称");
            config(tenantId, "order.lockMinutes", "30", "订单规则", "锁价时长（分钟）");
            config(tenantId, "order.autoCancelMinutes", "30", "订单规则", "未接单自动取消时长");
            config(tenantId, "price.adjustLimit", "3", "计价规则", "回收员可改价幅度（%）");
            config(tenantId, "settle.withdrawT1", "true", "结算规则", "提现 T+1 可用");
            config(tenantId, "settle.singleLimit", "5000", "结算规则", "单笔提现上限（元）");
            config(tenantId, "settle.dailyLimit", "20000", "结算规则", "日累计提现上限（元）");
            config(tenantId, "weigh.deductMax", "8", "计量规则", "废纸扣杂上限（%）");
            config(tenantId, "service.phone", "400-800-2026", "客服信息", "客服电话");
        }
        jdbcTemplate.update("update platform_tenant set used_seat = (select count(*) from t_sys_user where tenant_id = ?) where id = ?",
                tenantId, tenantId);
    }

    private Long insertStation(Long tenantId) {
        KeyHolder kh = new GeneratedKeyHolder();
        jdbcTemplate.update(con -> {
            PreparedStatement ps = con.prepareStatement(
                    "insert into t_station(tenant_id, name, address, lng, lat, service_radius, business_hours, manager, phone, status, created_at) values(?,?,?,?,?,?,?,?,?,1,now())",
                    Statement.RETURN_GENERATED_KEYS);
            ps.setLong(1, tenantId);
            ps.setString(2, "总部回收站");
            ps.setString(3, "杭州市西湖区文一西路 88 号");
            ps.setBigDecimal(4, new BigDecimal("120.100000"));
            ps.setBigDecimal(5, new BigDecimal("30.280000"));
            ps.setInt(6, 5000);
            ps.setString(7, "08:00-18:00");
            ps.setString(8, "张站长");
            ps.setString(9, "13800001234");
            return ps;
        }, kh);
        return kh.getKey().longValue();
    }

    private Long insertCategory(Long tenantId, Long parentId, String name, int level, String unit,
                                int hazmat, int sort, int status) {
        KeyHolder kh = new GeneratedKeyHolder();
        jdbcTemplate.update(con -> {
            PreparedStatement ps = con.prepareStatement(
                    "insert into t_category(tenant_id, parent_id, name, level, unit, hazmat, sort, status, created_at) values(?,?,?,?,?,?,?,?,now())",
                    Statement.RETURN_GENERATED_KEYS);
            ps.setLong(1, tenantId);
            ps.setLong(2, parentId);
            ps.setString(3, name);
            ps.setInt(4, level);
            ps.setString(5, unit);
            ps.setInt(6, hazmat);
            ps.setInt(7, sort);
            ps.setInt(8, status);
            return ps;
        }, kh);
        return kh.getKey().longValue();
    }

    private void config(Long tenantId, String key, String value, String group, String remark) {
        jdbcTemplate.update("insert into t_sys_config(tenant_id, config_key, config_value, group_name, remark) values(?,?,?,?,?)",
                tenantId, key, value, group, remark);
    }
}
