package com.didian.user;

import com.didian.common.BizException;
import com.didian.common.ErrorCode;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class RoleService {
    private final UserMapper users;

    public RoleService(UserMapper users) {
        this.users = users;
    }

    @Transactional
    public void change(long id, String role, long actor) {
        User user = users.lockById(id);
        if (user == null) throw new BizException(ErrorCode.BAD_PARAM, "用户不存在");
        if ("RIDER".equals(role) && !"STUDENT".equals(user.role)) {
            throw new BizException(ErrorCode.STATE_NOT_ALLOWED, "申请人已不是学生");
        }
        if (role.equals(user.role)) return;
        users.role(id, role);
        users.auditRole(id, user.role, role, Long.toString(actor));
    }
}
