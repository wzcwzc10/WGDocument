package fun.wgfun.wgdocument.model.dto.knowledgebase;

import fun.wgfun.wgdocument.common.PageRequest;
import lombok.Data;
import lombok.EqualsAndHashCode;

import java.io.Serial;
import java.io.Serializable;

/**
 * 知识库查询请求
 */
@EqualsAndHashCode(callSuper = true)
@Data
public class KnowledgeBaseQueryRequest extends PageRequest implements Serializable {
    /**
     * 知识库ID
     */
    private Long id;

    /**
     * 知识库名称
     */
    private String name;

    /**
     * 知识库状态：0-正常，1-停用
     */
    private Integer status;

    /**
     * 创建用户ID
     */
    private Long userId;

    @Serial
    private static final long serialVersionUID = 1L;
}