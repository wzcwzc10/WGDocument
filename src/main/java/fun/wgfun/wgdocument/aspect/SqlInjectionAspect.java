package fun.wgfun.wgdocument.aspect;

import fun.wgfun.wgdocument.common.BaseResponse;
import fun.wgfun.wgdocument.common.ErrorCode;
import fun.wgfun.wgdocument.common.ResultUtils;
import lombok.extern.slf4j.Slf4j;
import org.aspectj.lang.ProceedingJoinPoint;
import org.aspectj.lang.annotation.Around;
import org.aspectj.lang.annotation.Aspect;
import org.aspectj.lang.annotation.Pointcut;
import org.springframework.stereotype.Component;
import org.springframework.util.StringUtils;

import java.util.Arrays;
import java.util.List;
import java.util.regex.Pattern;

/**
 * SQL注入防护切面
 * 检测请求参数中的恶意SQL语句
 */
@Aspect
@Component
@Slf4j
public class SqlInjectionAspect {

    /**
     * SQL注入关键词正则表达式
     */
    private static final Pattern SQL_INJECTION_PATTERN = Pattern.compile(
            "(?i)\\b(select|insert|update|delete|drop|truncate|alter|create|union|exec|execute|xp_\\w+|sp_\\w+)\\b",
            Pattern.CASE_INSENSITIVE
    );

    /**
     * 定义切点：Controller中的方法
     */
    @Pointcut("execution(* fun.wgfun.wgdocument.controller.*.*(..))")
    public void controllerPointcut() {
    }

    /**
     * 环绕通知，检测SQL注入
     */
    @Around("controllerPointcut()")
    public Object aroundController(ProceedingJoinPoint joinPoint) throws Throwable {
        // 获取方法参数
        Object[] args = joinPoint.getArgs();
        if (args != null && args.length > 0) {
            // 检查所有参数
            for (Object arg : args) {
                if (arg != null) {
                    if (arg instanceof String) {
                        // 检查字符串参数
                        if (containsSqlInjection((String) arg)) {
                            log.warn("SQL注入检测：{} 方法中的参数包含恶意SQL: {}", 
                                    joinPoint.getSignature().getName(), arg);
                            return ResultUtils.error(ErrorCode.PARAMS_ERROR, "请求参数包含非法字符");
                        }
                    } else if (arg instanceof List) {
                        // 检查列表中的字符串元素
                        List<?> list = (List<?>) arg;
                        for (Object item : list) {
                            if (item instanceof String && containsSqlInjection((String) item)) {
                                log.warn("SQL注入检测：{} 方法中的列表参数包含恶意SQL: {}", 
                                        joinPoint.getSignature().getName(), item);
                                return ResultUtils.error(ErrorCode.PARAMS_ERROR, "请求参数包含非法字符");
                            }
                        }
                    } else if (arg instanceof Object[]) {
                        // 检查数组中的字符串元素
                        Object[] array = (Object[]) arg;
                        for (Object item : array) {
                            if (item instanceof String && containsSqlInjection((String) item)) {
                                log.warn("SQL注入检测：{} 方法中的数组参数包含恶意SQL: {}", 
                                        joinPoint.getSignature().getName(), item);
                                return ResultUtils.error(ErrorCode.PARAMS_ERROR, "请求参数包含非法字符");
                            }
                        }
                    }
                    // 可以继续扩展其他类型的检查
                }
            }
        }
        // 执行原方法
        return joinPoint.proceed();
    }

    /**
     * 检测字符串是否包含SQL注入关键词
     */
    private boolean containsSqlInjection(String str) {
        if (!StringUtils.hasText(str)) {
            return false;
        }
        return SQL_INJECTION_PATTERN.matcher(str).find();
    }
}
