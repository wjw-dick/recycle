package com.cycle.platform.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.cycle.common.BizException;
import com.cycle.common.PageResult;
import com.cycle.platform.dto.PlatformDtos;
import com.cycle.platform.entity.PlatformAnnouncement;
import com.cycle.platform.entity.PlatformBill;
import com.cycle.platform.entity.PlatformPlan;
import com.cycle.platform.entity.PlatformTenant;
import com.cycle.platform.mapper.PlatformAnnouncementMapper;
import com.cycle.platform.mapper.PlatformBillMapper;
import com.cycle.platform.mapper.PlatformPlanMapper;
import com.cycle.platform.mapper.PlatformTenantMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.YearMonth;
import java.time.format.DateTimeFormatter;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ThreadLocalRandom;

@Service
@RequiredArgsConstructor
public class PlatformService {
    private final PlatformTenantMapper tenantMapper;
    private final PlatformPlanMapper planMapper;
    private final PlatformBillMapper billMapper;
    private final PlatformAnnouncementMapper announcementMapper;
    private final TenantInitializer tenantInitializer;
    private final JdbcTemplate jdbcTemplate;
    private final BCryptPasswordEncoder passwordEncoder;

    public Map<String, Object> dashboard() {
        Map<String, Object> result = new LinkedHashMap<>();
        Integer total = jdbcTemplate.queryForObject("select count(*) from platform_tenant", Integer.class);
        Integer active = jdbcTemplate.queryForObject("select count(*) from platform_tenant where status = 'ACTIVE'", Integer.class);
        Integer monthNew = jdbcTemplate.queryForObject(
                "select count(*) from platform_tenant where created_at >= ?", Integer.class,
                LocalDate.now().withDayOfMonth(1).atStartOfDay());
        Integer arrears = jdbcTemplate.queryForObject("select count(*) from platform_tenant where status = 'ARREARS'", Integer.class);
        String period = YearMonth.now().toString();
        BigDecimal monthRevenue = jdbcTemplate.queryForObject(
                "select coalesce(sum(amount),0) from platform_bill where status = 'PAID' and period = ?",
                BigDecimal.class, period);
        result.put("tenantTotal", total);
        result.put("activeTenants", active);
        result.put("monthNew", monthNew);
        result.put("arrears", arrears);
        result.put("monthRevenue", monthRevenue);
        result.put("expiring", jdbcTemplate.queryForList(
                "select id, name, tenant_code, status, expire_at, datediff(expire_at, now()) as days_left " +
                        "from platform_tenant where status in ('ACTIVE','TRIAL') and expire_at between now() and date_add(now(), interval 30 day) " +
                        "order by expire_at asc limit 8"));
        result.put("revenueTrend", jdbcTemplate.queryForList(
                "select period, sum(amount) amount from platform_bill where status = 'PAID' " +
                        "and period >= date_format(date_sub(now(), interval 5 month), '%Y-%m') group by period order by period"));
        result.put("planDistribution", jdbcTemplate.queryForList(
                "select p.name, count(t.id) value from platform_plan p left join platform_tenant t on t.plan_id = p.id group by p.id, p.name order by p.id"));
        List<Map<String, Object>> abnormal = new ArrayList<>();
        for (PlatformTenant t : tenantMapper.selectList(null)) {
            double rate = maxUsage(t);
            String status = t.getStatus();
            if ("ARREARS".equals(status) || "SUSPENDED".equals(status) || rate >= 90) {
                Map<String, Object> item = new HashMap<>();
                item.put("id", t.getId());
                item.put("name", t.getName());
                item.put("status", status);
                item.put("usageRate", Math.round(rate));
                item.put("reason", "ARREARS".equals(status) ? "账单欠费" : rate >= 90 ? "配额超 90%" : "账号停用");
                abnormal.add(item);
            }
        }
        result.put("abnormal", abnormal);
        result.put("recentAudits", jdbcTemplate.queryForList(
                "select operator, module, action, created_at from platform_audit order by id desc limit 6"));
        return result;
    }

    public PageResult<Map<String, Object>> tenantPage(long page, long size, String status, String keyword) {
        LambdaQueryWrapper<PlatformTenant> q = new LambdaQueryWrapper<>();
        if (StringUtils.hasText(status)) {
            q.eq(PlatformTenant::getStatus, status);
        }
        if (StringUtils.hasText(keyword)) {
            q.and(w -> w.like(PlatformTenant::getName, keyword).or().like(PlatformTenant::getTenantCode, keyword)
                    .or().like(PlatformTenant::getContact, keyword));
        }
        q.orderByDesc(PlatformTenant::getCreatedAt);
        Page<PlatformTenant> p = tenantMapper.selectPage(Page.of(page, size), q);
        Map<Long, String> plans = planNames();
        List<Map<String, Object>> records = p.getRecords().stream().map(t -> {
            Map<String, Object> m = new HashMap<>();
            m.put("id", t.getId());
            m.put("tenantCode", t.getTenantCode());
            m.put("name", t.getName());
            m.put("industry", t.getIndustry());
            m.put("contact", t.getContact());
            m.put("phone", t.getPhone());
            m.put("planId", t.getPlanId());
            m.put("planName", plans.getOrDefault(t.getPlanId(), "-"));
            m.put("status", t.getStatus());
            m.put("expireAt", t.getExpireAt());
            m.put("usageRate", Math.round(maxUsage(t)));
            m.put("createdAt", t.getCreatedAt());
            return m;
        }).toList();
        return PageResult.of(records, p.getTotal(), page, size);
    }

    public Map<String, Object> tenantDetail(Long id) {
        PlatformTenant t = tenantMapper.selectById(id);
        if (t == null) {
            throw new BizException(2001, "租户不存在");
        }
        Map<String, Object> m = new HashMap<>();
        m.put("tenant", t);
        m.put("plan", t.getPlanId() == null ? null : planMapper.selectById(t.getPlanId()));
        m.put("bills", jdbcTemplate.queryForList(
                "select bill_no, period, amount, status, paid_at from platform_bill where tenant_id = ? order by id desc limit 12", id));
        m.put("quota", quotaMap(t));
        m.put("audit", jdbcTemplate.queryForList(
                "select operator, module, action, created_at from platform_audit order by id desc limit 8"));
        return m;
    }

    @Transactional
    public Long createTenant(PlatformDtos.TenantCreateReq req) {
        PlatformPlan plan = planMapper.selectById(req.getPlanId());
        if (plan == null || plan.getStatus() == null || plan.getStatus() != 1) {
            throw new BizException(2002, "套餐不存在或已停售");
        }
        String code = nextTenantCode();
        PlatformTenant t = new PlatformTenant();
        t.setTenantCode(code);
        t.setName(req.getName());
        t.setIndustry(req.getIndustry());
        t.setContact(req.getContact());
        t.setPhone(req.getPhone());
        t.setPlanId(plan.getId());
        t.setStatus("TRIAL");
        int trialDays = req.getTrialDays() == null ? (plan.getTrialDays() == null ? 14 : plan.getTrialDays()) : req.getTrialDays();
        t.setExpireAt(LocalDateTime.now().plusDays(trialDays));
        t.setSeatLimit(plan.getSeatLimit());
        t.setStoreLimit(plan.getStoreLimit());
        t.setStorageGb(plan.getStorageGb());
        t.setSmsQuota(plan.getSmsQuota());
        t.setApiQuota(plan.getApiQuota());
        t.setUsedSeat(1);
        t.setUsedStore(0);
        t.setUsedStorage(0);
        t.setUsedSms(0);
        t.setUsedApi(0);
        t.setAdminUsername(req.getAdminUsername());
        t.setCreatedAt(LocalDateTime.now());
        tenantMapper.insert(t);

        String username = StringUtils.hasText(req.getAdminUsername()) ? req.getAdminUsername() : "admin";
        String password = StringUtils.hasText(req.getAdminPassword()) ? req.getAdminPassword() : "Admin@123";
        jdbcTemplate.update(
                "insert into t_sys_user(tenant_id, username, password, nickname, role_code, status, created_at) values(?,?,?,?,?,1,now())",
                t.getId(), username, passwordEncoder.encode(password), req.getName() + " 管理员", "TENANT_ADMIN");
        tenantInitializer.init(t.getId());
        jdbcTemplate.update("update platform_tenant set admin_username = ? where id = ?", username, t.getId());
        return t.getId();
    }

    public void updateStatus(Long id, String status, String reason) {
        PlatformTenant t = tenantMapper.selectById(id);
        if (t == null) {
            throw new BizException(2001, "租户不存在");
        }
        if (!List.of("TRIAL", "ACTIVE", "ARREARS", "SUSPENDED", "EXPIRED").contains(status)) {
            throw new BizException(2003, "非法状态");
        }
        t.setStatus(status);
        tenantMapper.updateById(t);
        jdbcTemplate.update("insert into platform_audit(operator, module, action, detail, ip, created_at) values(?,?,?,?,?,now())",
                "system", "租户管理", "变更状态", "租户 " + t.getName() + " -> " + status + (reason == null ? "" : "，原因：" + reason), "127.0.0.1");
    }

    public void renew(Long id, int months) {
        PlatformTenant t = tenantMapper.selectById(id);
        if (t == null) {
            throw new BizException(2001, "租户不存在");
        }
        LocalDateTime base = t.getExpireAt() == null || t.getExpireAt().isBefore(LocalDateTime.now())
                ? LocalDateTime.now() : t.getExpireAt();
        t.setExpireAt(base.plusMonths(months));
        t.setStatus("ACTIVE");
        tenantMapper.updateById(t);
    }

    public void resetPassword(Long id, String newPassword) {
        PlatformTenant t = tenantMapper.selectById(id);
        if (t == null) {
            throw new BizException(2001, "租户不存在");
        }
        jdbcTemplate.update("update t_sys_user set password = ? where tenant_id = ? and role_code = 'TENANT_ADMIN'",
                passwordEncoder.encode(newPassword), id);
    }

    public List<PlatformPlan> plans() {
        return planMapper.selectList(new LambdaQueryWrapper<PlatformPlan>().orderByAsc(PlatformPlan::getId));
    }

    public Long savePlan(PlatformPlan plan) {
        if (plan.getId() == null) {
            plan.setCreatedAt(LocalDateTime.now());
            plan.setStatus(plan.getStatus() == null ? 1 : plan.getStatus());
            planMapper.insert(plan);
        } else {
            planMapper.updateById(plan);
        }
        return plan.getId();
    }

    public void deletePlan(Long id) {
        Long used = jdbcTemplate.queryForObject("select count(*) from platform_tenant where plan_id = ?", Long.class, id);
        if (used != null && used > 0) {
            throw new BizException(2004, "该套餐已被租户使用，只能停售不可删除");
        }
        planMapper.deleteById(id);
    }

    public PageResult<Map<String, Object>> billPage(long page, long size, String status, String keyword) {
        LambdaQueryWrapper<PlatformBill> q = new LambdaQueryWrapper<>();
        if (StringUtils.hasText(status)) {
            q.eq(PlatformBill::getStatus, status);
        }
        if (StringUtils.hasText(keyword)) {
            q.and(w -> w.like(PlatformBill::getTenantName, keyword).or().like(PlatformBill::getBillNo, keyword));
        }
        q.orderByDesc(PlatformBill::getCreatedAt);
        Page<PlatformBill> p = billMapper.selectPage(Page.of(page, size), q);
        return PageResult.of(p.getRecords().stream().map(b -> {
            Map<String, Object> m = new HashMap<>();
            m.put("id", b.getId());
            m.put("billNo", b.getBillNo());
            m.put("tenantId", b.getTenantId());
            m.put("tenantName", b.getTenantName());
            m.put("period", b.getPeriod());
            m.put("planName", b.getPlanName());
            m.put("amount", b.getAmount());
            m.put("status", b.getStatus());
            m.put("payMethod", b.getPayMethod());
            m.put("paidAt", b.getPaidAt());
            m.put("createdAt", b.getCreatedAt());
            return m;
        }).toList(), p.getTotal(), page, size);
    }

    @Transactional
    public int generateBills(String period) {
        String p = StringUtils.hasText(period) ? period : YearMonth.now().toString();
        if (!p.matches("\\d{4}-\\d{2}")) {
            throw new BizException(2005, "账期格式应为 yyyy-MM");
        }
        List<PlatformTenant> tenants = tenantMapper.selectList(
                new LambdaQueryWrapper<PlatformTenant>().in(PlatformTenant::getStatus, "ACTIVE", "TRIAL", "ARREARS"));
        Map<Long, PlatformPlan> plans = new HashMap<>();
        for (PlatformPlan plan : planMapper.selectList(null)) {
            plans.put(plan.getId(), plan);
        }
        int created = 0;
        for (PlatformTenant t : tenants) {
            Long exist = jdbcTemplate.queryForObject(
                    "select count(*) from platform_bill where tenant_id = ? and period = ?", Long.class, t.getId(), p);
            if (exist != null && exist > 0) {
                continue;
            }
            PlatformPlan plan = plans.get(t.getPlanId());
            if (plan == null) {
                continue;
            }
            PlatformBill b = new PlatformBill();
            b.setBillNo("B" + p.replace("-", "") + String.format("%05d", ThreadLocalRandom.current().nextInt(10000)));
            b.setTenantId(t.getId());
            b.setTenantName(t.getName());
            b.setPeriod(p);
            b.setPlanName(plan.getName());
            b.setAmount(plan.getPriceMonth());
            b.setStatus("UNPAID");
            b.setCreatedAt(LocalDateTime.now());
            billMapper.insert(b);
            created++;
        }
        return created;
    }

    public void payBill(Long id, String payMethod) {
        PlatformBill b = billMapper.selectById(id);
        if (b == null) {
            throw new BizException(2006, "账单不存在");
        }
        if (!"UNPAID".equals(b.getStatus())) {
            throw new BizException(2007, "仅未支付账单可登记收款");
        }
        b.setStatus("PAID");
        b.setPayMethod(payMethod);
        b.setPaidAt(LocalDateTime.now());
        billMapper.updateById(b);
    }

    public void voidBill(Long id) {
        PlatformBill b = billMapper.selectById(id);
        if (b == null) {
            throw new BizException(2006, "账单不存在");
        }
        if ("PAID".equals(b.getStatus())) {
            throw new BizException(2008, "已收款账单不可作废");
        }
        b.setStatus("VOID");
        billMapper.updateById(b);
    }

    public List<Map<String, Object>> quotas() {
        List<PlatformTenant> tenants = tenantMapper.selectList(null);
        List<Map<String, Object>> list = new ArrayList<>();
        for (PlatformTenant t : tenants) {
            Map<String, Object> m = new HashMap<>();
            m.put("id", t.getId());
            m.put("name", t.getName());
            m.put("status", t.getStatus());
            m.putAll(quotaMap(t));
            list.add(m);
        }
        list.sort((a, b) -> Double.compare(((Number) b.get("maxRate")).doubleValue(), ((Number) a.get("maxRate")).doubleValue()));
        return list;
    }

    public PageResult<PlatformAnnouncement> announcementPage(long page, long size) {
        Page<PlatformAnnouncement> p = announcementMapper.selectPage(Page.of(page, size),
                new LambdaQueryWrapper<PlatformAnnouncement>().orderByDesc(PlatformAnnouncement::getPinned)
                        .orderByDesc(PlatformAnnouncement::getCreatedAt));
        return PageResult.of(p.getRecords(), p.getTotal(), page, size);
    }

    public Long saveAnnouncement(PlatformAnnouncement a) {
        if (a.getPinned() == null) {
            a.setPinned(0);
        }
        if (!StringUtils.hasText(a.getStatus())) {
            a.setStatus("PUBLISHED");
        }
        if (a.getPublishAt() == null) {
            a.setPublishAt(LocalDateTime.now());
        }
        if (a.getId() == null) {
            a.setCreatedAt(LocalDateTime.now());
            announcementMapper.insert(a);
        } else {
            announcementMapper.updateById(a);
        }
        return a.getId();
    }

    public void deleteAnnouncement(Long id) {
        announcementMapper.deleteById(id);
    }

    public PageResult<Map<String, Object>> audits(long page, long size, String keyword) {
        long offset = Math.max(0, page - 1) * size;
        String kw = StringUtils.hasText(keyword) ? "%" + keyword + "%" : null;
        List<Map<String, Object>> rows;
        Long total;
        if (kw == null) {
            rows = jdbcTemplate.queryForList(
                    "select * from platform_audit order by id desc limit ? offset ?", size, offset);
            total = jdbcTemplate.queryForObject("select count(*) from platform_audit", Long.class);
        } else {
            rows = jdbcTemplate.queryForList(
                    "select * from platform_audit where operator like ? or module like ? or action like ? order by id desc limit ? offset ?",
                    kw, kw, kw, size, offset);
            total = jdbcTemplate.queryForObject(
                    "select count(*) from platform_audit where operator like ? or module like ? or action like ?",
                    Long.class, kw, kw, kw);
        }
        return PageResult.of(rows, total == null ? 0 : total, page, size);
    }

    private Map<Long, String> planNames() {
        Map<Long, String> map = new HashMap<>();
        planMapper.selectList(null).forEach(p -> map.put(p.getId(), p.getName()));
        return map;
    }

    private String nextTenantCode() {
        for (int i = 0; i < 20; i++) {
            String code = "LX" + LocalDate.now().format(DateTimeFormatter.ofPattern("yyyyMM")) + String.format("%04d", ThreadLocalRandom.current().nextInt(10000));
            Long exist = jdbcTemplate.queryForObject("select count(*) from platform_tenant where tenant_code = ?", Long.class, code);
            if (exist == null || exist == 0) {
                return code;
            }
        }
        throw new BizException("企业编码生成失败，请重试");
    }

    private double maxUsage(PlatformTenant t) {
        return Math.max(Math.max(rate(t.getUsedSeat(), t.getSeatLimit()), rate(t.getUsedStore(), t.getStoreLimit())),
                Math.max(rate(t.getUsedStorage(), t.getStorageGb()), Math.max(rate(t.getUsedSms(), t.getSmsQuota()), rate(t.getUsedApi(), t.getApiQuota()))));
    }

    private double rate(Integer used, Integer limit) {
        if (limit == null || limit <= 0) {
            return 0;
        }
        return used == null ? 0 : used * 100.0 / limit;
    }

    private Map<String, Object> quotaMap(PlatformTenant t) {
        Map<String, Object> m = new HashMap<>();
        m.put("seat", Map.of("used", nvl(t.getUsedSeat()), "limit", nvl(t.getSeatLimit())));
        m.put("store", Map.of("used", nvl(t.getUsedStore()), "limit", nvl(t.getStoreLimit())));
        m.put("storage", Map.of("used", nvl(t.getUsedStorage()), "limit", nvl(t.getStorageGb())));
        m.put("sms", Map.of("used", nvl(t.getUsedSms()), "limit", nvl(t.getSmsQuota())));
        m.put("api", Map.of("used", nvl(t.getUsedApi()), "limit", nvl(t.getApiQuota())));
        m.put("maxRate", Math.round(maxUsage(t)));
        return m;
    }

    private int nvl(Integer v) {
        return v == null ? 0 : v;
    }
}
