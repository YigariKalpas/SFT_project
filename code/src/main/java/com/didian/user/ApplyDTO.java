package com.didian.user;

import jakarta.validation.constraints.NotBlank;

import java.util.List;

/**
 * 勤工助学申请入参（03 §2.3(23)）。
 * 申请人由 Token 确定。
 */
public class ApplyDTO {
    @NotBlank
    public String studentNo;
    public List<String> slots;
    public String intent;
}
