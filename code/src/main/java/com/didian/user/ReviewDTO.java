package com.didian.user;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

/** 站长审核入参（03 §2.3(24)）；reason 驳回时必填，最长 255（与 reject_reason 列一致，CN-054）。 */
public class ReviewDTO {
    @NotBlank @Pattern(regexp = "APPROVED|REJECTED", message = "result 须为 APPROVED 或 REJECTED")
    public String result;
    @Size(max = 255, message = "驳回理由不能超过 255 个字符")
    public String reason;
}
