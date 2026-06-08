package fun.wgfun.wgdocument.model.entity;

import com.baomidou.mybatisplus.annotation.*;
import lombok.Data;

import java.io.Serializable;
import java.util.Date;

/**
 * BI 文档类型统计表实体
 */
@TableName(value = "bi_document_type")
@Data
public class BiDocumentType implements Serializable {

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
     * 文件类型 (pdf, docx, txt, md)
     */
    private String fileType;

    /**
     * 累计数量
     */
    private Integer totalCount;

    /**
     * 新增数量
     */
    private Integer newCount;

    /**
     * 总大小 (字节)
     */
    private Long totalSize;

    /**
     * 平均大小 (字节)
     */
    private Long avgSize;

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
