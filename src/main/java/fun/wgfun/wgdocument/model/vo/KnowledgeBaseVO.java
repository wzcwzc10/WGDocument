package fun.wgfun.wgdocument.model.vo;

import lombok.Data;

import java.util.Date;

/**
 * 知识库VO
 */
@Data
public class KnowledgeBaseVO {
    /**
     * id
     */
    private Long id;

    /**
     * 知识库名称
     */
    private String name;

    /**
     * 知识库描述
     */
    private String description;

    /**
     * 创建用户ID
     */
    private Long userId;

    /**
     * 创建用户名
     */
    private String userName;

    /**
     * 知识库状态：0-正常，1-停用
     */
    private Integer status;

    /**
     * 文档数量
     */
    private Integer documentCount;

    /**
     * 创建时间
     */
    private Date createTime;

    /**
     * 更新时间
     */
    private Date updateTime;
}