package com.didian.station;

import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

import java.math.BigDecimal;

/**
 * 包裹入库入参（03 §2.3(15)）。weightKg 为 04/schema 必需字段（表 weight_kg NOT NULL），03 示例仅列最小字段集。
 */
public class ParcelInboundDTO {
    @NotBlank @Size(max = 32)
    public String waybillNo;
    @NotNull
    public Long stationId;
    @NotBlank @Size(min = 4, max = 4)
    public String receiverTail;
    @NotBlank @Pattern(regexp = "M|L|F", message = "件型须为 M/L/F")
    public String sizeTier;
    @NotNull @DecimalMin("0.1") @DecimalMax("25.0")
    public BigDecimal weightKg;
    @Size(max = 16)
    public String dimensionCm;
    public Boolean fragile;
    public Integer protectLevel;
}
