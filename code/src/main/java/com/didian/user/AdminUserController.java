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

    private final RoleService roles;
    private final CurrentUser current;

    public AdminUserController(RoleService roles, CurrentUser current) {
        this.roles = roles;
        this.current = current;
    }

    @PutMapping("/users/{id}/role")
    public Result<Boolean> changeRole(@PathVariable long id, @Valid @RequestBody RoleDTO d) {
        long actor = current.require("ADMIN");
        if ("RIDER".equals(d.role)) {
            throw new BizException(ErrorCode.BAD_PARAM, "骑手须通过申请审核");
        }
        roles.change(id, d.role, actor);
        return Result.ok(true);
    }
}
