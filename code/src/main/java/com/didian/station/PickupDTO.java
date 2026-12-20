package com.didian.station;

import jakarta.validation.constraints.Pattern;

/** 取件核销入参（03 §2.3(18)）：取件码或人工核销（运单后 4 位 + 手机尾号，CN-030）。 */
public class PickupDTO {
    @Pattern(regexp = "\\d{6}", message = "取件码须为 6 位数字")
    public String code;
    public String waybillNo;
    @Pattern(regexp = "\\d{4}", message = "运单后 4 位须为 4 位数字")
    public String waybillTail;
    @Pattern(regexp = "\\d{4}", message = "手机尾号须为 4 位数字")
    public String phoneTail;
}
