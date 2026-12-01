package com.cycle.common;

import io.jsonwebtoken.Claims;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.SignatureAlgorithm;
import io.jsonwebtoken.security.Keys;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import javax.crypto.SecretKey;
import java.nio.charset.StandardCharsets;
import java.util.Date;

@Component
public class JwtUtil {
    private final SecretKey key;
    private final long expireMillis;

    public JwtUtil(@Value("${cycle.jwt.secret}") String secret,
                   @Value("${cycle.jwt.expire-hours:12}") long expireHours) {
        this.key = Keys.hmacShaKeyFor(secret.getBytes(StandardCharsets.UTF_8));
        this.expireMillis = expireHours * 3600_000L;
    }

    public String create(LoginUser user) {
        Date now = new Date();
        return Jwts.builder()
                .setSubject(String.valueOf(user.getUserId()))
                .claim("username", user.getUsername())
                .claim("displayName", user.getDisplayName())
                .claim("userType", user.getUserType())
                .claim("tenantId", user.getTenantId())
                .claim("tenantName", user.getTenantName())
                .claim("role", user.getRole())
                .setIssuedAt(now)
                .setExpiration(new Date(now.getTime() + expireMillis))
                .signWith(key, SignatureAlgorithm.HS256)
                .compact();
    }

    public LoginUser parse(String token) {
        Claims c = Jwts.parserBuilder().setSigningKey(key).build().parseClaimsJws(token).getBody();
        LoginUser user = new LoginUser();
        user.setUserId(Long.valueOf(c.getSubject()));
        user.setUsername(c.get("username", String.class));
        user.setDisplayName(c.get("displayName", String.class));
        user.setUserType(c.get("userType", String.class));
        Object tid = c.get("tenantId");
        user.setTenantId(tid == null ? null : Long.valueOf(String.valueOf(tid)));
        user.setTenantName(c.get("tenantName", String.class));
        user.setRole(c.get("role", String.class));
        return user;
    }
}
