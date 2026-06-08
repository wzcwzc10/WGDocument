package fun.wgfun.wgdocument.model.entity;

import com.baomidou.mybatisplus.annotation.*;
import lombok.Data;

import java.util.Date;

/**
 * 图片元数据表
 * @TableName image
 */
@TableName(value = "image")
@Data
public class Image {
    /**
     * id
     */
    @TableId(type = IdType.AUTO)
    private Long id;

    /**
     * 上传用户 ID
     */
    private Long userId;

    /**
     * 原始文件名
     */
    private String fileName;

    /**
     * 图片标题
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
     * 文件类型 (jpg, png, gif, webp)
     */
    private String fileType;

    /**
     * 图片宽度
     */
    private Integer width;

    /**
     * 图片高度
     */
    private Integer height;

    /**
     * 压缩状态 0-未压缩 1-压缩中 2-压缩完成 3-压缩失败
     */
    @TableField("compressStatus")
    private Integer compressStatus;

    /**
     * 压缩后的文件路径
     */
    @TableField("compressFilePath")
    private String compressFilePath;

    /**
     * 压缩后的文件大小
     */
    @TableField("compressFileSize")
    private Long compressFileSize;

    /**
     * 压缩后的宽度
     */
    @TableField("compressWidth")
    private Integer compressWidth;

    /**
     * 压缩后的高度
     */
    @TableField("compressHeight")
    private Integer compressHeight;

    /**
     * 生成的引用URL
     */
    private String referenceUrl;

    /**
     * 自动提取的标签 (逗号分隔)
     */
    private String tags;

    /**
     * 压缩失败时的错误信息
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