package fun.wgfun.wgdocument.job;

import fun.wgfun.wgdocument.service.DocumentParseService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import jakarta.annotation.Resource;

/**
 * 文档同步定时任务
 */
@Component
@Slf4j
public class DocumentSyncJob {

    @Resource
    private DocumentParseService documentParseService;

    /**
     * 每30秒执行一次，检查并处理等待解析的文档
     */
    @Scheduled(fixedRate = 30 * 1000) // 30秒
    public void run() {
        log.info("文档解析任务开始执行...");
        documentParseService.triggerBatchParse();
        log.info("文档解析任务执行完毕。");
    }
}