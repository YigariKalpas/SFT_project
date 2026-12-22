package com.didian.user;

import com.didian.common.BizException;
import com.didian.common.ErrorCode;
import com.didian.common.Result;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.*;

import java.util.List;

/**
 * 资料与地址簿接口（03 §2.3(3)(4)）：/api/user/profile、/api/user/address。
 * 骨架阶段 userId 暂由查询参数传入（便于无登录调试）；I-10 接入鉴权后改由 Token 解析。
 */
@RestController
@RequestMapping("/api/user")
public class UserController {

    private final UserMapper users;
    private final AddressService addresses;

    public UserController(UserMapper users, AddressService addresses) {
        this.users = users;
        this.addresses = addresses;
    }

    @GetMapping("/profile")
    public Result<User> profile(@RequestParam long userId) {
        User u = users.byId(userId);
        if (u == null) throw new BizException(ErrorCode.BAD_PARAM, "用户不存在");
        u.passwordHash = null;
        return Result.ok(u);
    }

    @PutMapping("/profile")
    public Result<Boolean> updateProfile(@RequestParam long userId, @Valid @RequestBody ProfileDTO d) {
        User u = new User();
        u.id = userId;
        u.nickName = d.nickName;
        u.phoneMasked = d.phoneMasked;
        return Result.ok(users.update(u) > 0);
    }

    @GetMapping("/address")
    public Result<List<Address>> listAddress(@RequestParam long userId) {
        return Result.ok(addresses.listByUser(userId));
    }

    @PostMapping("/address")
    public Result<Long> addAddress(@RequestParam long userId, @Valid @RequestBody AddressDTO d) {
        return Result.ok(addresses.add(userId, d));
    }

    @PutMapping("/address/{id}")
    public Result<Boolean> updateAddress(@PathVariable long id, @RequestParam long userId,
                                         @Valid @RequestBody AddressDTO d) {
        return Result.ok(addresses.update(userId, id, d));
    }

    @DeleteMapping("/address/{id}")
    public Result<Boolean> deleteAddress(@PathVariable long id, @RequestParam long userId) {
        return Result.ok(addresses.delete(userId, id));
    }
}
