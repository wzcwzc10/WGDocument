package fun.wgfun.wgdocument.exception;


import fun.wgfun.wgdocument.common.ErrorCode;
import lombok.Getter;

/**
 * 自定义异常类
 */
@Getter
public class BusinessException extends RuntimeException {

    /**
     * 异常码
     */
    private final int code;

    /**
     * 描述
     */
    private final String description;

    public BusinessException(String message, int code, String description) {
        super(message);
        this.code = code;
        this.description = description;
    }

    public BusinessException(ErrorCode errorCode) {
        super(errorCode.getMessage());
        this.code = errorCode.getCode();
        this.description = errorCode.getDescription();
    }

    public BusinessException(ErrorCode errorCode, String description) {
        // 使用具体的错误描述作为异常的消息，而不是错误码的默认消息
        super(description);
        this.code = errorCode.getCode();
        this.description = description;
    }
    
    /**
     * 自定义异常构造函数，允许指定完整的错误码、消息和描述
     */
    public BusinessException(ErrorCode errorCode, String message, String description) {
        super(message);
        this.code = errorCode.getCode();
        this.description = description;
    }
}
