package fun.wgfun.wgdocument.model.dto.document;

import lombok.Data;

import java.io.Serial;
import java.io.Serializable;

/**
 * 文档提问请求
 */
@Data
public class DocumentAskRequest implements Serializable {
    /**
     * 用户提问
     */
    private String question;

    /**
     * 文档ID（可选，指定从哪个文档获取答案）
     */
    private Long documentId;

    /**
     * 搜索结果数量（可选，默认5）
     */
    private Integer topK = 5;

    @Serial
    private static final long serialVersionUID = 1L;
}