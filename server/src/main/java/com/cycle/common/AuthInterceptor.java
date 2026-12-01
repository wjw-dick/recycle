package com.cycle.common;

import io.jsonwebtoken.JwtException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Component;
import org.springframework.util.StringUtils;
import org.springframework.web.servlet.HandlerInterceptor;

import java.nio.charset.StandardCharsets;

@Component
@RequiredArgsConstructor
public class AuthInterceptor implements HandlerInterceptor {
    private final JwtUtil jwtUtil;
    private final JdbcTemplate jdbcTemplate;

    @Override
    public boolean preHandle(HttpServletRequest request, HttpServletResponse response, Object handler) throws Exception {
        if ("OPTIONS".equalsIgnoreCase(request.getMethod())) {
            return true;
        }
        String auth = request.getHeader("Authorization");
        if (!StringUtils.hasText(auth) || !auth.startsWith("Bearer ")) {
            write(response, 401, "登录已失效，请重新登录");
            return false;
        }
        LoginUser user;
        try {
            user = jwtUtil.parse(auth.substring(7));
        } catch (JwtException | IllegalArgumentException e) {
            write(response, 401, "登录已失效，请重新登录");
            return false;
        }
        AuthContext.set(user);
        String uri = request.getRequestURI();
        if (uri.startsWith("/api/platform") && !"PLATFORM".equals(user.getUserType())) {
            write(response, 403, "无权访问平台运营端");
            return false;
        }
        if (uri.startsWith("/api/tenant") && !"TENANT".equals(user.getUserType())) {
            write(response, 403, "无权访问租户后台");
            return false;
        }
        if ("TENANT".equals(user.getUserType())) {
            if (user.getTenantId() == null) {
                write(response, 403, "租户上下文缺失");
                return false;
            }
            String status = jdbcTemplate.query("select status from platform_tenant where id = ?",
                    rs -> rs.next() ? rs.getString(1) : null, user.getTenantId());
            if (status == null) {
                write(response, 403, "租户不存在");
                return false;
            }
            if ("SUSPENDED".equals(status) || "EXPIRED".equals(status)) {
                write(response, 403, "账号已停用，请联系服务商");
                return false;
            }
            user.setTenantName(user.getTenantName());
        }
        return true;
    }

    @Override
    public void afterCompletion(HttpServletRequest request, HttpServletResponse response, Object handler, Exception ex) {
        AuthContext.clear();
    }

    private void write(HttpServletResponse response, int httpStatus, String message) throws Exception {
        response.setStatus(httpStatus);
        response.setCharacterEncoding(StandardCharsets.UTF_8.name());
        response.setContentType("application/json;charset=UTF-8");
        response.getWriter().write("{\"code\":" + (httpStatus == 401 ? 1401 : 1403) + ",\"message\":\"" + message + "\",\"data\":null}");
    }
}
