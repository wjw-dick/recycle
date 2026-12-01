package com.cycle.system;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.cycle.base.entity.SysConfig;
import com.cycle.base.entity.SysUser;
import com.cycle.base.mapper.SysConfigMapper;
import com.cycle.base.mapper.SysUserMapper;
import com.cycle.common.AuthContext;
import com.cycle.common.BizException;
import com.cycle.common.PageResult;
import com.cycle.trade.entity.AuditLog;
import com.cycle.trade.mapper.AuditLogMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Service
@RequiredArgsConstructor
public class SystemService {
    private final SysConfigMapper configMapper;
    private final SysUserMapper sysUserMapper;
    private final AuditLogMapper auditLogMapper;
    private final JdbcTemplate jdbcTemplate;
    private final BCryptPasswordEncoder passwordEncoder;

    public List<SysConfig> configs() {
        return configMapper.selectList(new LambdaQueryWrapper<SysConfig>().orderByAsc(SysConfig::getGroupName)
                .orderByAsc(SysConfig::getId));
    }

    public void saveConfigs(Map<String, String> values) {
        for (Map.Entry<String, String> e : values.entrySet()) {
            SysConfig config = configMapper.selectOne(new LambdaQueryWrapper<SysConfig>()
                    .eq(SysConfig::getConfigKey, e.getKey()));
            if (config == null) {
                config = new SysConfig();
                config.setConfigKey(e.getKey());
                config.setConfigValue(e.getValue());
                config.setGroupName("基础设置");
                configMapper.insert(config);
            } else {
                config.setConfigValue(e.getValue());
                configMapper.updateById(config);
            }
        }
    }

    public PageResult<Map<String, Object>> users(long page, long size) {
        Page<SysUser> p = sysUserMapper.selectPage(Page.of(page, size),
                new LambdaQueryWrapper<SysUser>().orderByAsc(SysUser::getId));
        List<Map<String, Object>> records = p.getRecords().stream().map(u -> {
            Map<String, Object> m = new HashMap<>();
            m.put("id", u.getId());
            m.put("username", u.getUsername());
            m.put("nickname", u.getNickname());
            m.put("roleCode", u.getRoleCode());
            m.put("stationId", u.getStationId());
            m.put("status", u.getStatus());
            m.put("lastLoginAt", u.getLastLoginAt());
            m.put("createdAt", u.getCreatedAt());
            return m;
        }).toList();
        return PageResult.of(records, p.getTotal(), page, size);
    }

    public Long createUser(String username, String password, String nickname, String roleCode, Long stationId) {
        if (!StringUtils.hasText(username) || !StringUtils.hasText(password)) {
            throw new BizException(6001, "账号与密码不能为空");
        }
        Long count = jdbcTemplate.queryForObject(
                "select count(*) from t_sys_user where tenant_id = ? and username = ?",
                Long.class, AuthContext.tenantId(), username);
        if (count != null && count > 0) {
            throw new BizException(6002, "账号已存在");
        }
        SysUser u = new SysUser();
        u.setUsername(username);
        u.setPassword(passwordEncoder.encode(password));
        u.setNickname(nickname);
        u.setRoleCode(StringUtils.hasText(roleCode) ? roleCode : "TENANT_ADMIN");
        u.setStationId(stationId);
        u.setStatus(1);
        sysUserMapper.insert(u);
        return u.getId();
    }

    public void updateUserStatus(Long id, Integer status) {
        SysUser u = sysUserMapper.selectById(id);
        if (u == null) {
            throw new BizException(6003, "账号不存在");
        }
        u.setStatus(status);
        sysUserMapper.updateById(u);
    }

    public PageResult<AuditLog> audits(long page, long size) {
        Page<AuditLog> p = auditLogMapper.selectPage(Page.of(page, size),
                new LambdaQueryWrapper<AuditLog>().orderByDesc(AuditLog::getCreatedAt));
        return PageResult.of(p.getRecords(), p.getTotal(), page, size);
    }

    public Map<String, Object> tenantInfo() {
        Long tenantId = AuthContext.tenantId();
        return jdbcTemplate.queryForMap(
                "select t.id, t.tenant_code, t.name, t.status, t.expire_at, p.name plan_name, " +
                        "t.seat_limit, t.store_limit, t.storage_gb, t.sms_quota, t.api_quota, " +
                        "t.used_seat, t.used_store, t.used_storage, t.used_sms, t.used_api " +
                        "from platform_tenant t left join platform_plan p on p.id = t.plan_id where t.id = ?", tenantId);
    }

    public void updateTenantProfile(String name, String contact, String phone) {
        jdbcTemplate.update("update platform_tenant set name = ?, contact = ?, phone = ? where id = ?",
                name, contact, phone, AuthContext.tenantId());
    }

    public void resetPassword(Long userId, String newPassword) {
        SysUser u = sysUserMapper.selectById(userId);
        if (u == null) {
            throw new BizException(6003, "账号不存在");
        }
        u.setPassword(passwordEncoder.encode(newPassword));
        sysUserMapper.updateById(u);
    }

    public Map<String, Object> publicTenant(String tenantCode) {
        Map<String, Object> tenant = jdbcTemplate.queryForMap(
                "select id, name, industry, status from platform_tenant where tenant_code = ?", tenantCode);
        Long tenantId = Long.valueOf(String.valueOf(tenant.get("id")));
        List<Map<String, Object>> prices = jdbcTemplate.queryForList(
                "select c.name category, c.unit, p.price, p.effective_at from t_price p " +
                        "join t_category c on c.id = p.category_id and c.tenant_id = p.tenant_id " +
                        "where p.tenant_id = ? and p.station_id = 0 and c.status = 1 order by c.sort", tenantId);
        Map<String, Object> m = new HashMap<>();
        m.put("tenant", tenant);
        m.put("prices", prices);
        m.put("updatedAt", prices.isEmpty() ? null : prices.get(0).get("effective_at"));
        return m;
    }
}
