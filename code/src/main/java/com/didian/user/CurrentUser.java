package com.didian.user;

import com.didian.common.BizException;
import com.didian.common.ErrorCode;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.stereotype.Component;
import org.springframework.web.context.annotation.RequestScope;

import java.util.List;

/** 身份仅来自公共 AuthInterceptor，敏感操作同时检查当前数据库角色。 */
@Component
@RequestScope
public class CurrentUser {
    private final HttpServletRequest request;
    private final UserMapper users;

    public CurrentUser(HttpServletRequest request, UserMapper users) {
        this.request = request;
        this.users = users;
    }

    public long id() {
        if (request.getAttribute("uid") instanceof Long id) return id;
        throw new BizException(ErrorCode.NOT_LOGIN, "请先登录");
    }

    public long require(String... allowed) {
        long id = id();
        User user = users.byId(id);
        if (user == null || !user.role.equals(request.getAttribute("role")) || !List.of(allowed).contains(user.role)) {
            throw new BizException(ErrorCode.NO_PERMISSION, "当前账号无此权限");
        }
        return id;
    }
}
