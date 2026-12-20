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
    @Pattern(regexp = "STUDENT", message = "公开注册仅支持 STUDENT；骑手请走申请审核")
    public String role;
}
