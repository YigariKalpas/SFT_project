package com.didian.common;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

/**
 * 全局异常处理：业务异常返回统一 Result（code/msg/data），校验异常 → 1101，未知异常 → 5000（不暴露堆栈）。
 */
@RestControllerAdvice
public class GlobalExceptionHandler {

    @ExceptionHandler(BizException.class)
    public ResponseEntity<Result<Object>> biz(BizException e) {
        return ResponseEntity.status(httpStatus(e.code)).body(Result.fail(e.code, e.getMessage(), e.data));
    }

    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ResponseEntity<Result<Void>> invalid(MethodArgumentNotValidException e) {
        String msg = e.getBindingResult().getFieldErrors().stream()
                .findFirst()
                .map(f -> f.getField() + " " + f.getDefaultMessage())
                .orElse("输入有误，请检查后重试");
        return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(Result.fail(ErrorCode.BAD_PARAM, msg));
    }

    @ExceptionHandler(Exception.class)
    public ResponseEntity<Result<Void>> other(Exception e) {
        return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                .body(Result.fail(ErrorCode.SYSTEM_ERROR, "系统开小差了，请稍后重试"));
    }

    private HttpStatus httpStatus(int code) {
        switch (code) {
            case ErrorCode.NOT_LOGIN: return HttpStatus.UNAUTHORIZED;
            case ErrorCode.NO_PERMISSION: return HttpStatus.FORBIDDEN;
            case ErrorCode.BAD_PARAM: return HttpStatus.BAD_REQUEST;
            case ErrorCode.LOGIN_LOCKED: return HttpStatus.TOO_MANY_REQUESTS;
            case ErrorCode.PICKUP_TRY_LIMIT: return HttpStatus.TOO_MANY_REQUESTS;
            case ErrorCode.SYSTEM_ERROR: return HttpStatus.INTERNAL_SERVER_ERROR;
            default: return HttpStatus.OK;
        }
    }
}
