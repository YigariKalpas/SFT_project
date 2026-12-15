package com.didian.user;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;

/** 站长审核入参（03 §2.3(24)）。 */
public class ReviewDTO {
    @NotBlank @Pattern(regexp = "APPROVED|REJECTED", message = "result 须为 APPROVED 或 REJECTED")
    public String result;
    public String reason;
}
