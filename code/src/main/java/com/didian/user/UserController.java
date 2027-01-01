package com.didian.user;

import com.didian.common.BizException;
import com.didian.common.ErrorCode;
import com.didian.common.Result;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.*;

import java.util.List;

/**
 * 资料与地址簿接口（03 §2.3(3)(4)）：/api/user/profile、/api/user/address。
 * 本人身份由鉴权拦截器提供；地址写入统一委托 AddressService 管理归属与默认地址事务。
 */
@RestController
@RequestMapping("/api/user")
public class UserController {

    private final UserMapper users;
    private final AddressService addresses;
    private final CurrentUser current;

    public UserController(UserMapper users, AddressService addresses, CurrentUser current) {
        this.users = users;
        this.addresses = addresses;
        this.current = current;
    }

    @GetMapping("/profile")
    public Result<User> profile() {
        User u = users.byId(current.id());
        if (u == null) throw new BizException(ErrorCode.BAD_PARAM, "用户不存在");
        u.passwordHash = null;
        return Result.ok(u);
    }

    @PutMapping("/profile")
    public Result<Boolean> updateProfile(@Valid @RequestBody ProfileDTO d) {
        User u = new User();
        u.id = current.id();
        u.nickName = d.nickName;
        u.phoneMasked = d.phoneMasked;
        return Result.ok(users.update(u) > 0);
    }

    @GetMapping("/address")
    public Result<List<Address>> listAddress() {
        return Result.ok(addresses.listByUser(current.id()));
    }

    @PostMapping("/address")
    public Result<Long> addAddress(@Valid @RequestBody AddressDTO d) {
        return Result.ok(addresses.add(current.id(), d));
    }

    @PutMapping("/address/{id}")
    public Result<Boolean> updateAddress(@PathVariable long id, @Valid @RequestBody AddressDTO d) {
        return Result.ok(addresses.update(current.id(), id, d));
    }

    @DeleteMapping("/address/{id}")
    public Result<Boolean> deleteAddress(@PathVariable long id) {
        return Result.ok(addresses.delete(current.id(), id));
    }
}
