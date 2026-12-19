package com.didian.user;

import com.didian.common.BizException;
import com.didian.common.ErrorCode;
import com.didian.config.JwtUtil;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Optional;

@Service
public class AuthService {
    private final UserMapper users;
    private final JwtUtil jwt;
    private final Optional<PasswordHasher> passwords;
    private final LoginAttempts attempts = new LoginAttempts();

    public AuthService(UserMapper users, JwtUtil jwt, Optional<PasswordHasher> passwords) {
        this.users = users;
        this.jwt = jwt;
        this.passwords = passwords;
    }

    private PasswordHasher hasher() {
        return passwords.orElseThrow(() ->
                new BizException(ErrorCode.SYSTEM_ERROR, "密码服务暂不可用"));
    }

    @Transactional
    public Long register(RegisterDTO d) {
        // 骑手需审核，管理权限不能由公开注册自行授予。
        if (d.role != null && !"STUDENT".equals(d.role)) {
            throw new BizException(ErrorCode.BAD_PARAM, "公开注册仅支持学生账号");
        }
        if (users.byName(d.username) != null) {
            throw duplicate();
        }
        User user = new User();
        user.username = d.username;
        user.role = "STUDENT";
        user.passwordHash = hasher().hash(d.password);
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

    public LoginVO login(LoginDTO d) {
        PasswordHasher verifier = hasher();
        User user = users.byName(d.username);
        if (user == null) throw invalid();
        attempts.check(user.id);
        boolean valid = verifier.matches(d.password, user.passwordHash);
        attempts.record(user.id, valid);
        if (!valid) throw invalid();
        return LoginVO.of(jwt.issue(user.id, user.role), user.role, jwt.getExpireSeconds());
    }

    private BizException invalid() {
        return new BizException(ErrorCode.BAD_PARAM, "用户名或密码错误");
    }
}
