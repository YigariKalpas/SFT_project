package com.didian.user;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;

/** 角色设置入参（03 §2.3(5)）：role 须为 STUDENT/RIDER/STATION/ADMIN。 */
public class RoleDTO {
    @NotBlank
    @Pattern(regexp = "STUDENT|RIDER|STATION|ADMIN", message = "角色须为 STUDENT/RIDER/STATION/ADMIN")
    public String role;
}
