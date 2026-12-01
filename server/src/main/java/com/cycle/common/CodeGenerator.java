package com.cycle.common;

import lombok.RequiredArgsConstructor;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Service;

import java.time.Duration;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.concurrent.ThreadLocalRandom;
import java.util.concurrent.atomic.AtomicLong;

@Service
@RequiredArgsConstructor
public class CodeGenerator {
    private static final DateTimeFormatter DAY = DateTimeFormatter.ofPattern("yyyyMMdd");
    private static final DateTimeFormatter MONTH = DateTimeFormatter.ofPattern("yyyyMM");
    private static final AtomicLong FALLBACK = new AtomicLong(System.currentTimeMillis() % 100000);
    private final StringRedisTemplate redisTemplate;

    public String daily(String prefix, Long tenantId) {
        String date = LocalDate.now().format(DAY);
        long seq = next("cycle:seq:" + tenantId + ":" + prefix + ":" + date);
        return prefix + date + String.format("%06d", seq % 1_000_000);
    }

    public String monthly(String prefix, Long tenantId) {
        String month = LocalDate.now().format(MONTH);
        long seq = next("cycle:seq:" + tenantId + ":" + prefix + ":" + month);
        return prefix + month + String.format("%04d", seq % 10_000);
    }

    public String timestamp(String prefix) {
        return prefix + LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyyMMddHHmmss"))
                + ThreadLocalRandom.current().nextInt(100, 999);
    }

    private long next(String key) {
        try {
            Long value = redisTemplate.opsForValue().increment(key);
            redisTemplate.expire(key, Duration.ofDays(3));
            return value == null ? FALLBACK.incrementAndGet() : value;
        } catch (Exception e) {
            return FALLBACK.incrementAndGet();
        }
    }
}
