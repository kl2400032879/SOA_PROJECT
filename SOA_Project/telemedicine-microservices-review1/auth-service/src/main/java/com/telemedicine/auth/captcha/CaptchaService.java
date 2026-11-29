package com.telemedicine.auth.captcha;

import com.telemedicine.auth.dto.CaptchaResponse;
import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Font;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.image.BufferedImage;
import java.io.ByteArrayOutputStream;
import java.security.MessageDigest;
import java.security.SecureRandom;
import java.time.Instant;
import java.util.Base64;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import javax.imageio.ImageIO;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

@Service
public class CaptchaService {
    private static final String ALPHABET = "ABCDEFGHJKLMNPQRSTUVWXYZ23456789";
    private static final long TTL_SECONDS = 240;
    private static final int MAX_ATTEMPTS = 5;
    private static final int MAX_CAPTCHAS_PER_MINUTE_PER_IP = 18;
    private final SecureRandom random = new SecureRandom();
    private final Map<String, Challenge> challenges = new ConcurrentHashMap<>();
    private final Map<String, RateWindow> rateWindows = new ConcurrentHashMap<>();

    public CaptchaResponse create(String remoteAddress) {
        Instant now = Instant.now();
        challenges.entrySet().removeIf(entry -> entry.getValue().expiresAt().isBefore(now));
        String address = remoteAddress == null ? "unknown" : remoteAddress;
        RateWindow window = rateWindows.compute(address, (ignored, prior) ->
                prior == null || prior.startedAt().plusSeconds(60).isBefore(now)
                        ? new RateWindow(now, 1) : new RateWindow(prior.startedAt(), prior.count() + 1));
        if (window.count() > MAX_CAPTCHAS_PER_MINUTE_PER_IP) {
            throw new ResponseStatusException(HttpStatus.TOO_MANY_REQUESTS, "Too many CAPTCHA requests; try again shortly");
        }

        String answer = randomText(5);
        String id = UUID.randomUUID().toString();
        challenges.put(id, new Challenge(digest(answer), now.plusSeconds(TTL_SECONDS), 0));
        return new CaptchaResponse(id, render(answer), TTL_SECONDS);
    }

    public void verify(String id, String answer) {
        if (id == null || answer == null || answer.isBlank()) throw invalidCaptcha();
        Challenge challenge = challenges.get(id);
        if (challenge == null) throw invalidCaptcha();
        synchronized (challenge) {
            if (challenge.expiresAt().isBefore(Instant.now())) {
                challenges.remove(id, challenge);
                throw invalidCaptcha();
            }
            if (!MessageDigest.isEqual(challenge.answerHash(), digest(answer.trim().toUpperCase(java.util.Locale.ROOT)))) {
                if (challenge.incrementAttempts() >= MAX_ATTEMPTS) challenges.remove(id, challenge);
                throw invalidCaptcha();
            }
            challenges.remove(id, challenge);
        }
    }

    private String randomText(int length) {
        StringBuilder value = new StringBuilder(length);
        for (int i = 0; i < length; i++) value.append(ALPHABET.charAt(random.nextInt(ALPHABET.length())));
        return value.toString();
    }

    private byte[] digest(String value) {
        try { return MessageDigest.getInstance("SHA-256").digest(value.getBytes(java.nio.charset.StandardCharsets.UTF_8)); }
        catch (Exception exception) { throw new IllegalStateException("Unable to create CAPTCHA digest", exception); }
    }

    private String render(String answer) {
        BufferedImage image = new BufferedImage(172, 58, BufferedImage.TYPE_INT_RGB);
        Graphics2D graphics = image.createGraphics();
        graphics.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        graphics.setColor(new Color(239, 248, 250));
        graphics.fillRect(0, 0, image.getWidth(), image.getHeight());
        for (int i = 0; i < 8; i++) {
            graphics.setColor(new Color(45, 137 + random.nextInt(50), 160 + random.nextInt(60), 110));
            graphics.setStroke(new BasicStroke(1.1f));
            graphics.drawLine(random.nextInt(172), random.nextInt(58), random.nextInt(172), random.nextInt(58));
        }
        graphics.setFont(new Font("SansSerif", Font.BOLD, 30));
        for (int i = 0; i < answer.length(); i++) {
            graphics.setColor(new Color(13, 56 + random.nextInt(35), 84 + random.nextInt(35)));
            graphics.drawString(String.valueOf(answer.charAt(i)), 17 + i * 30, 40 + random.nextInt(7));
        }
        graphics.dispose();
        try (ByteArrayOutputStream output = new ByteArrayOutputStream()) {
            ImageIO.write(image, "png", output);
            return "data:image/png;base64," + Base64.getEncoder().encodeToString(output.toByteArray());
        } catch (Exception exception) {
            throw new IllegalStateException("Unable to render CAPTCHA image", exception);
        }
    }

    private ResponseStatusException invalidCaptcha() {
        return new ResponseStatusException(HttpStatus.BAD_REQUEST, "CAPTCHA is invalid or expired");
    }

    private static final class Challenge {
        private final byte[] answerHash;
        private final Instant expiresAt;
        private int attempts;
        private Challenge(byte[] answerHash, Instant expiresAt, int attempts) {
            this.answerHash = answerHash; this.expiresAt = expiresAt; this.attempts = attempts;
        }
        private byte[] answerHash() { return answerHash; }
        private Instant expiresAt() { return expiresAt; }
        private int incrementAttempts() { return ++attempts; }
    }
    private record RateWindow(Instant startedAt, int count) { }
}
