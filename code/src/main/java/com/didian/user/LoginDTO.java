package com.didian.user;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/** 登录入参（03 §2.3(2)）。 */
public class LoginDTO {
    @NotBlank
    @Size(min = 3, max = 32)
    public String username;
    @NotBlank
    @Size(min = 6, max = 64)
    public String password;
}
