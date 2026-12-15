package com.didian.user;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

import java.util.List;

/**
 * 勤工助学申请入参（03 §2.3(23)）。
 * 骨架阶段 userId 暂由请求体传入；I-10 接入鉴权后改由 Token 解析（见 08 §5）。
 */
public class ApplyDTO {
    @NotNull
    public Long userId;
    @NotBlank
    public String studentNo;
    public List<String> slots;
    public String intent;
}
