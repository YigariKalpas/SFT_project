package com.didian.user;

import jakarta.validation.constraints.NotBlank;

/** 登录入参（03 §2.3(2)）。 */
public class LoginDTO {
    @NotBlank
    public String username;
    @NotBlank
    public String password;
}
