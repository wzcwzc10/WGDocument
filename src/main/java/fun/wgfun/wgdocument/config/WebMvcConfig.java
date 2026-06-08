package fun.wgfun.wgdocument.config;

import fun.wgfun.wgdocument.interceptor.JwtInterceptor;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.servlet.config.annotation.InterceptorRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

import jakarta.annotation.Resource;

/**
 * Web MVC配置
 */
@Configuration
public class WebMvcConfig implements WebMvcConfigurer {

    @Resource
    private JwtInterceptor jwtInterceptor;

    @Override
    public void addInterceptors(InterceptorRegistry registry) {
        // 添加JWT拦截器
        registry.addInterceptor(jwtInterceptor)
                // 拦截所有请求，除了登录、注册等不需要认证的接口
                .addPathPatterns("/api/**")
                .excludePathPatterns(
                        "/api/user/login",
                        "/api/user/register",
                        "/api/user/list/page/vo",
                        "/api/document/list",
                        "/api/document/detail",
                        "/api/document/my/list/page",
                        "/api/document/admin/list/page",
                        "/knowledgebase/list",
                        "/knowledgebase/detail",
                        "/knowledgebase/documents",
                        "/api/notice/list",
                        "/api/search/**"
                );
    }
}