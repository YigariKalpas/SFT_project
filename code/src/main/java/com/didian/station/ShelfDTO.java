package com.didian.station;

import jakarta.validation.constraints.NotNull;

/** 上架入参（03 §2.3(17)）。 */
public class ShelfDTO {
    @NotNull
    public Long slotId;
}
