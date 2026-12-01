package com.cycle.common;

import com.cycle.common.dto.AuthDtos;
import com.cycle.platform.entity.PlatformTenant;
import com.cycle.platform.entity.PlatformUser;
import com.cycle.platform.mapper.PlatformTenantMapper;
import com.cycle.platform.mapper.PlatformUserMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

@Service
@RequiredArgsConstructor
public class AuthService {
    private final CaptchaService captchaService;
    private final PlatformUserMapper platformUserMapper;
    private final PlatformTenantMapper tenantMapper;
    private final JdbcTemplate jdbcTemplate;
    private final JwtUtil jwtUtil;
    private final BCryptPasswordEncoder passwordEncoder;

    private final Map<String, Attempt> attempts = new ConcurrentHashMap<>();

    public AuthDtos.LoginResp login(AuthDtos.LoginReq req) {
        if (!captchaService.verify(req.getCaptchaKey(), req.getCaptchaCode())) {
            throw new BizException(1002, "验证码错误或已过期");
        }
        String key = req.getUserType() + ":" + req.getUsername();
        Attempt attempt = attempts.computeIfAbsent(key, k -> new Attempt());
        if (attempt.lockUntil != null && attempt.lockUntil.isAfter(LocalDateTime.now())) {
            throw new BizException(1003, "连续输入错误次数过多，请 15 分钟后再试");
        }
        LoginUser user;
        if ("PLATFORM".equalsIgnoreCase(req.getUserType())) {
            user = loginPlatform(req, attempt, key);
        } else {
            user = loginTenant(req, attempt, key);
        }
        String token = jwtUtil.create(user);
        Map<String, Object> info = new HashMap<>();
        info.put("userId", user.getUserId());
        info.put("username", user.getUsername());
        info.put("displayName", user.getDisplayName());
        info.put("userType", user.getUserType());
        info.put("tenantId", user.getTenantId());
        info.put("tenantName", user.getTenantName());
        info.put("role", user.getRole());
        AuthDtos.LoginResp resp = new AuthDtos.LoginResp();
        resp.setToken(token);
        resp.setUser(info);
        return resp;
    }

    private LoginUser loginPlatform(AuthDtos.LoginReq req, Attempt attempt, String key) {
        PlatformUser user = platformUserMapper.selectOne(
                new com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper<PlatformUser>()
                        .eq(PlatformUser::getUsername, req.getUsername()));
        if (user == null || !passwordEncoder.matches(req.getPassword(), user.getPassword())) {
            fail(attempt, key, "账号或密码错误");
        }
        if (user.getStatus() == null || user.getStatus() != 1) {
            throw new BizException(1004, "平台账号已停用");
        }
        attempts.remove(key);
        jdbcTemplate.update("update platform_user set last_login_at = now() where id = ?", user.getId());
        return new LoginUser(user.getId(), user.getUsername(), user.getNickname(), "PLATFORM",
                null, "平台运营中心", user.getRole());
    }

    private LoginUser loginTenant(AuthDtos.LoginReq req, Attempt attempt, String key) {
        if (!StringUtils.hasText(req.getTenantCode())) {
            throw new BizException(1005, "请输入企业编码");
        }
        PlatformTenant tenant = tenantMapper.selectOne(
                new com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper<PlatformTenant>()
                        .eq(PlatformTenant::getTenantCode, req.getTenantCode().trim()));
        if (tenant == null) {
            throw new BizException(1006, "企业编码不存在");
        }
        if ("SUSPENDED".equals(tenant.getStatus())) {
            throw new BizException(1007, "账号已停用，请联系服务商");
        }
        if ("EXPIRED".equals(tenant.getStatus())) {
            throw new BizException(1008, "服务已到期，请联系服务商续费");
        }
        Map<String, Object> row = jdbcTemplate.query(
                "select id, username, password, nickname, role_code, status from t_sys_user where tenant_id = ? and username = ?",
                rs -> rs.next() ? Map.of(
                        "id", rs.getLong("id"),
                        "username", rs.getString("username"),
                        "password", rs.getString("password"),
                        "nickname", rs.getString("nickname") == null ? "" : rs.getString("nickname"),
                        "role", rs.getString("role_code"),
                        "status", rs.getInt("status")) : null,
                tenant.getId(), req.getUsername());
        if (row == null || !passwordEncoder.matches(req.getPassword(), String.valueOf(row.get("password")))) {
            fail(attempt, key, "账号或密码错误");
        }
        if (Integer.parseInt(String.valueOf(row.get("status"))) != 1) {
            throw new BizException(1009, "账号已停用");
        }
        attempts.remove(key);
        jdbcTemplate.update("update t_sys_user set last_login_at = now() where id = ?", row.get("id"));
        return new LoginUser(Long.valueOf(String.valueOf(row.get("id"))), req.getUsername(),
                String.valueOf(row.get("nickname")), "TENANT", tenant.getId(), tenant.getName(),
                String.valueOf(row.get("role")));
    }

    private void fail(Attempt attempt, String key, String message) {
        attempt.count++;
        if (attempt.count >= 5) {
            attempt.lockUntil = LocalDateTime.now().plusMinutes(15);
        }
        throw new BizException(1010, message + (attempt.count >= 5 ? "，已锁定 15 分钟" : ""));
    }

    private static class Attempt {
        int count;
        LocalDateTime lockUntil;
    }
}
