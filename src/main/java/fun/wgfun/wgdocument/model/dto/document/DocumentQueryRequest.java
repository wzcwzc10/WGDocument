package fun.wgfun.wgdocument.model.dto.document;

import fun.wgfun.wgdocument.common.PageRequest;
import lombok.Data;
import lombok.EqualsAndHashCode;

import java.io.Serial;
import java.io.Serializable;

/**
 * 查询文档请求
 */
@EqualsAndHashCode(callSuper = true)
@Data
public class DocumentQueryRequest extends PageRequest implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;
    private Long id;
    private String fileName;
    private String fileType;
    private Integer parseStatus;
    private Long userId;
    private Long categoryId;

    // 可以根据需要添加更多查询字段
}