package com.cycle.platform.service;

import com.cycle.platform.entity.PlatformPlan;
import com.cycle.platform.mapper.PlatformPlanMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.CommandLineRunner;
import org.springframework.core.annotation.Order;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.support.GeneratedKeyHolder;
import org.springframework.jdbc.support.KeyHolder;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.sql.PreparedStatement;
import java.sql.Statement;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.YearMonth;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Random;

@Slf4j
@Component
@Order(1)
@RequiredArgsConstructor
public class DataInitializer implements CommandLineRunner {
    private final JdbcTemplate jdbcTemplate;
    private final PlatformPlanMapper planMapper;
    private final TenantInitializer tenantInitializer;
    private final BCryptPasswordEncoder encoder = new BCryptPasswordEncoder();
    private final Random random = new Random(20261201);
    private int pendingSeq = 500;
    private int inboundSeq = 500;

    @Override
    public void run(String... args) {
        Integer count = jdbcTemplate.queryForObject("select count(*) from platform_user", Integer.class);
        if (count != null && count > 0) {
            return;
        }
        log.info("开始初始化平台演示数据...");
        seedPlans();
        seedPlatformUsers();
        seedTenants();
        seedDemoBusiness();
        seedBills();
        seedAnnouncements();
        seedAudits();
        log.info("平台演示数据初始化完成");
    }

    private void seedPlans() {
        plan("试用版", 5, 1, 2, 200, 10000, "0", "0", 14, 1);
        plan("标准版", 30, 5, 50, 5000, 500000, "399", "3990", 14, 0);
        plan("专业版", 100, 20, 200, 20000, 2000000, "899", "8990", 14, 0);
        plan("旗舰版", 9999, 9999, 1024, 50000, 10000000, "1999", "19990", 14, 0);
    }

    private void plan(String name, int seats, int stores, int storage, int sms, int api,
                      String month, String year, int trial, int def) {
        PlatformPlan p = new PlatformPlan();
        p.setName(name);
        p.setSeatLimit(seats);
        p.setStoreLimit(stores);
        p.setStorageGb(storage);
        p.setSmsQuota(sms);
        p.setApiQuota(api);
        p.setPriceMonth(new BigDecimal(month));
        p.setPriceYear(new BigDecimal(year));
        p.setTrialDays(trial);
        p.setStatus(1);
        p.setIsDefault(def);
        p.setCreatedAt(LocalDateTime.now());
        planMapper.insert(p);
    }

    private void seedPlatformUsers() {
        platformUser("admin", "Admin@123", "平台超管", "PLATFORM_ADMIN");
        platformUser("operator", "Operator@123", "平台运营", "PLATFORM_OPERATOR");
        platformUser("finance", "Finance@123", "平台财务", "PLATFORM_FINANCE");
    }

    private void platformUser(String username, String password, String nickname, String role) {
        jdbcTemplate.update("insert into platform_user(username, password, nickname, role, status, created_at) values(?,?,?,?,1,?)",
                username, encoder.encode(password), nickname, role, LocalDateTime.now());
    }

    private void seedTenants() {
        Long demo = tenant("LX202601", "绿循再生资源有限公司", "综合回收", "王海", "13800001111",
                "专业版", "ACTIVE", LocalDateTime.now().plusYears(1), 100, 20, 200, 20000, 2000000, 5, 2);
        tenant("LX202602", "城北纸业回收站", "废纸专营", "刘芳", "13800002222",
                "标准版", "TRIAL", LocalDateTime.now().plusDays(7), 30, 5, 50, 5000, 500000, 1, 1);
        tenant("LX202603", "甬城金属回收有限公司", "废金属", "陈立", "13800003333",
                "旗舰版", "ARREARS", LocalDateTime.now().minusDays(12), 9999, 9999, 1024, 50000, 10000000, 2, 3);
        tenant("LX202604", "家宝家电回收服务部", "家电回收", "周敏", "13800004444",
                "试用版", "SUSPENDED", LocalDateTime.now().minusDays(30), 5, 1, 2, 200, 10000, 1, 0);

        for (Map<String, Object> t : jdbcTemplate.queryForList("select id, name from platform_tenant")) {
            Long id = Long.valueOf(String.valueOf(t.get("id")));
            String name = String.valueOf(t.get("name"));
            String username = "LX202601".equalsIgnoreCase(String.valueOf(jdbcTemplate.queryForObject(
                    "select tenant_code from platform_tenant where id = ?", String.class, id))) ? "tadmin" : "admin";
            jdbcTemplate.update("insert into t_sys_user(tenant_id, username, password, nickname, role_code, status, created_at) values(?,?,?,?,?,1,?)",
                    id, username, encoder.encode("Admin@123"), name + " 管理员", "TENANT_ADMIN", LocalDateTime.now());
            jdbcTemplate.update("insert into t_sys_user(tenant_id, username, password, nickname, role_code, status, created_at) values(?,?,?,?,?,1,?)",
                    id, "dispatcher", encoder.encode("Dispatch@123"), "调度员", "DISPATCHER", LocalDateTime.now());
            tenantInitializer.init(id);
        }
        jdbcTemplate.update("update platform_tenant set used_seat = 4, used_store = 2, used_storage = 36, used_sms = 3200, used_api = 168000 where tenant_code = 'LX202601'");
        jdbcTemplate.update("update platform_tenant set used_seat = 2, used_store = 1, used_storage = 8, used_sms = 260, used_api = 32000 where tenant_code = 'LX202602'");
        jdbcTemplate.update("update platform_tenant set used_seat = 3, used_store = 3, used_storage = 320, used_sms = 43000, used_api = 5400000 where tenant_code = 'LX202603'");
    }

    private Long tenant(String code, String name, String industry, String contact, String phone, String planName,
                        String status, LocalDateTime expire, int seats, int stores, int storage, int sms, int api,
                        int usedSeat, int usedStore) {
        Long planId = jdbcTemplate.queryForObject("select id from platform_plan where name = ?", Long.class, planName);
        Long id = insert("insert into platform_tenant(tenant_code, name, industry, contact, phone, plan_id, status, expire_at, seat_limit, store_limit, storage_gb, sms_quota, api_quota, used_seat, used_store, used_storage, used_sms, used_api, created_at) values(?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?)",
                code, name, industry, contact, phone, planId, status, expire, seats, stores, storage, sms, api,
                usedSeat, usedStore, 0, 0, 0, LocalDateTime.now().minusMonths(8));
        return id;
    }

    private void seedDemoBusiness() {
        Long tenantId = jdbcTemplate.queryForObject("select id from platform_tenant where tenant_code = 'LX202601'", Long.class);
        Long station1 = jdbcTemplate.queryForObject("select id from t_station where tenant_id = ? order by id limit 1", Long.class, tenantId);
        Long station2 = insert("insert into t_station(tenant_id, name, address, lng, lat, service_radius, business_hours, manager, phone, status, created_at) values(?,?,?,?,?,?,?,?,?,1,?)",
                tenantId, "城西分站", "杭州市西湖区紫金港路 21 号", new BigDecimal("120.080000"), new BigDecimal("30.300000"),
                4000, "08:30-17:30", "李站长", "13800005678", LocalDateTime.now().minusMonths(6));

        List<Long> collectorIds = new ArrayList<>();
        collectorIds.add(collector(tenantId, station1, "李建国", "13900001111", "电动三轮车", "废纸,废塑料"));
        collectorIds.add(collector(tenantId, station1, "王强", "13900002222", "小货车", "废金属,家电"));
        collectorIds.add(collector(tenantId, station2, "陈师傅", "13900003333", "电动三轮车", "废纸,废金属,废塑料,家电"));
        collectorIds.add(collector(tenantId, station2, "赵磊", "13900004444", "面包车", "家电,废金属"));
        creditWallet(tenantId, "COLLECTOR", collectorIds.get(0), "李建国", new BigDecimal("1268.50"),
                "COMMISSION", null, "本月回收提成", LocalDateTime.now().minusDays(3));
        creditWallet(tenantId, "COLLECTOR", collectorIds.get(1), "王强", new BigDecimal("986.00"),
                "COMMISSION", null, "本月回收提成", LocalDateTime.now().minusDays(3));

        List<Long> memberIds = new ArrayList<>();
        String[][] members = {
                {"张阿姨", "13711112222"}, {"滨江写字楼物业", "13711113333"}, {"李叔", "13711114444"},
                {"绿城便利店", "13711115555"}, {"王女士", "13711116666"}, {"西溪社区 12 幢", "13711117777"},
                {"华星时代广场", "13711118888"}, {"刘先生", "13711119999"}
        };
        for (int i = 0; i < members.length; i++) {
            Long memberId = insert("insert into t_member(tenant_id, nickname, phone, source, station_id, level, total_weight, total_amount, points, status, created_at) values(?,?,?,?,?,?,?,?,?,?,?)",
                    tenantId, members[i][0], members[i][1], i % 3 == 0 ? "MINIAPP" : "ADMIN",
                    i % 2 == 0 ? station1 : station2, i < 2 ? "高频" : "普通",
                    BigDecimal.ZERO, BigDecimal.ZERO, 0, "NORMAL", LocalDateTime.now().minusDays(90 - i * 7));
            memberIds.add(memberId);
        }

        List<Long> categoryIds = jdbcTemplate.queryForList(
                "select id from t_category where tenant_id = ? and parent_id <> 0 and hazmat = 0 and status = 1 order by id", Long.class, tenantId);
        Map<Long, BigDecimal> prices = new HashMap<>();
        for (Long cid : categoryIds) {
            BigDecimal price = jdbcTemplate.query("select price from t_price where tenant_id = ? and station_id = 0 and category_id = ?",
                    rs -> rs.next() ? rs.getBigDecimal(1) : BigDecimal.ZERO, tenantId, cid);
            prices.put(cid, price);
        }

        Map<String, Integer> seq = new HashMap<>();
        List<Long> completedOrders = new ArrayList<>();
        // 30 天历史完成订单
        for (int day = 29; day >= 0; day--) {
            int ordersToday = day <= 6 ? 3 : (day % 3 == 0 ? 2 : 1);
            for (int n = 0; n < ordersToday; n++) {
                LocalDateTime created = LocalDateTime.now().minusDays(day)
                        .withHour(8 + random.nextInt(9)).withMinute(random.nextInt(60));
                int itemCount = random.nextInt(10) < 4 ? 2 : 1;
                Long memberId = memberIds.get(random.nextInt(memberIds.size()));
                Long collectorId = collectorIds.get(random.nextInt(collectorIds.size()));
                Long stationId = random.nextBoolean() ? station1 : station2;
                String contact = jdbcTemplate.queryForObject("select nickname from t_member where id = ?", String.class, memberId);
                String phone = jdbcTemplate.queryForObject("select phone from t_member where id = ?", String.class, memberId);
                String date = created.toLocalDate().toString().replace("-", "");
                int no = seq.merge(date, 1000, Integer::sum);
                String orderNo = "HM" + date + String.format("%06d", no);
                BigDecimal totalWeight = BigDecimal.ZERO;
                BigDecimal totalAmount = BigDecimal.ZERO;
                List<Map<String, Object>> lines = new ArrayList<>();
                for (int k = 0; k < itemCount; k++) {
                    Long cid = categoryIds.get(random.nextInt(categoryIds.size()));
                    String cname = jdbcTemplate.queryForObject("select name from t_category where id = ?", String.class, cid);
                    String unit = jdbcTemplate.queryForObject("select unit from t_category where id = ?", String.class, cid);
                    BigDecimal net = BigDecimal.valueOf(15 + random.nextInt(70)).setScale(2, RoundingMode.HALF_UP);
                    BigDecimal tare = BigDecimal.valueOf(random.nextInt(4));
                    BigDecimal gross = net.add(tare);
                    BigDecimal deduct = BigDecimal.valueOf(random.nextInt(5)).divide(new BigDecimal("100"), 4, RoundingMode.HALF_UP);
                    BigDecimal price = prices.get(cid);
                    BigDecimal amount = price.multiply(net).multiply(BigDecimal.ONE.subtract(deduct)).setScale(2, RoundingMode.HALF_UP);
                    totalWeight = totalWeight.add(net);
                    totalAmount = totalAmount.add(amount);
                    lines.add(Map.of("categoryId", cid, "name", cname, "unit", unit, "price", price,
                            "net", net, "tare", tare, "gross", gross, "deduct", deduct, "amount", amount));
                }
                Long orderId = insert("insert into t_order(tenant_id, order_no, type, member_id, station_id, collector_id, contact, phone, address, appointment_start, status, item_count, est_weight, total_weight, total_amount, price_snapshot, remark, source, version, accepted_at, completed_at, created_at) values(?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?)",
                        tenantId, orderNo, "HOME", memberId, stationId, collectorId, contact, phone,
                        "杭州市西湖区某小区 " + (10 + random.nextInt(60)) + " 号", created.plusMinutes(30), "COMPLETED",
                        lines.size(), totalWeight, totalWeight, totalAmount, "{}", "演示数据", "MINIAPP", 0,
                        created.plusMinutes(5), created.plusHours(2), created);
                completedOrders.add(orderId);
                for (Map<String, Object> line : lines) {
                    Long cid = (Long) line.get("categoryId");
                    BigDecimal net = (BigDecimal) line.get("net");
                    BigDecimal price = (BigDecimal) line.get("price");
                    BigDecimal amount = (BigDecimal) line.get("amount");
                    Long itemId = insert("insert into t_order_item(tenant_id, order_id, category_id, category_name, unit, price, estimated_weight, weight, tare_weight, net_weight, deduct_rate, amount, status) values(?,?,?,?,?,?,?,?,?,?,?,?,?)",
                            tenantId, orderId, cid, line.get("name"), line.get("unit"), price, net, line.get("gross"),
                            line.get("tare"), net, line.get("deduct"), amount, "DONE");
                    insert("insert into t_weighing(tenant_id, order_id, item_id, order_no, category_name, gross_weight, tare_weight, net_weight, deduct_rate, unit_price, amount, source, photos, signature, operator, created_at) values(?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?)",
                            tenantId, orderId, itemId, orderNo, line.get("name"), line.get("gross"), line.get("tare"),
                            net, line.get("deduct"), price, amount, random.nextInt(10) < 8 ? "MANUAL" : "BLE", null,
                            "电子签名", "系统演示", created.plusHours(2));
                    inbound(tenantId, stationId, cid, String.valueOf(line.get("name")), orderNo, net, price, amount, created.plusHours(2));
                }
                creditWallet(tenantId, "MEMBER", memberId, contact, totalAmount, "ORDER", orderId, "订单 " + orderNo + " 回收结算", created.plusHours(2));
                jdbcTemplate.update("update t_member set total_weight = total_weight + ?, total_amount = total_amount + ?, points = points + ? where id = ?",
                        totalWeight, totalAmount, totalAmount.intValue(), memberId);
                jdbcTemplate.update("update t_collector set total_orders = total_orders + 1, total_weight = total_weight + ? where id = ?",
                        totalWeight, collectorId);
            }
        }

        // 今日待处理订单
        seedPendingOrders(tenantId, station1, station2, memberIds, categoryIds, prices, "PENDING_ASSIGN", 4);
        seedPendingOrders(tenantId, station1, station2, memberIds, categoryIds, prices, "ACCEPTED", 2);
        seedPendingOrders(tenantId, station1, station2, memberIds, categoryIds, prices, "DEPARTED", 1);
        seedPendingOrders(tenantId, station1, station2, memberIds, categoryIds, prices, "ARRIVED", 2);
        seedPendingOrders(tenantId, station1, station2, memberIds, categoryIds, prices, "CANCELLED", 1);

        // 打包
        List<Long> batches = new ArrayList<>();
        for (Map<String, Object> stock : jdbcTemplate.queryForList(
                "select * from t_stock where tenant_id = ? and available_weight > 30 order by available_weight desc limit 5", tenantId)) {
            BigDecimal available = new BigDecimal(String.valueOf(stock.get("available_weight")));
            BigDecimal weight = available.multiply(new BigDecimal("0.45")).setScale(2, RoundingMode.HALF_UP);
            BigDecimal avgCost = new BigDecimal(String.valueOf(stock.get("avg_cost")));
            BigDecimal cost = avgCost.multiply(weight).setScale(2, RoundingMode.HALF_UP);
            String month = YearMonth.now().toString().replace("-", "");
            Integer bc = jdbcTemplate.queryForObject("select count(*) from t_batch where tenant_id = ?", Integer.class, tenantId);
            String batchNo = "PB" + month + String.format("%04d", 500 + (bc == null ? 0 : bc) + 1);
            Long batchId = insert("insert into t_batch(tenant_id, batch_no, station_id, category_id, category_name, weight, sold_weight, avg_cost, cost_amount, profit_amount, packer, photos, status, created_at) values(?,?,?,?,?,?,?,?,?,?,?,?,?,?)",
                    tenantId, batchNo, stock.get("station_id"), stock.get("category_id"), stock.get("category_name"),
                    weight, BigDecimal.ZERO, avgCost, cost, BigDecimal.ZERO, "李站长", null, "OPEN", LocalDateTime.now().minusDays(5));
            jdbcTemplate.update("update t_stock set packed_weight = packed_weight + ?, available_weight = available_weight - ? where id = ?",
                    weight, weight, stock.get("id"));
            batches.add(batchId);
        }

        // 销售
        List<Long> customers = new ArrayList<>();
        customers.add(customer(tenantId, "浙江再生纸业有限公司", "SCRAP", "91330100MA2XXXXX1A", "沈经理", "13600001111", "CREDIT", 30, 500000));
        customers.add(customer(tenantId, "华东金属熔炼厂", "SCRAP", "91330100MA2XXXXX2B", "钱经理", "13600002222", "CREDIT", 45, 1000000));
        customers.add(customer(tenantId, "杭州家电拆解中心", "SCRAP", "91330100MA2XXXXX3C", "孙经理", "13600003333", "CASH", 0, 0));
        int saleIndex = 0;
        for (Long batchId : batches) {
            Map<String, Object> b = jdbcTemplate.queryForMap("select * from t_batch where id = ?", batchId);
            BigDecimal weight = new BigDecimal(String.valueOf(b.get("weight"))).multiply(new BigDecimal("0.6")).setScale(2, RoundingMode.HALF_UP);
            BigDecimal avgCost = new BigDecimal(String.valueOf(b.get("avg_cost")));
            BigDecimal price = avgCost.multiply(new BigDecimal("1.28")).setScale(4, RoundingMode.HALF_UP);
            BigDecimal amount = weight.multiply(price).setScale(2, RoundingMode.HALF_UP);
            BigDecimal cost = avgCost.multiply(weight).setScale(2, RoundingMode.HALF_UP);
            BigDecimal freight = new BigDecimal("120.00");
            BigDecimal profit = amount.subtract(cost).subtract(freight);
            Long customerId = customers.get(saleIndex % customers.size());
            String customerName = jdbcTemplate.queryForObject("select name from t_customer where id = ?", String.class, customerId);
            String date = LocalDate.now().minusDays(saleIndex + 1).toString().replace("-", "");
            String salesNo = "XS" + date + String.format("%06d", 500 + saleIndex + 1);
            insert("insert into t_sales(tenant_id, sales_no, customer_id, customer_name, station_id, batch_id, batch_no, category_name, weight, price, amount, freight, cost_amount, profit, status, sold_at, created_at) values(?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?)",
                    tenantId, salesNo, customerId, customerName, b.get("station_id"), batchId, b.get("batch_no"),
                    b.get("category_name"), weight, price, amount, freight, cost, profit, "SETTLED",
                    LocalDateTime.now().minusDays(saleIndex + 1), LocalDateTime.now().minusDays(saleIndex + 1));
            jdbcTemplate.update("update t_batch set sold_weight = ?, profit_amount = ?, status = 'PARTIAL' where id = ?",
                    weight, profit, batchId);
            jdbcTemplate.update("update t_stock set out_weight = out_weight + ? where tenant_id = ? and station_id = ? and category_id = ?",
                    weight, tenantId, b.get("station_id"), b.get("category_id"));
            saleIndex++;
        }

        // 提现待审
        pendingWithdraw(tenantId, "MEMBER", "张阿姨", "13711112222", new BigDecimal("120.00"), "微信零钱");
        pendingWithdraw(tenantId, "COLLECTOR", "李建国", "13900001111", new BigDecimal("300.00"), "银行卡 尾号 6688");

        // 系统配置与审计
        jdbcTemplate.update("insert into t_audit(tenant_id, operator, module, action, detail, ip, created_at) values(?,?,?,?,?,?,?)",
                tenantId, "tadmin", "品类与价格", "批量调价", "调整废纸类基准价，版本 +1", "127.0.0.1", LocalDateTime.now().minusDays(1));
        jdbcTemplate.update("insert into t_audit(tenant_id, operator, module, action, detail, ip, created_at) values(?,?,?,?,?,?,?)",
                tenantId, "dispatcher", "调度中心", "指派回收员", "订单指派给李建国", "127.0.0.1", LocalDateTime.now().minusHours(3));
    }

    private void seedPendingOrders(Long tenantId, Long station1, Long station2, List<Long> memberIds,
                                   List<Long> categoryIds, Map<Long, BigDecimal> prices, String status, int count) {
        for (int i = 0; i < count; i++) {
            LocalDateTime created = LocalDateTime.now().minusHours(1 + i).withMinute(random.nextInt(60));
            String date = created.toLocalDate().toString().replace("-", "");
            String orderNo = "HM" + date + String.format("%06d", pendingSeq++);
            Long memberId = memberIds.get(random.nextInt(memberIds.size()));
            String contact = jdbcTemplate.queryForObject("select nickname from t_member where id = ?", String.class, memberId);
            String phone = jdbcTemplate.queryForObject("select phone from t_member where id = ?", String.class, memberId);
            Long cid = categoryIds.get(random.nextInt(categoryIds.size()));
            String cname = jdbcTemplate.queryForObject("select name from t_category where id = ?", String.class, cid);
            String unit = jdbcTemplate.queryForObject("select unit from t_category where id = ?", String.class, cid);
            BigDecimal estimated = BigDecimal.valueOf(20 + random.nextInt(50));
            Long orderId = insert("insert into t_order(tenant_id, order_no, type, member_id, station_id, contact, phone, address, appointment_start, status, item_count, est_weight, total_weight, total_amount, price_snapshot, remark, source, version, cancel_reason, created_at) values(?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?)",
                    tenantId, orderNo, "HOME", memberId, random.nextBoolean() ? station1 : station2, contact, phone,
                    "杭州市西湖区文三路 " + (50 + random.nextInt(100)) + " 号", created.plusHours(2), status, 1,
                    estimated, BigDecimal.ZERO, BigDecimal.ZERO, "{}", "客户备注：请提前电话联系",
                    "MINIAPP", 0, "CANCELLED".equals(status) ? "客户临时取消" : null, created);
            insert("insert into t_order_item(tenant_id, order_id, category_id, category_name, unit, price, estimated_weight, weight, tare_weight, net_weight, deduct_rate, amount, status) values(?,?,?,?,?,?,?,?,?,?,?,?,?)",
                    tenantId, orderId, cid, cname, unit, prices.get(cid), estimated, BigDecimal.ZERO, BigDecimal.ZERO,
                    BigDecimal.ZERO, BigDecimal.ZERO, BigDecimal.ZERO, "PENDING");
        }
    }

    private void inbound(Long tenantId, Long stationId, Long categoryId, String categoryName, String sourceNo,
                         BigDecimal weight, BigDecimal price, BigDecimal amount, LocalDateTime time) {
        Integer no = jdbcTemplate.queryForObject("select count(*) from t_inbound where tenant_id = ? and date(created_at) = ?",
                Integer.class, tenantId, time.toLocalDate());
        String inboundNo = "RK" + time.toLocalDate().toString().replace("-", "") + String.format("%06d", inboundSeq++);
        insert("insert into t_inbound(tenant_id, inbound_no, station_id, category_id, category_name, source_type, source_no, weight, unit_price, amount, status, created_at) values(?,?,?,?,?,?,?,?,?,?,?,?)",
                tenantId, inboundNo, stationId, categoryId, categoryName, "ORDER", sourceNo, weight, price, amount, "NORMAL", time);
        Map<String, Object> stock = jdbcTemplate.query(
                "select * from t_stock where tenant_id = ? and station_id = ? and category_id = ?",
                rs -> rs.next() ? Map.<String, Object>of(
                        "id", rs.getLong("id"),
                        "in_weight", rs.getBigDecimal("in_weight"),
                        "in_amount", rs.getBigDecimal("in_amount"),
                        "available_weight", rs.getBigDecimal("available_weight")) : null,
                tenantId, stationId, categoryId);
        if (stock == null) {
            insert("insert into t_stock(tenant_id, station_id, category_id, category_name, in_weight, packed_weight, out_weight, available_weight, in_amount, avg_cost, updated_at) values(?,?,?,?,?,?,?,?,?,?,?)",
                    tenantId, stationId, categoryId, categoryName, weight, BigDecimal.ZERO, BigDecimal.ZERO, weight,
                    amount, weight.signum() == 0 ? BigDecimal.ZERO : amount.divide(weight, 4, RoundingMode.HALF_UP), time);
        } else {
            BigDecimal newIn = ((BigDecimal) stock.get("in_weight")).add(weight);
            BigDecimal newAmount = ((BigDecimal) stock.get("in_amount")).add(amount);
            jdbcTemplate.update("update t_stock set in_weight = ?, in_amount = ?, available_weight = ?, avg_cost = ? where id = ?",
                    newIn, newAmount, ((BigDecimal) stock.get("available_weight")).add(weight),
                    newIn.signum() == 0 ? BigDecimal.ZERO : newAmount.divide(newIn, 4, RoundingMode.HALF_UP),
                    stock.get("id"));
        }
    }

    private void creditWallet(Long tenantId, String ownerType, Long ownerId, String ownerName, BigDecimal amount,
                              String refType, Long refId, String remark, LocalDateTime time) {
        Map<String, Object> wallet = jdbcTemplate.query(
                "select id, balance, total_income from t_wallet where tenant_id = ? and owner_type = ? and owner_id = ?",
                rs -> rs.next() ? Map.<String, Object>of("id", rs.getLong("id"),
                        "balance", rs.getBigDecimal("balance"), "total_income", rs.getBigDecimal("total_income")) : null,
                tenantId, ownerType, ownerId);
        Long walletId;
        BigDecimal newBalance;
        if (wallet == null) {
            newBalance = amount;
            walletId = insert("insert into t_wallet(tenant_id, owner_type, owner_id, owner_name, balance, frozen, total_income, version, created_at) values(?,?,?,?,?,?,?,0,?)",
                    tenantId, ownerType, ownerId, ownerName, amount, BigDecimal.ZERO, amount, time);
        } else {
            walletId = (Long) wallet.get("id");
            newBalance = ((BigDecimal) wallet.get("balance")).add(amount);
            jdbcTemplate.update("update t_wallet set balance = ?, total_income = total_income + ? where id = ?",
                    newBalance, amount, walletId);
        }
        insert("insert into t_wallet_txn(tenant_id, wallet_id, txn_no, type, amount, balance_after, ref_type, ref_id, remark, created_at) values(?,?,?,?,?,?,?,?,?,?)",
                tenantId, walletId, "W" + System.nanoTime(), "INCOME", amount, newBalance, refType, refId, remark, time);
    }

    private void pendingWithdraw(Long tenantId, String ownerType, String ownerName, String phone,
                                 BigDecimal amount, String account) {
        Map<String, Object> wallet = jdbcTemplate.query(
                "select id, balance from t_wallet where tenant_id = ? and owner_type = ? and owner_name = ? order by balance desc limit 1",
                rs -> rs.next() ? Map.<String, Object>of("id", rs.getLong("id"), "balance", rs.getBigDecimal("balance")) : null,
                tenantId, ownerType, ownerName);
        if (wallet == null || ((BigDecimal) wallet.get("balance")).compareTo(amount) < 0) {
            return;
        }
        Long walletId = (Long) wallet.get("id");
        BigDecimal newBalance = ((BigDecimal) wallet.get("balance")).subtract(amount);
        jdbcTemplate.update("update t_wallet set balance = ?, frozen = frozen + ? where id = ?", newBalance, amount, walletId);
        Integer no = jdbcTemplate.queryForObject("select count(*) from t_withdraw where tenant_id = ?", Integer.class, tenantId);
        String withdrawNo = "TX" + LocalDate.now().toString().replace("-", "") + String.format("%06d", 500 + (no == null ? 0 : no) + 1);
        Long withdrawId = insert("insert into t_withdraw(tenant_id, withdraw_no, owner_type, owner_id, owner_name, amount, status, account_info, created_at) values(?,?,?,?,?,?,?,?,?)",
                tenantId, withdrawNo, ownerType,
                jdbcTemplate.queryForObject("select owner_id from t_wallet where id = ?", Long.class, walletId),
                ownerName, amount, "PENDING", account, LocalDateTime.now().minusHours(5));
        insert("insert into t_wallet_txn(tenant_id, wallet_id, txn_no, type, amount, balance_after, ref_type, ref_id, remark, created_at) values(?,?,?,?,?,?,?,?,?,?)",
                tenantId, walletId, "W" + System.nanoTime(), "FROZEN", amount.negate(), newBalance, "WITHDRAW", withdrawId,
                "提现冻结", LocalDateTime.now().minusHours(5));
    }

    private Long collector(Long tenantId, Long stationId, String name, String phone, String vehicle, String categories) {
        return insert("insert into t_collector(tenant_id, name, phone, station_id, vehicle, categories, status, credit_score, total_orders, total_weight, created_at) values(?,?,?,?,?,?,1,?,0,0,?)",
                tenantId, name, phone, stationId, vehicle, categories, 95 + random.nextInt(6), LocalDateTime.now().minusMonths(6));
    }

    private Long customer(Long tenantId, String name, String type, String creditCode, String contact, String phone,
                          String settleType, int creditDays, double creditLimit) {
        return insert("insert into t_customer(tenant_id, name, type, credit_code, contact, phone, address, settle_type, credit_days, credit_limit, status, created_at) values(?,?,?,?,?,?,?,?,?,?,1,?)",
                tenantId, name, type, creditCode, contact, phone, "杭州市余杭区工业园", settleType, creditDays,
                new BigDecimal(creditLimit), LocalDateTime.now().minusMonths(3));
    }

    private void seedBills() {
        int index = 0;
        YearMonth current = YearMonth.now();
        for (int m = 5; m >= 0; m--) {
            YearMonth month = current.minusMonths(m);
            for (Map<String, Object> t : jdbcTemplate.queryForList("select id, name, plan_id from platform_tenant where status <> 'SUSPENDED'")) {
                Long planId = t.get("plan_id") == null ? null : Long.valueOf(String.valueOf(t.get("plan_id")));
                if (planId == null) {
                    continue;
                }
                Map<String, Object> plan = jdbcTemplate.queryForMap("select name, price_month from platform_plan where id = ?", planId);
                boolean paid = m > 0 || index % 3 != 0;
                index++;
                insert("insert into platform_bill(bill_no, tenant_id, tenant_name, period, plan_name, amount, status, pay_method, paid_at, created_at) values(?,?,?,?,?,?,?,?,?,?)",
                        "B" + month.toString().replace("-", "") + String.format("%05d", 1000 + index), t.get("id"), t.get("name"),
                        month.toString(), plan.get("name"), plan.get("price_month"), paid ? "PAID" : "UNPAID",
                        paid ? "对公转账" : null, paid ? month.atDay(5).atTime(10, 0) : null, month.atDay(1).atTime(9, 0));
            }
        }
    }

    private void seedAnnouncements() {
        announcement("平台 12 月版本更新公告", "本次更新优化了称重照片留证、批次成本核算与提现审核体验，详情见更新说明。", 1);
        announcement("关于电子秤强制检定的提醒", "请各回收企业于 12 月 31 日前完成在用电子秤检定并上传证书，逾期将影响称重记录合规性。", 0);
        announcement("年末再生资源价格波动提示", "近期废纸与废金属价格波动较大，建议合理设置锁价时长并及时更新价格表。", 0);
    }

    private void announcement(String title, String content, int pinned) {
        jdbcTemplate.update("insert into platform_announcement(title, content, target_type, pinned, status, publish_at, created_at) values(?,?,?,?,?,?,?)",
                title, content, "ALL", pinned, "PUBLISHED", LocalDateTime.now().minusDays(pinned == 1 ? 1 : 5),
                LocalDateTime.now().minusDays(5));
    }

    private void seedAudits() {
        platformAudit("admin", "租户管理", "开通租户", "开通 绿循再生资源有限公司，套餐：专业版");
        platformAudit("admin", "套餐管理", "编辑套餐", "调整专业版短信额度为 20000");
        platformAudit("finance", "账单与收款", "登记收款", "绿循再生资源有限公司 11 月账单已收款");
        platformAudit("operator", "平台公告", "发布公告", "发布《平台 12 月版本更新公告》");
    }

    private void platformAudit(String operator, String module, String action, String detail) {
        jdbcTemplate.update("insert into platform_audit(operator, module, action, detail, ip, created_at) values(?,?,?,?,?,?)",
                operator, module, action, detail, "127.0.0.1", LocalDateTime.now().minusHours(random.nextInt(48)));
    }

    private Long insert(String sql, Object... args) {
        KeyHolder kh = new GeneratedKeyHolder();
        jdbcTemplate.update(con -> {
            PreparedStatement ps = con.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS);
            for (int i = 0; i < args.length; i++) {
                ps.setObject(i + 1, args[i]);
            }
            return ps;
        }, kh);
        return kh.getKey().longValue();
    }
}
