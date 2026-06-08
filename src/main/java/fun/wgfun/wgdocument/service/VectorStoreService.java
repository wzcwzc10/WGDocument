package fun.wgfun.wgdocument.service;

import fun.wgfun.wgdocument.model.entity.Document;

import java.util.List;

/**
 * 向量存储服务
 */
public interface VectorStoreService {

    /**
     * 将指定文档的内容添加到向量数据库
     * @param document 包含解析后内容的文档实体
     * @return true表示向量索引创建成功，false表示失败
     */
    boolean addDocumentToVectorStore(Document document);

    /**
     * 从向量数据库中删除指定文档的所有向量记录
     * @param documentId 要删除的文档ID
     */
    void removeDocumentFromVectorStore(Long documentId);

    /**
     * 在向量存储中搜索相关文档
     * @param query 查询字符串
     * @param topK 返回结果数量
     * @return 相关文档列表
     */
    List<org.springframework.ai.document.Document> searchInVectorStore(String query, int topK);

    /**
     * 在向量存储中搜索相关文档，并按文档ID过滤
     * @param query 查询字符串
     * @param topK 返回结果数量
     * @param documentId 文档ID过滤器
     * @return 相关文档列表
     */
    List<org.springframework.ai.document.Document> searchInVectorStore(String query, int topK, Long documentId);

    /**
     * 在指定知识库中搜索相关文档
     * @param query 查询字符串
     * @param knowledgeBaseId 知识库ID
     * @param topK 返回结果数量
     * @return 相关文档列表
     */
    List<org.springframework.ai.document.Document> searchInKnowledgeBase(String query, Long knowledgeBaseId, int topK);

    /**
     * 在多个知识库中搜索相关文档
     * @param query 查询字符串
     * @param knowledgeBaseIds 知识库ID列表
     * @param topK 返回结果数量
     * @return 相关文档列表
     */
    List<org.springframework.ai.document.Document> searchInKnowledgeBases(String query, List<Long> knowledgeBaseIds, int topK);
}
