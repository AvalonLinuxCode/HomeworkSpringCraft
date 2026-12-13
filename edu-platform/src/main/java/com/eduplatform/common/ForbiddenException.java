package com.eduplatform.common;

/**
 * 越权访问：演示态下服务端仍做归属校验，非本人资源一律拒绝，对应 HTTP 403。
 *
 * <p>演示态无鉴权，客户端可伪造 instructorId / studentId；本异常只保证功能自洽，
 * 不属于安全设计。GlobalExceptionHandler 按 {@link ApplicationException#statusCode()}
 * 通用派发，新增本子类无需改动异常处理器。
 */
public class ForbiddenException extends ApplicationException {

    public ForbiddenException(String message) {
        super(message);
    }

    @Override
    public int statusCode() {
        return 403;
    }
}