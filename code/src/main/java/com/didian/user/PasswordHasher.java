package com.didian.user;

/** I-10 的 bcrypt 适配接口。密码库未接入时认证服务拒绝请求。 */
public abstract class PasswordHasher {
    public abstract String hash(String password);
    public abstract boolean matches(String password, String hash);
}
