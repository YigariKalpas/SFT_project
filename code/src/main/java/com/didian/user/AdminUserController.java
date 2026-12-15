package com.didian.user;

import com.didian.common.BizException;
import com.didian.common.ErrorCode;
import com.didian.common.Result;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.*;

/** 管理员接口（03 §2.3(5)）：设置用户角色。 */
@RestController
@RequestMapping("/api/admin")
public class AdminUserController {

    private final UserMapper users;

    public AdminUserController(UserMapper users) {
        this.users = users;
    }

    @PutMapping("/users/{id}/role")
    public Result<Boolean> changeRole(@PathVariable long id, @Valid @RequestBody RoleDTO d) {
        if (users.byId(id) == null) throw new BizException(ErrorCode.BAD_PARAM, "用户不存在");
        users.role(id, d.role);
        // TODO(I-10): 写 status_flow 审计流水
        return Result.ok(true);
    }
}
