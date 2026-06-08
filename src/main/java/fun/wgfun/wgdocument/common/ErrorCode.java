package fun.wgfun.wgdocument.common;

/**
 * 错误码
 */
public enum ErrorCode {

    SUCCESS(0, "ok", ""),
    PARAMS_ERROR(40000, "请求参数错误", ""),
    NULL_ERROR(40001, "请求数据为空", ""),
    LOGIN_FAILED(40100, "登录失败", "账号或密码错误"),
    NOT_LOGIN(40101, "未登录", ""),
    NO_AUTH(40102, "无权限", ""),
    NOT_FOUND(40400, "资源不存在", ""),
    OPERATION_ERROR(40300, "操作失败", ""),
    ACCOUNT_BANNED(40301, "账号已被封禁", "账号已被封禁，请联系管理员"),
    TOO_MANY_REQUESTS(42900, "请求过于频繁", "") ,
    SYSTEM_ERROR(50000, "系统内部异常", "");

    private final int code;

    /**
     * 状态码信息
     */
    private final String message;

    /**
     * 状态码描述（详情）
     */
    private final String description;

    ErrorCode(int code, String message, String description) {
        this.code = code;
        this.message = message;
        this.description = description;
    }

    public int getCode() {
        return code;
    }
    public String getMessage() {
        return message;
    }
    public String getDescription() {
        return description;
    }
}
