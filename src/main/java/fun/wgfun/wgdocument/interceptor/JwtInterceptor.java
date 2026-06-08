package fun.wgfun.wgdocument.interceptor;

import fun.wgfun.wgdocument.common.ErrorCode;
import fun.wgfun.wgdocument.exception.BusinessException;
import fun.wgfun.wgdocument.model.entity.User;
import fun.wgfun.wgdocument.service.UserService;
import fun.wgfun.wgdocument.util.JwtUtil;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.lang3.StringUtils;
import org.springframework.stereotype.Component;
import org.springframework.web.servlet.HandlerInterceptor;

import jakarta.annotation.Resource;

/**
 * JWT拦截器
 */
@Component
@Slf4j
public class JwtInterceptor implements HandlerInterceptor {

    @Resource
    private UserService userService;

    @Override
    public boolean preHandle(HttpServletRequest request, HttpServletResponse response, Object handler) throws Exception {
        String requestUri = request.getRequestURI();
        String requestMethod = request.getMethod();
        log.info("JWT拦截器处理请求: {} {}", requestMethod, requestUri);
        
        // 放行 OPTIONS 预检请求
        if ("OPTIONS".equalsIgnoreCase(request.getMethod())) {
            log.debug("OPTIONS预检请求，直接放行");
            return true;
        }
        
        // 从请求头中获取token
        String token = request.getHeader("Authorization");
        log.debug("请求头中的Authorization: {}", token != null ? "存在" : "不存在");
        
        // 检查token是否存在
        if (StringUtils.isBlank(token)) {
            log.warn("请求 {} {} 未携带token，用户未登录", requestMethod, requestUri);
            throw new BusinessException(ErrorCode.NOT_LOGIN, "用户未登录");
        }
        
        // 检查token格式
        if (!token.startsWith("Bearer ")) {
            log.warn("请求 {} {} token格式错误: {}", requestMethod, requestUri, token);
            throw new BusinessException(ErrorCode.NOT_LOGIN, "token格式错误");
        }
        
        // 提取token
        token = token.substring(7);
        
        // 验证token
        if (!JwtUtil.validateToken(token)) {
            log.warn("请求 {} {} token无效或已过期", requestMethod, requestUri);
            throw new BusinessException(ErrorCode.NOT_LOGIN, "token无效或已过期");
        }
        
        // 从token中获取用户ID
        Long userId = JwtUtil.getUserIdFromToken(token);
        log.debug("从token中解析出用户ID: {}", userId);
        
        // 获取用户信息
        User user = userService.getById(userId);
        if (user == null) {
            log.warn("请求 {} {} 用户不存在，用户ID: {}", requestMethod, requestUri, userId);
            throw new BusinessException(ErrorCode.NOT_LOGIN, "用户不存在");
        }
        
        // 检查用户状态
        if (userService.isBan(user)) {
            log.warn("请求 {} {} 账号已被封禁，用户ID: {}", requestMethod, requestUri, userId);
            throw new BusinessException(ErrorCode.ACCOUNT_BANNED, "账号已被封禁");
        }
        
        // 将用户信息设置到请求中，以便后续的处理
        request.setAttribute("user", user);
        log.info("请求 {} {} 认证成功，用户ID: {}", requestMethod, requestUri, userId);
        
        return true;
    }
}