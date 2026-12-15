package com.didian.user;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/** 地址簿入参（03 §2.3(4)）。 */
public class AddressDTO {
    @NotBlank @Size(max = 32)
    public String building;
    @NotBlank @Size(max = 16)
    public String room;
    public boolean isDefault;
    @Size(max = 128)
    public String note;
}
