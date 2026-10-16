package com.strayanimal.common;

import com.strayanimal.dto.CaptchaVO;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import javax.imageio.ImageIO;
import java.awt.*;
import java.awt.image.BufferedImage;
import java.io.ByteArrayOutputStream;
import java.util.Base64;
import java.util.UUID;

/**
 * 图形验证码服务（基于 Redis 存储）。
 * <p>
 * 生成 4 位数字+字母组合的验证码图片，存入 Redis 供后续校验。
 * 验证码有效期 2 分钟，校验通过后立即删除（防重放）。
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class CaptchaService {

    private static final java.security.SecureRandom SECURE_RANDOM = new java.security.SecureRandom();

    private final RedisService redisService;

    /** 验证码 Redis 前缀 */
    private static final String CAPTCHA_PREFIX = "captcha:";

    /** 验证码有效期（秒），2 分钟 */
    private static final long CAPTCHA_TTL_SECONDS = 120;

    /** 图片宽度 */
    private static final int WIDTH = 120;

    /** 图片高度 */
    private static final int HEIGHT = 40;

    /** 验证码字符数 */
    private static final int CODE_LENGTH = 4;

    /** 干扰线数量 */
    private static final int LINE_COUNT = 4;

    /** 噪点数量 */
    private static final int DOT_COUNT = 30;

    /** 验证码字符集（数字+大写字母，去除易混淆字符 0/O/1/I） */
    private static final String CODE_CHARS = "23456789ABCDEFGHJKLMNPQRSTUVWXYZ";

    /**
     * 生成图形验证码。
     *
     * @return 验证码 VO，包含 uuid 和图片 Base64
     */
    public CaptchaVO generateCaptcha() {
        String uuid = UUID.randomUUID().toString().replace("-", "");
        String code = generateCode();

        // 存入 Redis
        redisService.set(CAPTCHA_PREFIX + uuid, code.toLowerCase(), CAPTCHA_TTL_SECONDS);

        // 生成图片
        String imageBase64 = generateImageBase64(code);

        return new CaptchaVO(uuid, imageBase64);
    }

    /**
     * 校验图形验证码。
     * 校验通过后立即删除，防止重放。
     *
     * @param uuid 验证码唯一标识
     * @param code 用户输入的验证码
     * @return 校验是否通过
     */
    public boolean verifyCaptcha(String uuid, String code) {
        if (uuid == null || code == null) {
            return false;
        }
        String key = CAPTCHA_PREFIX + uuid;
        String saved = redisService.get(key);
        if (saved == null || !saved.equals(code.toLowerCase())) {
            return false;
        }
        // 校验通过立即删除，防重放
        redisService.delete(key);
        return true;
    }

    /**
     * 生成随机验证码字符串。
     */
    private String generateCode() {
        StringBuilder sb = new StringBuilder(CODE_LENGTH);
        for (int i = 0; i < CODE_LENGTH; i++) {
            int index = (int) (SECURE_RANDOM.nextDouble() * CODE_CHARS.length());
            sb.append(CODE_CHARS.charAt(index));
        }
        return sb.toString();
    }

    /**
     * 生成验证码图片并返回 Base64 编码字符串。
     */
    private String generateImageBase64(String code) {
        BufferedImage image = new BufferedImage(WIDTH, HEIGHT, BufferedImage.TYPE_INT_RGB);
        Graphics2D g2d = image.createGraphics();

        // 抗锯齿
        g2d.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);

        // 背景色
        g2d.setColor(Color.WHITE);
        g2d.fillRect(0, 0, WIDTH, HEIGHT);

        // 边框
        g2d.setColor(Color.LIGHT_GRAY);
        g2d.drawRect(0, 0, WIDTH - 1, HEIGHT - 1);

        // 绘制干扰线
        for (int i = 0; i < LINE_COUNT; i++) {
            g2d.setColor(randomColor(100, 200));
            int x1 = (int) (SECURE_RANDOM.nextDouble() * WIDTH);
            int y1 = (int) (SECURE_RANDOM.nextDouble() * HEIGHT);
            int x2 = (int) (SECURE_RANDOM.nextDouble() * WIDTH);
            int y2 = (int) (SECURE_RANDOM.nextDouble() * HEIGHT);
            g2d.drawLine(x1, y1, x2, y2);
        }

        // 绘制噪点
        for (int i = 0; i < DOT_COUNT; i++) {
            g2d.setColor(randomColor(150, 220));
            int x = (int) (SECURE_RANDOM.nextDouble() * WIDTH);
            int y = (int) (SECURE_RANDOM.nextDouble() * HEIGHT);
            g2d.fillOval(x, y, 2, 2);
        }

        // 绘制验证码字符
        g2d.setFont(new Font("Arial", Font.BOLD, 28));
        int charWidth = WIDTH / CODE_LENGTH;
        for (int i = 0; i < code.length(); i++) {
            g2d.setColor(randomColor(20, 120));
            // 字符随机旋转和位置偏移
            int x = i * charWidth + (int) (SECURE_RANDOM.nextDouble() * 6);
            int y = HEIGHT - 10 + (int) (SECURE_RANDOM.nextDouble() * 6);
            g2d.drawString(String.valueOf(code.charAt(i)), x, y);
        }

        g2d.dispose();

        // 转为 Base64
        try (ByteArrayOutputStream baos = new ByteArrayOutputStream()) {
            ImageIO.write(image, "png", baos);
            byte[] bytes = baos.toByteArray();
            return "data:image/png;base64," + Base64.getEncoder().encodeToString(bytes);
        } catch (Exception e) {
            log.error("生成验证码图片失败", e);
            throw new RuntimeException("生成验证码图片失败", e);
        }
    }

    /**
     * 生成随机颜色。
     */
    private Color randomColor(int min, int max) {
        int r = min + (int) (SECURE_RANDOM.nextDouble() * (max - min));
        int g = min + (int) (SECURE_RANDOM.nextDouble() * (max - min));
        int b = min + (int) (SECURE_RANDOM.nextDouble() * (max - min));
        return new Color(r, g, b);
    }
}
