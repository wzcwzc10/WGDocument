package fun.wgfun.wgdocument.service;

import fun.wgfun.wgdocument.model.entity.Document;

import java.util.List;

/**
 * 文档解析服务
 */
public interface DocumentParseService {
    /**
     * 解析单个文档
     * @param document 文档实体
     */
    void parseDocument(Document document);

    /**
     * 批量解析文档
     * @param documents 文档列表
     */
    void batchParseDocuments(List<Document> documents);

    /**
     * 触发批量解析任务
     */
    void triggerBatchParse();
}