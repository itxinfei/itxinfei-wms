package com.itxinfei.xfwms.controller;

import com.itxinfei.xfwms.common.base.BaseController;
import com.itxinfei.xfwms.common.base.NotFoundException;
import com.itxinfei.xfwms.common.base.R;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import javax.imageio.ImageIO;
import java.awt.*;
import java.awt.image.BufferedImage;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.time.Duration;
import java.util.Base64;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ThreadLocalRandom;

/**
 * 图形验证码。security.captcha-enabled=false 时按 02 文档要求直接 404。
 */
@RestController
@RequestMapping("/auth")
@Tag(name = "验证码")
public class CaptchaController extends BaseController {

    private static final String CHARS = "23456789ABCDEFGHJKLMNPQRSTUVWXYZ";
    private static final Duration TTL = Duration.ofMinutes(5);

    private final StringRedisTemplate redisTemplate;
    private final boolean enabled;

    public CaptchaController(StringRedisTemplate redisTemplate,
                             @Value("${security.captcha-enabled:false}") boolean enabled) {
        this.redisTemplate = redisTemplate;
        this.enabled = enabled;
    }

    @Operation(summary = "获取图形验证码")
    @GetMapping("/captcha")
    public R<Map<String, String>> captcha() {
        if (!enabled) {
            throw new NotFoundException();
        }
        String code = randomCode(4);
        String key = UUID.randomUUID().toString().replace("-", "");
        redisTemplate.opsForValue().set("captcha:" + key, code, TTL);
        Map<String, String> data = new LinkedHashMap<>();
        data.put("key", key);
        data.put("img", "data:image/png;base64," + render(code));
        return success(data);
    }

    private String randomCode(int length) {
        StringBuilder sb = new StringBuilder(length);
        ThreadLocalRandom random = ThreadLocalRandom.current();
        for (int i = 0; i < length; i++) {
            sb.append(CHARS.charAt(random.nextInt(CHARS.length())));
        }
        return sb.toString();
    }

    private String render(String code) {
        int width = 120;
        int height = 40;
        BufferedImage image = new BufferedImage(width, height, BufferedImage.TYPE_INT_RGB);
        Graphics2D g = image.createGraphics();
        try {
            g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g.setColor(new Color(245, 247, 250));
            g.fillRect(0, 0, width, height);
            ThreadLocalRandom random = ThreadLocalRandom.current();
            for (int i = 0; i < 6; i++) {
                g.setColor(new Color(random.nextInt(120, 200), random.nextInt(120, 200), random.nextInt(120, 200)));
                g.drawLine(random.nextInt(width), random.nextInt(height), random.nextInt(width), random.nextInt(height));
            }
            g.setFont(new Font(Font.SANS_SERIF, Font.BOLD, 26));
            for (int i = 0; i < code.length(); i++) {
                g.setColor(new Color(random.nextInt(20, 110), random.nextInt(20, 110), random.nextInt(20, 110)));
                g.drawString(String.valueOf(code.charAt(i)), 18 + i * 25, 30 + random.nextInt(-5, 6));
            }
            ByteArrayOutputStream out = new ByteArrayOutputStream();
            ImageIO.write(image, "png", out);
            return Base64.getEncoder().encodeToString(out.toByteArray());
        } catch (IOException e) {
            throw new IllegalStateException("验证码生成失败", e);
        } finally {
            g.dispose();
        }
    }
}
