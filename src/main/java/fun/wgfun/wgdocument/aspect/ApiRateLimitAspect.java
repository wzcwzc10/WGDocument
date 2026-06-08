package fun.wgfun.wgdocument.aspect;

import fun.wgfun.wgdocument.common.ErrorCode;
import fun.wgfun.wgdocument.common.ResultUtils;
import jakarta.servlet.http.HttpServletRequest;
import lombok.extern.slf4j.Slf4j;
import org.aspectj.lang.ProceedingJoinPoint;
import org.aspectj.lang.annotation.Around;
import org.aspectj.lang.annotation.Aspect;
import org.aspectj.lang.annotation.Pointcut;
import org.springframework.stereotype.Component;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * API限流切面
 * 实现基于IP和接口的简单限流
 */
@Aspect
@Component
@Slf4j
public class ApiRateLimitAspect {

    /**
     * 限流配置：每分钟请求数
     */
    private static final int REQUEST_LIMIT_PER_MINUTE = 60;

    /**
     * 存储请求计数，key为ip+uri，value为请求时间戳列表
     */
    private final Map<String, ConcurrentHashMap<Long, Integer>> requestMap = new ConcurrentHashMap<>();

    /**
     * 定义切点：所有Controller中的方法
     */
    @Pointcut("execution(* fun.wgfun.wgdocument.controller.*.*(..))")
    public void apiPointcut() {
    }

    /**
     * 环绕通知，实现API限流
     */
    @Around("apiPointcut()")
    public Object aroundApi(ProceedingJoinPoint joinPoint) throws Throwable {
        // 获取当前请求信息
        ServletRequestAttributes attributes = (ServletRequestAttributes) RequestContextHolder.getRequestAttributes();
        if (attributes == null) {
            return joinPoint.proceed();
        }
        HttpServletRequest request = attributes.getRequest();
        String ip = getClientIp(request);
        String uri = request.getRequestURI();
        String key = ip + ":" + uri;

        // 清理过期请求记录
        cleanExpiredRequests(key);

        // 检查请求是否超过限制
        ConcurrentHashMap<Long, Integer> timeMap = requestMap.computeIfAbsent(key, k -> new ConcurrentHashMap<>());
        long currentTime = System.currentTimeMillis() / (60 * 1000); // 当前分钟
        int count = timeMap.getOrDefault(currentTime, 0);

        if (count >= REQUEST_LIMIT_PER_MINUTE) {
            log.warn("API限流触发，IP: {}, URI: {}, 计数: {}", ip, uri, count);
            return ResultUtils.error(ErrorCode.TOO_MANY_REQUESTS, "请求过于频繁，请稍后重试");
        }

        // 记录请求
        timeMap.put(currentTime, count + 1);

        // 执行原方法
        return joinPoint.proceed();
    }

    /**
     * 清理过期的请求记录
     */
    private void cleanExpiredRequests(String key) {
        ConcurrentHashMap<Long, Integer> timeMap = requestMap.get(key);
        if (timeMap == null) {
            return;
        }
        long currentTime = System.currentTimeMillis() / (60 * 1000);
        timeMap.keySet().removeIf(time -> time < currentTime - 1); // 只保留当前分钟和上一分钟的记录
    }

    /**
     * 获取客户端真实IP
     */
    private String getClientIp(HttpServletRequest request) {
        String ip = request.getHeader("X-Forwarded-For");
        if (ip == null || ip.isEmpty() || "unknown".equalsIgnoreCase(ip)) {
            ip = request.getHeader("Proxy-Client-IP");
        }
        if (ip == null || ip.isEmpty() || "unknown".equalsIgnoreCase(ip)) {
            ip = request.getHeader("WL-Proxy-Client-IP");
        }
        if (ip == null || ip.isEmpty() || "unknown".equalsIgnoreCase(ip)) {
            ip = request.getRemoteAddr();
        }
        // 处理多个IP的情况，取第一个
        if (ip != null && ip.contains(",")) {
            ip = ip.split(",")[0].trim();
        }
        return ip;
    }
}
