package com.didian.user;

import com.didian.common.ErrorCode;
import com.didian.common.Result;
import org.springframework.http.ResponseEntity;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.*;
import java.util.Map;

/** 认证接口（03 §2.3(1)(2)）：注册、登录。资料与地址簿见 UserController。 */
@RestController
@RequestMapping("/api/auth")
public class AuthController {

    private final AuthService auth;

    public AuthController(AuthService auth) {
        this.auth = auth;
    }

    @PostMapping("/register")
    public Result<Long> register(@Valid @RequestBody RegisterDTO d) {
        return Result.ok(auth.register(d));
    }

    @PostMapping("/login")
    public Result<LoginVO> login(@Valid @RequestBody LoginDTO d) {
        return Result.ok(auth.login(d));
    }

    @ExceptionHandler(LoginAttempts.Locked.class)
    public ResponseEntity<Result<Map<String, Long>>> locked(LoginAttempts.Locked e) {
        return ResponseEntity.status(429).header("Retry-After", Long.toString(e.seconds))
                .body(Result.fail(ErrorCode.LOGIN_LOCKED, "登录已锁定，请在 " + e.seconds + " 秒后重试",
                        Map.of("retryAfterSeconds", e.seconds)));
    }
}
