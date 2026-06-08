package fun.wgfun.wgdocument.model.vo;

import com.fasterxml.jackson.annotation.JsonFormat;
import lombok.Data;

import java.io.Serial;
import java.io.Serializable;
import java.util.Date;

/**
 * 文档视图对象 (脱敏)
 */
@Data
public class DocumentVO implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    /**
     * id
     */
    private Long id;

    /**
     * 上传用户 id
     */
    private Long userId;

    /**
     * 文档分类ID
     */
    private Long categoryId;

    /**
     * 文档分类名称
     */
    private String categoryName;

    /**
     * 原始文件名
     */
    private String fileName;

    /**
     * 文档标题
     */
    private String title;

    /**
     * 文件路径
     */
    private String filePath;

    /**
     * 文件大小 (字节)
     */
    private Long fileSize;

    /**
     * 文件类型 (pdf, docx, txt, md)
     */
    private String fileType;

    /**
     * 解析状态 0-上传中 1-解析中 2-完成 3-失败
     */
    private Integer parseStatus;

    /**
     * 文档总字数
     */
    private Integer wordCount;

    /**
     * 解析后的文档内容
     */
    private String content;

    /**
     * AI生成的文档摘要
     */
    private String summary;

    /**
     * 自动提取的标签 (逗号分隔)
     */
    private String tags;

    /**
     * 创建时间
     */
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    private Date createTime;

    /**
     * 更新时间
     */
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    private Date updateTime;
}