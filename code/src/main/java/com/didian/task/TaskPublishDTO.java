package com.didian.task;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

/** 发布代取任务入参（03 §2.3(6)、04 §5.2）。 */
public class TaskPublishDTO {
    @NotNull
    public Long stationId;
    @NotBlank @Size(min = 4, max = 4)
    public String waybillTail;
    @NotBlank @Pattern(regexp = "\\d{6}", message = "取件码须为 6 位数字")
    public String pickupCode;
    @NotBlank @Size(max = 32)
    public String building;
    @NotBlank @Size(max = 16)
    public String room;
    @NotBlank @Pattern(regexp = "M|L|F", message = "件型须为 M/L/F")
    public String sizeTier;
    public Boolean fragile;
    public Integer protectLevel;
    public String expectSlot;
}
