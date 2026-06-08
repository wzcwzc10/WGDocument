package fun.wgfun.wgdocument.config;

import org.springframework.context.annotation.Configuration;
import org.springframework.web.servlet.config.annotation.CorsRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;


/**
 * 全局跨域配置
 */
@Configuration
public class CorsConfig implements WebMvcConfigurer {

    @Override
    public void addCorsMappings(CorsRegistry registry) {
        registry.addMapping("/**")
                // 允许发送 Cookie (必须为 true)
                .allowCredentials(true)
                // 当 allowCredentials(true) 时，allowedOrigins 不能设置为 "*"
                // 必须使用 allowedOriginPatterns 设置为 "*" 或者明确指定域名
                // 这里为了开发方便，先使用 patterns 允许所有，生产环境建议指定具体域名
                .allowedOriginPatterns("*")
                //.allowedOriginPatterns("http://43.139.244.252:5173", "http://43.139.244.252:8000")
                .allowedMethods("GET", "POST", "PUT", "DELETE", "OPTIONS")
                .allowedHeaders("*")
                .exposedHeaders("*");
    }
}