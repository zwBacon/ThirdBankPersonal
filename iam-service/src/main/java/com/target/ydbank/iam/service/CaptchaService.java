package com.target.ydbank.iam.service;

import com.target.ydbank.iam.config.IamProperties;
import com.target.ydbank.iam.core.BizException;
import com.target.ydbank.iam.core.ErrorCode;
import com.target.ydbank.iam.dto.CaptchaVO;
import com.target.ydbank.iam.support.IamCacheKeys;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

import javax.imageio.ImageIO;
import java.awt.Color;
import java.awt.Font;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.geom.AffineTransform;
import java.awt.image.BufferedImage;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.security.SecureRandom;
import java.util.Base64;
import java.util.UUID;

/**
 * 图形验证码：4 位字母数字，存 Redis，5 分钟过期，校验后立即删除。
 * <p>
 * 依据《安全与认证》7.1：登录前先校验验证码；超级管理员由登录流程判断后免除。
 */
@Service
public class CaptchaService {

    /** 易混淆字符（0/O、1/I）不参与生成 */
    private static final String CHARACTERS = "ABCDEFGHJKLMNPQRSTUVWXYZ23456789";

    private static final SecureRandom RANDOM = new SecureRandom();

    private final StringRedisTemplate redisTemplate;

    private final IamProperties iamProperties;

    public CaptchaService(StringRedisTemplate redisTemplate, IamProperties iamProperties) {
        this.redisTemplate = redisTemplate;
        this.iamProperties = iamProperties;
    }

    /**
     * 生成验证码并写入 Redis。
     */
    public CaptchaVO generate() {
        IamProperties.Captcha captcha = iamProperties.getCaptcha();
        StringBuilder code = new StringBuilder(captcha.getLength());
        for (int i = 0; i < captcha.getLength(); i++) {
            code.append(CHARACTERS.charAt(RANDOM.nextInt(CHARACTERS.length())));
        }
        String captchaKey = UUID.randomUUID().toString().replace("-", "");
        redisTemplate.opsForValue()
                .set(IamCacheKeys.CAPTCHA_PREFIX + captchaKey, code.toString(), captcha.getTtl());
        return new CaptchaVO(captchaKey, render(code.toString(), captcha), captcha.getTtl().toSeconds());
    }

    /**
     * 校验验证码：比对后立即删除，无论成功与否都不允许重复使用。
     *
     * @throws BizException 验证码缺失、过期或不匹配
     */
    public void validate(String captchaKey, String captchaCode) {
        if (!StringUtils.hasText(captchaKey) || !StringUtils.hasText(captchaCode)) {
            throw new BizException(ErrorCode.CAPTCHA_INVALID);
        }
        String expected = redisTemplate.opsForValue()
                .getAndDelete(IamCacheKeys.CAPTCHA_PREFIX + captchaKey.trim());
        if (expected == null || !expected.equalsIgnoreCase(captchaCode.trim())) {
            throw new BizException(ErrorCode.CAPTCHA_INVALID);
        }
    }

    private String render(String code, IamProperties.Captcha captcha) {
        int width = captcha.getWidth();
        int height = captcha.getHeight();
        BufferedImage image = new BufferedImage(width, height, BufferedImage.TYPE_INT_RGB);
        Graphics2D graphics = image.createGraphics();
        try {
            graphics.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            graphics.setColor(new Color(245, 247, 250));
            graphics.fillRect(0, 0, width, height);

            for (int i = 0; i < 8; i++) {
                graphics.setColor(randomColor(160, 220));
                graphics.drawLine(RANDOM.nextInt(width), RANDOM.nextInt(height),
                        RANDOM.nextInt(width), RANDOM.nextInt(height));
            }

            graphics.setFont(new Font(Font.SANS_SERIF, Font.BOLD, Math.max(18, height - 12)));
            int charWidth = width / code.length();
            for (int i = 0; i < code.length(); i++) {
                AffineTransform original = graphics.getTransform();
                int x = i * charWidth + Math.max(2, charWidth / 8);
                int y = (int) (height * 0.75) + (RANDOM.nextInt(7) - 3);
                graphics.rotate((RANDOM.nextDouble() - 0.5) * 0.5, x, y);
                graphics.setColor(randomColor(20, 140));
                graphics.drawString(String.valueOf(code.charAt(i)), x, y);
                graphics.setTransform(original);
            }
        } finally {
            graphics.dispose();
        }
        try (ByteArrayOutputStream output = new ByteArrayOutputStream()) {
            ImageIO.write(image, "png", output);
            return "data:image/png;base64," + Base64.getEncoder().encodeToString(output.toByteArray());
        } catch (IOException ex) {
            throw new BizException(ErrorCode.SYSTEM_ERROR, ex);
        }
    }

    private static Color randomColor(int min, int max) {
        int bound = max - min;
        return new Color(min + RANDOM.nextInt(bound), min + RANDOM.nextInt(bound), min + RANDOM.nextInt(bound));
    }
}
