package com.didian.billing;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;

/** 计价试算入参（03 §2.3(20)、04 §5.2）：条件 = 件型 × 距离 × 是否易损。 */
public class QuoteDTO {
    @NotNull
    public Long stationId;
    @NotBlank @Pattern(regexp = "M|L|F", message = "件型须为 M/L/F")
    public String sizeTier;
    @NotBlank @Pattern(regexp = "WITHIN_1KM|CROSS_CAMPUS", message = "distanceTier 须为 WITHIN_1KM 或 CROSS_CAMPUS")
    public String distanceTier;
    public Boolean fragile;
}
