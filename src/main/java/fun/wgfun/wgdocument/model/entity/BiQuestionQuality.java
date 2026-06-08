package fun.wgfun.wgdocument.model.entity;

import com.baomidou.mybatisplus.annotation.*;
import lombok.Data;

import java.io.Serializable;
import java.math.BigDecimal;
import java.util.Date;

/**
 * BI 问答质量统计表实体
 */
@TableName(value = "bi_question_quality")
@Data
public class BiQuestionQuality implements Serializable {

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
     * 关联文档 ID (0 表示汇总)
     */
    private Long documentId;

    /**
     * 问题数量
     */
    private Integer questionCount;

    /**
     * 平均 Token 消耗
     */
    private Integer avgTokenUsage;

    /**
     * 平均回答长度
     */
    private Integer avgAnswerLength;

    /**
     * 平均响应时间 (秒)
     */
    private BigDecimal avgResponseTime;

    /**
     * 满意度 (%)
     */
    private BigDecimal satisfactionRate;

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
