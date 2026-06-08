package fun.wgfun.wgdocument.model.dto.knowledgebase;

import lombok.Data;

import java.io.Serial;
import java.io.Serializable;

/**
 * 知识库更新请求
 */
@Data
public class KnowledgeBaseUpdateRequest implements Serializable {
    /**
     * 知识库ID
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
     * 知识库状态：0-正常，1-停用
     */
    private Integer status;

    @Serial
    private static final long serialVersionUID = 1L;
}