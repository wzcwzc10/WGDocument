package fun.wgfun.wgdocument.model.dto.knowledgebase;

import lombok.Data;

import java.io.Serial;
import java.io.Serializable;
import java.util.List;

/**
 * 知识库添加文档请求
 */
@Data
public class KnowledgeBaseDocumentAddRequest implements Serializable {
    /**
     * 知识库ID
     */
    private Long knowledgeBaseId;

    /**
     * 文档ID列表
     */
    private List<Long> documentIds;

    @Serial
    private static final long serialVersionUID = 1L;
}