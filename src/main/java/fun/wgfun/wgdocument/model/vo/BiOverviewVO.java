package fun.wgfun.wgdocument.model.vo;

import lombok.Data;

import java.io.Serial;
import java.io.Serializable;
import java.math.BigDecimal;

/**
 * BI 概览数据 VO
 */
@Data
public class BiOverviewVO implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    /**
     * 总用户数
     */
    private Integer totalUsers;

    /**
     * 总文档数
     */
    private Integer totalDocuments;

    /**
     * 总问答数
     */
    private Integer totalQuestions;

    /**
     * 总配额消耗次数
     */
    private Long totalQuotaUsage;

    /**
     * 今日新增用户
     */
    private Integer todayNewUsers;

    /**
     * 今日新增文档
     */
    private Integer todayNewDocuments;

    /**
     * 今日新增问答
     */
    private Integer todayNewQuestions;

    /**
     * 今日配额消耗
     */
    private Long todayQuotaUsage;

    /**
     * 活跃用户数 (近 7 天)
     */
    private Integer activeUsers;

    /**
     * 文档解析成功率
     */
    private BigDecimal successRate;

    /**
     * 平均解析时长 (秒)
     */
    private BigDecimal avgParseTime;
}
