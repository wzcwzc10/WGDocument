package fun.wgfun.wgdocument.model.entity;

import com.baomidou.mybatisplus.annotation.*;
import lombok.Data;

import java.util.Date;

/**
 * 文档元数据表
 * @TableName document
 */
@TableName(value ="document")
@Data
public class Document {
    /**
     * id
     */
    @TableId(type = IdType.AUTO)
    private Long id;

    // 解析状态常量定义
    public static final int PARSE_STATUS_WAITING = 0;   // 等待解析
    public static final int PARSE_STATUS_PARSING = 1;   // 解析中
    public static final int PARSE_STATUS_SUCCESS = 2;   // 解析完成
    public static final int PARSE_STATUS_FAILED = 3;    // 解析失败

    /**
     * 上传用户 ID
     */
    private Long userId;

    /**
     * 文档分类 ID
     */
    private Long categoryId;

    /**
     * 原始文件名
     */
    private String fileName;

    /**
     * 文档标题
     */
    private String title;

    /**
     * 文件存储路径 (OSS/本地)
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
    @TableField("parseStatus")
    private Integer parseStatus;

    /**
     * 文档总字数
     */
    private Integer wordCount;

    /**
     * 解析后的文档内容 (存储提取的文本)
     */
    @TableField(typeHandler = org.apache.ibatis.type.ClobTypeHandler.class)
    private String content;

    /**
     * AI 生成的文档摘要
     */
    private String summary;

    /**
     * 自动提取的标签 (逗号分隔)
     */
    private String tags;

    /**
     * 解析失败时的错误信息
     */
    private String errorMessage;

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