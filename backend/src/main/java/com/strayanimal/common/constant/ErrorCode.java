package com.strayanimal.common.constant;

import lombok.Getter;

/**
 * 统一业务错误码枚举（CQ-2 收敛魔法数字）
 * <p>HTTP 层统一返回 200，业务错误码通过响应体 code 字段传递。
 * 新增业务码时在此登记，并在接口文档维护对照表。</p>
 */
@Getter
public enum ErrorCode {

    /** 请求参数错误 */
    BAD_REQUEST(400, "请求参数错误"),

    /** 未登录或登录已过期 */
    UNAUTHORIZED(401, "未登录或登录已过期，请重新登录"),

    /** 无权访问 */
    FORBIDDEN(403, "无权访问"),

    /** 资源不存在 */
    NOT_FOUND(404, "资源不存在"),

    /** 请求过于频繁（触发限流/锁定） */
    TOO_MANY_REQUESTS(429, "请求过于频繁，请稍后再试"),

    /** 服务器内部错误 */
    SERVER_ERROR(500, "服务器内部错误"),

    /** 业务状态冲突（重复操作 / 状态不允许流转 / 数据已被占用） */
    BIZ_CONFLICT(4001, "业务状态冲突，请刷新后重试"),

    /** 文件上传/处理失败 */
    FILE_ERROR(4002, "文件处理失败");

    private final int code;
    private final String message;

    ErrorCode(int code, String message) {
        this.code = code;
        this.message = message;
    }

    /** 按码值反查枚举，未登记返回 null */
    public static ErrorCode fromCode(int code) {
        for (ErrorCode ec : values()) {
            if (ec.code == code) {
                return ec;
            }
        }
        return null;
    }
}
