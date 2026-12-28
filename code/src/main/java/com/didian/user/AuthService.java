package com.didian.user;

import com.didian.common.BizException;
import com.didian.common.ErrorCode;
import com.didian.config.JwtUtil;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.nio.charset.StandardCharsets;

@Service
public class AuthService {
    private final UserMapper users;
    private final JwtUtil jwt;
    private final BCryptPasswordEncoder passwords = new BCryptPasswordEncoder();
    private final LoginAttempts attempts = new LoginAttempts();

    public AuthService(UserMapper users, JwtUtil jwt) {
        this.users = users;
        this.jwt = jwt;
    }

    private void checkPassword(String password) {
        int codePoints = password.codePointCount(0, password.length());
        if (codePoints < 6 || codePoints > 64) {
            throw new BizException(ErrorCode.BAD_PARAM, "密码长度须为 6～64 个 Unicode 字符");
        }
        // BCrypt 按字节处理，多字节口令不能静默截断。
        if (password.getBytes(StandardCharsets.UTF_8).length > 72) {
            throw new BizException(ErrorCode.BAD_PARAM, "密码不能超过 72 个 UTF-8 字节");
        }
    }

    @Transactional
    public Long register(RegisterDTO d) {
        // 骑手需审核，管理权限不能由公开注册自行授予。
        if (d.role != null && !"STUDENT".equals(d.role)) {
            throw new BizException(ErrorCode.BAD_PARAM, "公开注册仅支持学生账号");
        }
        checkPassword(d.password);
        if (users.byName(d.username) != null) {
            throw duplicate();
        }
        User user = new User();
        user.username = d.username;
        user.role = "STUDENT";
        user.passwordHash = passwords.encode(d.password);
        try {
            users.insert(user);
        } catch (DuplicateKeyException e) {
            // 并发注册时由数据库唯一键兜底。
            throw duplicate();
        }
        return user.id;
    }

    private BizException duplicate() {
        return new BizException(ErrorCode.BAD_PARAM, "用户名已存在");
    }

    @Transactional
    public LoginVO login(LoginDTO d) {
        checkPassword(d.password);
        User user = users.byName(d.username);
        if (user == null) throw invalid();
        attempts.check(user.id);
        if (!passwords.matches(d.password, user.passwordHash)) {
            attempts.record(user.id, false);
            throw invalid();
        }
        if (users.auditLogin(user.id, user.id.toString()) != 1) {
            throw new BizException(ErrorCode.SYSTEM_ERROR, "登录流水写入失败");
        }
        String token = jwt.issue(user.id, user.role);
        attempts.record(user.id, true);
        return LoginVO.of(token, user.role, jwt.getExpireSeconds());
    }

    private BizException invalid() {
        return new BizException(ErrorCode.BAD_PARAM, "用户名或密码错误");
    }
}
