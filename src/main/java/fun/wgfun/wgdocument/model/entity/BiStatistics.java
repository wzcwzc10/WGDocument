package fun.wgfun.wgdocument.model.entity;

import com.baomidou.mybatisplus.annotation.*;
import lombok.Data;

import java.io.Serializable;
import java.math.BigDecimal;
import java.util.Date;

/**
 * BI 统计表实体
 */
@TableName(value = "bi_statistics")
@Data
public class BiStatistics implements Serializable {

    private static final long serialVersionUID = 1L;

    /**
     * id
     */
    @TableId(type = IdType.AUTO)
    private Long id;

    /**
     * 统计日期
     */
    private Date statDate;

    /**
     * 累计用户数
     */
    private Integer totalUsers;

    /**
     * 新增用户数
     */
    private Integer newUsers;

    /**
     * 活跃用户数
     */
    private Integer activeUsers;

    /**
     * 累计文档数
     */
    private Integer totalDocuments;

    /**
     * 新增文档数
     */
    private Integer newDocuments;

    /**
     * 累计问答数
     */
    private Integer totalQuestions;

    /**
     * 新增问答数
     */
    private Integer newQuestions;

    /**
     * 累计配额消耗次数
     */
    private Long totalQuotaUsage;

    /**
     * 新增配额消耗次数
     */
    private Long newQuotaUsage;

    /**
     * 累计信息提取次数
     */
    private Integer totalExtractions;

    /**
     * 新增信息提取次数
     */
    private Integer newExtractions;

    /**
     * 平均解析时长 (秒)
     */
    private BigDecimal avgParseTime;

    /**
     * 解析成功率 (%)
     */
    private BigDecimal successRate;

    /**
     * 创建时间
     */
    @TableField(fill = FieldFill.INSERT)
    private Date createTime;

    /**
     * 更新时间
     */
    @TableField(fill = FieldFill.INSERT_UPDATE)
    private Date updateTime;

    /**
     * 是否删除
     */
    @TableLogic
    private Integer isDelete;
}
