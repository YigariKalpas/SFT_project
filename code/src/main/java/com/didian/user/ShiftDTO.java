package com.didian.user;

import jakarta.validation.constraints.NotNull;

import java.time.LocalDate;
import java.time.LocalTime;

/** 排班入参（03 §2.3(25)、04 §5.2）。 */
public class ShiftDTO {
    @NotNull
    public Long riderId;
    @NotNull
    public LocalDate day;
    @NotNull
    public LocalTime start;
    @NotNull
    public LocalTime end;
}
