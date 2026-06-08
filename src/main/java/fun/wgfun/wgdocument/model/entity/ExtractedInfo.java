package fun.wgfun.wgdocument.model.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableLogic;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.math.BigDecimal;
import java.util.Date;

/**
 * 关键信息提取结果表
 * @TableName extracted_info
 */
@TableName(value ="extracted_info")
@Data
public class ExtractedInfo {
    /**
     * id
     */
    @TableId(type = IdType.AUTO)
    private Long id;

    /**
     * 关联文档ID
     */
    private Long documentId;

    /**
     * 用户ID
     */
    private Long userId;

    /**
     * 提取字段名 (如: contractAmount)
     */
    private String fieldName;

    /**
     * 提取的值
     */
    private String fieldValue;

    /**
     * AI置信度 (0-100)
     */
    private BigDecimal confidence;

    /**
     * 原文片段
     */
    private String originalText;

    /**
     * 创建时间
     */
    private Date createTime;

    /**
     * 更新时间
     */
    private Date updateTime;

    /**
     * 是否删除
     */
    @TableLogic
    private Integer isDelete;
}