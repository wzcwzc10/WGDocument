package fun.wgfun.wgdocument.model.vo;

import lombok.Data;

import java.io.Serial;
import java.io.Serializable;

/**
 * 普通用户版 BI 概览数据 VO
 * 仅显示用户自己的数据
 */
@Data
public class BiUserOverviewVO implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    /**
     * 用户总文档数
     */
    private Integer totalDocuments;

    /**
     * 用户总问答数
     */
    private Integer totalQuestions;

    /**
     * 用户总配额消耗次数
     */
    private Long totalQuotaUsage;

    /**
     * 今日文档数
     */
    private Integer todayDocuments;

    /**
     * 今日问答数
     */
    private Integer todayQuestions;

    /**
     * 今日配额消耗
     */
    private Long todayQuotaUsage;

    /**
     * 用户剩余配额
     */
    private Integer remainingQuota;

    /**
     * 用户总配额
     */
    private Integer totalQuota;
}