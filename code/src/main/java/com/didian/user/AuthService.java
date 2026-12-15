package com.didian.user;

import com.didian.common.BizException;
import com.didian.common.ErrorCode;
import com.didian.config.JwtUtil;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** 认证服务骨架：注册/登录签名保留，bcrypt 与 JWT 签发逻辑属 I-10。 */
@Service
public class AuthService {

    private final UserMapper users;
    private final JwtUtil jwt;

    public AuthService(UserMapper users, JwtUtil jwt) {
        this.users = users;
        this.jwt = jwt;
    }

    @Transactional
    public Long register(RegisterDTO d) {
        if (users.byName(d.username) != null) {
            throw new BizException(ErrorCode.BAD_PARAM, "用户名已存在");
        }
        // TODO(I-10): 使用 bcrypt 哈希口令后写入 user（骨架不落明文口令）
        throw new BizException(ErrorCode.SYSTEM_ERROR, "TODO(I-10): 注册（bcrypt 哈希）尚未实现");
    }

    public LoginVO login(LoginDTO d) {
        User u = users.byName(d.username);
        if (u == null) {
            throw new BizException(ErrorCode.BAD_PARAM, "用户名或密码错误");
        }
        // TODO(I-10): 校验 bcrypt 哈希后签发 JWT（JwtUtil.issue(u.id, u.role)），expiresIn 取 jwt.getExpireSeconds()
        throw new BizException(ErrorCode.SYSTEM_ERROR, "TODO(I-10): 登录（bcrypt 校验 + JWT 签发）尚未实现");
    }
}
