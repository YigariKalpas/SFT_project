package com.didian.config;

import com.didian.common.BizException;
import com.didian.common.ErrorCode;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import org.springframework.web.servlet.HandlerInterceptor;

import java.util.Map;

/**
 * 鉴权拦截器（I-02/I-10）：校验 Authorization: Bearer <token>，把 uid / role 放入 request attribute。
 * 由 didian.auth.enabled 控制；骨架默认 false（不阻断现有接口与冒烟），登录落地后改 true。
 */
@Component
public class AuthInterceptor implements HandlerInterceptor {

    private final JwtUtil jwt;
    @Value("${didian.auth.enabled:false}")
    boolean enabled;

    public AuthInterceptor(JwtUtil jwt) {
        this.jwt = jwt;
    }

    @Override
    public boolean preHandle(HttpServletRequest req, HttpServletResponse resp, Object handler) {
        if (!enabled || "OPTIONS".equalsIgnoreCase(req.getMethod())) return true;
        String auth = req.getHeader("Authorization");
        if (auth == null || !auth.startsWith("Bearer ")) {
            throw new BizException(ErrorCode.NOT_LOGIN, "未登录或 Token 失效");
        }
        Map<String, Object> claims = jwt.verify(auth.substring(7));
        if (claims == null) {
            throw new BizException(ErrorCode.NOT_LOGIN, "登录已过期，请重新登录");
        }
        req.setAttribute("uid", Long.valueOf(String.valueOf(claims.get("sub"))));
        req.setAttribute("role", String.valueOf(claims.get("role")));
        return true;
    }
}
