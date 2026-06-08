package fun.wgfun.wgdocument.exception;


import fun.wgfun.wgdocument.common.BaseResponse;
import fun.wgfun.wgdocument.common.ErrorCode;
import fun.wgfun.wgdocument.common.ResultUtils;
import lombok.extern.slf4j.Slf4j;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

/**
 * 全局异常处理器
 */
@RestControllerAdvice
@Slf4j
public class GlobalExceptionHandler {

    @ExceptionHandler(BusinessException.class)
    public BaseResponse<?> businessExceptionHandler(BusinessException e) {
        // 使用具体的错误描述作为日志信息，而不是错误码的默认消息
        String errorMessage = e.getMessage();
        String errorDescription = e.getDescription();
        
        // 如果有具体的错误描述，优先使用它
        if (errorDescription != null && !errorDescription.isEmpty()) {
            log.error("businessException: " + errorDescription, e);
            return ResultUtils.error(e.getCode(), errorDescription, errorDescription);
        }
        
        log.error("businessException: " + errorMessage, e);
        return ResultUtils.error(e.getCode(), errorMessage, errorDescription);
    }

    @ExceptionHandler(RuntimeException.class)
    public BaseResponse<?> runtimeExceptionHandler(RuntimeException e) {
        log.error("runtimeException", e);
        return ResultUtils.error(ErrorCode.SYSTEM_ERROR, e.getMessage(), "");
    }
}
