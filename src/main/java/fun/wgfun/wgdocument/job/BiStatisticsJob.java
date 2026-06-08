package fun.wgfun.wgdocument.job;

import fun.wgfun.wgdocument.service.BiService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import jakarta.annotation.Resource;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;

/**
 * BI 统计定时任务
 */
@Component
@Slf4j
public class BiStatisticsJob {

    @Resource
    private BiService biService;

    private static final DateTimeFormatter DATE_FORMATTER = DateTimeFormatter.ofPattern("yyyy-MM-dd");

    /**
     * 每日凌晨 1 点执行前一天的统计任务
     * Cron 表达式：秒 分 时 日 月 周
     */
    @Scheduled(cron = "0 0 1 * * ?")
    public void dailyStatisticsTask() {
        log.info("开始执行每日 BI 统计任务");
        
        try {
            // 统计昨天的数据
            String yesterday = LocalDate.now().minusDays(1).format(DATE_FORMATTER);
            biService.runStatisticsTask(yesterday);
            log.info("每日 BI 统计任务执行完成，统计日期：{}", yesterday);
        } catch (Exception e) {
            log.error("每日 BI 统计任务执行失败", e);
        }
    }

    /**
     * 每小时执行一次当前小时的增量统计
     */
    @Scheduled(cron = "0 0 * * * ?")
    public void hourlyStatisticsTask() {
        log.info("开始执行每小时 BI 统计任务");
        
        try {
            // 统计今天的数据
            String today = LocalDate.now().format(DATE_FORMATTER);
            biService.runStatisticsTask(today);
            log.info("每小时 BI 统计任务执行完成，统计日期：{}", today);
        } catch (Exception e) {
            log.error("每小时 BI 统计任务执行失败", e);
        }
    }
}
