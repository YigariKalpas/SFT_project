package com.didian.station;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;

/** 取件核销入参（03 §2.3(18)）。 */
public class PickupDTO {
    @NotBlank @Pattern(regexp = "\\d{6}", message = "取件码须为 6 位数字")
    public String code;
    public String waybillNo;
}
