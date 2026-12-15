package com.didian.user;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

/** 注册入参（03 §2.3(1)）。 */
public class RegisterDTO {
    @NotBlank @Size(min = 3, max = 32)
    public String username;
    @NotBlank @Size(min = 6, max = 64)
    public String password;
    @Pattern(regexp = "STUDENT|RIDER|STATION", message = "角色须为 STUDENT/RIDER/STATION")
    public String role;
}
