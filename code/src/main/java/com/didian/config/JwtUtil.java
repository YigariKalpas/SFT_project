package com.didian.config;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import java.nio.charset.StandardCharsets;
import java.util.Base64;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * 轻量 JWT（HS256）工具：登录签发与拦截器校验共用。
 * 骨架已可签发/校验；I-10 接入登录后由 AuthService 调用 issue。
 */
@Component
public class JwtUtil {

    private final ObjectMapper om;
    @Value("${didian.auth.secret:didian-dev-secret-change-me}")
    String secret;
    @Value("${didian.auth.expire-seconds:7200}")
    long expireSeconds;

    public JwtUtil(ObjectMapper om) {
        this.om = om;
    }

    public String issue(long userId, String role) {
        try {
            Map<String, Object> header = new LinkedHashMap<>();
            header.put("alg", "HS256");
            header.put("typ", "JWT");
            Map<String, Object> payload = new LinkedHashMap<>();
            payload.put("sub", String.valueOf(userId));
            payload.put("role", role);
            payload.put("exp", System.currentTimeMillis() / 1000 + expireSeconds);
            String h = b64(om.writeValueAsBytes(header));
            String p = b64(om.writeValueAsBytes(payload));
            String sig = sign(h + "." + p);
            return h + "." + p + "." + sig;
        } catch (Exception e) {
            throw new IllegalStateException("JWT 签发失败", e);
        }
    }

    /** 校验签名与过期时间；失败返回 null。 */
    @SuppressWarnings("unchecked")
    public Map<String, Object> verify(String token) {
        try {
            String[] parts = token.split("\\.");
            if (parts.length != 3) return null;
            String expect = sign(parts[0] + "." + parts[1]);
            if (!constantTimeEquals(expect, parts[2])) return null;
            byte[] json = Base64.getUrlDecoder().decode(parts[1]);
            Map<String, Object> claims = om.readValue(json, Map.class);
            Object exp = claims.get("exp");
            if (exp instanceof Number && ((Number) exp).longValue() < System.currentTimeMillis() / 1000) return null;
            return claims;
        } catch (Exception e) {
            return null;
        }
    }

    public long getExpireSeconds() {
        return expireSeconds;
    }

    private String sign(String data) throws Exception {
        Mac mac = Mac.getInstance("HmacSHA256");
        mac.init(new SecretKeySpec(secret.getBytes(StandardCharsets.UTF_8), "HmacSHA256"));
        return b64(mac.doFinal(data.getBytes(StandardCharsets.UTF_8)));
    }

    private static String b64(byte[] b) {
        return Base64.getUrlEncoder().withoutPadding().encodeToString(b);
    }

    private static boolean constantTimeEquals(String a, String b) {
        if (a == null || b == null || a.length() != b.length()) return false;
        int r = 0;
        for (int i = 0; i < a.length(); i++) r |= a.charAt(i) ^ b.charAt(i);
        return r == 0;
    }
}
