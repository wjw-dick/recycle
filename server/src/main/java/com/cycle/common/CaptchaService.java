package com.cycle.common;

import lombok.RequiredArgsConstructor;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Service;

import javax.imageio.ImageIO;
import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Font;
import java.awt.Graphics2D;
import java.awt.image.BufferedImage;
import java.io.ByteArrayOutputStream;
import java.time.Duration;
import java.util.Base64;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ThreadLocalRandom;

@Service
@RequiredArgsConstructor
public class CaptchaService {
    private static final String CHARS = "23456789ABCDEFGHJKMNPQRSTUVWXYZ";
    private final StringRedisTemplate redisTemplate;
    private final Map<String, String> fallback = new ConcurrentHashMap<>();

    public Map<String, String> generate() {
        String code = randomCode();
        String key = UUID.randomUUID().toString().replace("-", "");
        try {
            redisTemplate.opsForValue().set("cycle:captcha:" + key, code, Duration.ofMinutes(5));
        } catch (Exception e) {
            fallback.put(key, code);
        }
        return Map.of("key", key, "image", draw(code));
    }

    public boolean verify(String key, String code) {
        if (key == null || code == null) {
            return false;
        }
        String expect = null;
        try {
            expect = redisTemplate.opsForValue().get("cycle:captcha:" + key);
            redisTemplate.delete("cycle:captcha:" + key);
        } catch (Exception ignored) {
            expect = fallback.remove(key);
        }
        return expect != null && expect.equalsIgnoreCase(code.trim());
    }

    private String randomCode() {
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < 4; i++) {
            sb.append(CHARS.charAt(ThreadLocalRandom.current().nextInt(CHARS.length())));
        }
        return sb.toString();
    }

    private String draw(String code) {
        int width = 120, height = 40;
        BufferedImage image = new BufferedImage(width, height, BufferedImage.TYPE_INT_RGB);
        Graphics2D g = image.createGraphics();
        g.setColor(new Color(246, 250, 247));
        g.fillRect(0, 0, width, height);
        ThreadLocalRandom random = ThreadLocalRandom.current();
        for (int i = 0; i < 5; i++) {
            g.setColor(new Color(random.nextInt(120, 200), random.nextInt(140, 210), random.nextInt(120, 190)));
            g.setStroke(new BasicStroke(1f));
            g.drawLine(random.nextInt(width), random.nextInt(height), random.nextInt(width), random.nextInt(height));
        }
        for (int i = 0; i < 18; i++) {
            g.setColor(new Color(random.nextInt(120, 200), random.nextInt(150, 220), random.nextInt(120, 200)));
            g.fillOval(random.nextInt(width), random.nextInt(height), 2, 2);
        }
        for (int i = 0; i < code.length(); i++) {
            g.setColor(new Color(random.nextInt(10, 70), random.nextInt(80, 130), random.nextInt(50, 110)));
            g.setFont(new Font("Arial", Font.BOLD, 25 + random.nextInt(4)));
            double angle = (random.nextDouble() - 0.5) * 0.5;
            g.rotate(angle, 22 + i * 25, 27);
            g.drawString(String.valueOf(code.charAt(i)), 12 + i * 25, 30);
            g.rotate(-angle, 22 + i * 25, 27);
        }
        g.dispose();
        try (ByteArrayOutputStream out = new ByteArrayOutputStream()) {
            ImageIO.write(image, "png", out);
            return "data:image/png;base64," + Base64.getEncoder().encodeToString(out.toByteArray());
        } catch (Exception e) {
            throw new BizException("验证码生成失败");
        }
    }
}
