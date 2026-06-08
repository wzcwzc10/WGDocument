package fun.wgfun.wgdocument;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.context.annotation.EnableAspectJAutoProxy;
import org.springframework.scheduling.annotation.EnableAsync;
import org.springframework.scheduling.annotation.EnableScheduling;

@SpringBootApplication(scanBasePackages = "fun.wgfun.wgdocument")
@EnableScheduling // 启用定时任务
@EnableAsync // 启用异步任务
@EnableAspectJAutoProxy(proxyTargetClass = true, exposeProxy = true)
public class WgDocumentApplication {

    public static void main(String[] args) {
        SpringApplication.run(WgDocumentApplication.class, args);
    }

}
