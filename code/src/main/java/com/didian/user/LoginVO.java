package com.didian.user;

/** 登录出参（03 §2.3(2)）。 */
public class LoginVO {
    public String token;
    public String role;
    public long expiresIn;

    public static LoginVO of(String token, String role, long expiresIn) {
        LoginVO v = new LoginVO();
        v.token = token;
        v.role = role;
        v.expiresIn = expiresIn;
        return v;
    }
}
