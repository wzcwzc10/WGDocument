package fun.wgfun.wgdocument.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import fun.wgfun.wgdocument.model.entity.KnowledgeBaseDocument;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

/**
 * 知识库-文档关联表Mapper
 */
@Mapper
public interface KnowledgeBaseDocumentMapper extends BaseMapper<KnowledgeBaseDocument> {
    /**
     * 根据知识库ID查询关联的文档ID列表
     *
     * @param knowledgeBaseId 知识库ID
     * @return 文档ID列表
     */
    List<Long> selectDocumentIdsByKnowledgeBaseId(@Param("knowledgeBaseId") Long knowledgeBaseId);

    /**
     * 根据文档ID查询关联的知识库ID列表
     *
     * @param documentId 文档ID
     * @return 知识库ID列表
     */
    List<Long> selectKnowledgeBaseIdsByDocumentId(@Param("documentId") Long documentId);

    /**
     * 批量插入知识库-文档关联关系
     *
     * @param relations 关联关系列表
     * @return 插入成功数量
     */
    int batchInsert(@Param("relations") List<KnowledgeBaseDocument> relations);

    /**
     * 删除知识库中的文档
     *
     * @param knowledgeBaseId 知识库ID
     * @param documentId 文档ID
     * @return 删除成功数量
     */
    int deleteByKnowledgeBaseIdAndDocumentId(@Param("knowledgeBaseId") Long knowledgeBaseId, @Param("documentId") Long documentId);

    /**
     * 删除知识库中的所有文档
     *
     * @param knowledgeBaseId 知识库ID
     * @return 删除成功数量
     */
    int deleteByKnowledgeBaseId(@Param("knowledgeBaseId") Long knowledgeBaseId);

    /**
     * 删除文档在所有知识库中的关联
     *
     * @param documentId 文档ID
     * @return 删除成功数量
     */
    int deleteByDocumentId(@Param("documentId") Long documentId);
}