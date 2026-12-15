package com.didian.user;

import jakarta.validation.constraints.Size;

/** 资料更新入参（03 §2.3(3)）。 */
public class ProfileDTO {
    @Size(max = 64)
    public String nickName;
    @Size(max = 32)
    public String phoneMasked;
}
