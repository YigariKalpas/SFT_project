package com.didian.user;

import com.didian.common.BizException;
import com.didian.common.ErrorCode;
import com.didian.common.Result;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.*;

import java.util.List;

/**
 * 资料与地址簿接口（03 §2.3(3)(4)）：/api/user/profile、/api/user/address。
 * 本人身份由鉴权拦截器提供。
 */
@RestController
@RequestMapping("/api/user")
public class UserController {

    private final UserMapper users;
    private final AddressMapper addresses;

    private final CurrentUser current;

    public UserController(UserMapper users, AddressMapper addresses, CurrentUser current) {
        this.current = current;
        this.users = users;
        this.addresses = addresses;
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
        users.update(u);
        return Result.ok(true);
    }

    @GetMapping("/address")
    public Result<List<Address>> listAddress() {
        return Result.ok(addresses.listByUser(current.id()));
    }

    @PostMapping("/address")
    public Result<Long> addAddress(@Valid @RequestBody AddressDTO d) {
        long userId = current.id();
        Address a = toAddress(userId, d);
        if (a.isDefault) addresses.clearDefault(userId);
        addresses.insert(a);
        return Result.ok(a.id);
    }

    @PutMapping("/address/{id}")
    public Result<Boolean> updateAddress(@PathVariable long id, @Valid @RequestBody AddressDTO d) {
        long userId = current.id();
        Address a = toAddress(userId, d);
        a.id = id;
        if (a.isDefault) addresses.clearDefault(userId);
        return Result.ok(addresses.update(a) > 0);
    }

    @DeleteMapping("/address/{id}")
    public Result<Boolean> deleteAddress(@PathVariable long id) {
        return Result.ok(addresses.delete(id, current.id()) > 0);
    }

    private static Address toAddress(long userId, AddressDTO d) {
        Address a = new Address();
        a.userId = userId;
        a.building = d.building;
        a.room = d.room;
        a.isDefault = d.isDefault;
        a.note = d.note;
        return a;
    }
}
