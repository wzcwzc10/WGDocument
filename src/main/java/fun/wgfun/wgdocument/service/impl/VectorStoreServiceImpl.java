package fun.wgfun.wgdocument.service.impl;

import fun.wgfun.wgdocument.model.entity.Document;
import fun.wgfun.wgdocument.service.KnowledgeBaseService;
import fun.wgfun.wgdocument.service.VectorStoreService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.ai.vectorstore.SearchRequest;
import org.springframework.ai.vectorstore.VectorStore;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;

import jakarta.annotation.Resource;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * 向量存储服务实现 (遵循Spring AI官方文档)
 */
@Service
@Slf4j
public class VectorStoreServiceImpl implements VectorStoreService {

    private final VectorStore vectorStore; // 自动注入，实际是 PgVectorStore
    private final JdbcTemplate jdbcTemplate; // 用于原生 SQL 操作，专门连接 PostgreSQL 数据库

    @Resource
    private KnowledgeBaseService knowledgeBaseService;

    // 通过构造函数注入，使用@Qualifier指定Bean名称
    public VectorStoreServiceImpl(
            @Qualifier("pgVectorStore") VectorStore vectorStore,
            @Qualifier("pgVectorJdbcTemplate") JdbcTemplate jdbcTemplate) {
        this.vectorStore = vectorStore;
        this.jdbcTemplate = jdbcTemplate;
    }

    @Override
    public boolean addDocumentToVectorStore(Document document) {
        Long documentId = document.getId();
        String content = document.getContent();
        String source = document.getFilePath();

        if (content == null || content.isBlank()) {
            log.warn("文档内容为空，无法向量化，文档 ID: {}", documentId);
            return false;
        }

        log.info("开始将文档向量化并存入 PGVector，ID: {}, 内容长度：{}", documentId, content.length());

        try {
            // 1. 对文档内容进行分块，避免超过 Embedding 模型的 token 限制
            List<String> chunks = splitDocumentIntoChunks(content);
            log.info("文档被分割为 {} 个块", chunks.size());

            // 2. 分批创建和添加向量，每批处理一定数量的块，减少内存占用
            int batchSize = 10; // 每批处理10个向量块
            int totalChunks = chunks.size();
            
            for (int i = 0; i < totalChunks; i += batchSize) {
                int endIndex = Math.min(i + batchSize, totalChunks);
                List<String> batchChunks = chunks.subList(i, endIndex);
                
                // 创建当前批次的 Spring AI Document 列表
                List<org.springframework.ai.document.Document> aiDocs = new ArrayList<>(batchChunks.size());
                for (int j = 0; j < batchChunks.size(); j++) {
                    String chunk = batchChunks.get(j);
                    int globalIndex = i + j;
                    Map<String, Object> metadata = Map.of(
                            "document_id", documentId.toString(),
                            "source", source,
                            "chunk_index", globalIndex,
                            "total_chunks", totalChunks
                    );
                    aiDocs.add(new org.springframework.ai.document.Document(chunk, metadata));
                }

                // 3. 批量添加当前批次到向量数据库
                vectorStore.add(aiDocs);
                
                log.info("文档向量化并存储成功，ID: {}, 批次 {}-{}/{}, 共 {} 个向量块", 
                        documentId, i+1, endIndex, totalChunks, aiDocs.size());
            }

            log.info("文档向量化并存储完成，ID: {}, 共 {} 个向量块", documentId, totalChunks);
            return true;
        } catch (Exception e) {
            log.error("将文档添加到向量数据库时失败，ID: {}, 错误信息：{}", documentId, e.getMessage(), e);
            return false;
        }
    }

    /**
     * 将长文档分割成多个块，每个块的大小适合 Embedding 模型处理
     * 优化配置：增大分块大小，减少总块数，降低内存占用
     */
    private List<String> splitDocumentIntoChunks(String content) {
        List<String> chunks = new ArrayList<>();
        
        if (content == null || content.isEmpty()) {
            return chunks;
        }

        // 优化：增大分块大小，减少总块数，降低内存占用
        int chunkSize = 1200; // 每块大约 1200 个字符（约 600-800 tokens）
        int overlap = 200;   // 块之间重叠 200 个字符，保持上下文连贯性
        
        // 如果文档本身就很小，直接返回
        if (content.length() <= chunkSize) {
            chunks.add(content);
            return chunks;
        }

        // 按段落分割，尽量保持语义完整性
        String[] paragraphs = content.split("\\n\\s*\\n");
        StringBuilder currentChunk = new StringBuilder();
        
        for (String paragraph : paragraphs) {
            String trimmedParagraph = paragraph.trim();
            if (trimmedParagraph.isEmpty()) {
                continue;
            }
            
            // 如果当前段落加到现有块中会超出限制
            if (currentChunk.length() + trimmedParagraph.length() > chunkSize) {
                // 如果当前块已经有内容，先保存
                if (currentChunk.length() > 0) {
                    chunks.add(currentChunk.toString());
                    currentChunk = new StringBuilder();
                }
                
                // 如果单个段落本身就很长，需要进一步分割
                if (trimmedParagraph.length() > chunkSize) {
                    chunks.addAll(splitLongText(trimmedParagraph, chunkSize, overlap));
                } else {
                    currentChunk.append(trimmedParagraph);
                }
            } else {
                if (currentChunk.length() > 0) {
                    currentChunk.append("\n\n");
                }
                currentChunk.append(trimmedParagraph);
            }
        }
        
        // 添加最后一个块
        if (currentChunk.length() > 0) {
            chunks.add(currentChunk.toString());
        }
        
        log.info("文档分块完成，原内容长度: {}, 分块大小: {}, 重叠大小: {}, 总块数: {}", 
                content.length(), chunkSize, overlap, chunks.size());
        
        return chunks;
    }

    /**
     * 分割超长文本（例如单个很长的段落）
     */
    private List<String> splitLongText(String text, int chunkSize, int overlap) {
        List<String> chunks = new ArrayList<>();
        int start = 0;
        
        while (start < text.length()) {
            int end = Math.min(start + chunkSize, text.length());
            
            if (end < text.length()) {
                int lastSentenceEnd = -1;
                for (char c : new char[]{'.', '!', '?', ';', ',', '。', '！', '？', '；', ','}) {
                    int pos = text.lastIndexOf(c, end - 1);
                    if (pos > start && pos > lastSentenceEnd) {
                        lastSentenceEnd = pos;
                    }
                }
                
                if (lastSentenceEnd > start) {
                    end = lastSentenceEnd + 1;
                }
            }
            
            String chunk = text.substring(start, end).trim();
            if (!chunk.isEmpty()) {
                chunks.add(chunk);
            }
            
            start = end;
            
            if (start >= text.length()) {
                break;
            }
        }
        
        return chunks;
    }

    @Override
    public void removeDocumentFromVectorStore(Long documentId) {
        try {
            log.info("尝试从向量数据库删除文档，ID: {}", documentId);
            
            // 使用原生 SQL 删除向量记录
            // PGVector 默认表名为 vector_store，但可能根据配置有所不同
            String sql = "DELETE FROM vector_store WHERE metadata->>'document_id' = ?";
            int rowsAffected = jdbcTemplate.update(sql, documentId.toString());
            
            if (rowsAffected > 0) {
                log.info("成功从向量数据库删除文档，ID: {}, 影响行数：{}", documentId, rowsAffected);
            } else {
                log.warn("未找到要删除的文档，ID: {}", documentId);
            }
        } catch (Exception e) {
            log.error("从向量数据库删除文档失败，ID: {}", documentId, e);
            throw new RuntimeException("删除向量存储记录失败", e);
        }
    }

    // 添加一个用于测试检索的方法
    public List<org.springframework.ai.document.Document> searchInVectorStore(String query, int topK) {
        try {
            var request = SearchRequest.builder()
                    .query(query)
                    .topK(topK)
                    .build();
            return vectorStore.similaritySearch(request);
        } catch (Exception e) {
            log.error("向量数据库检索失败", e);
            return List.of();
        }
    }

    // 添加一个支持按文档ID过滤的检索方法
    public List<org.springframework.ai.document.Document> searchInVectorStore(String query, int topK, Long documentId) {
        try {
            long startTime = System.currentTimeMillis();
            log.info("开始搜索向量数据库，查询: {}, topK: {}, documentId: {}", query, topK, documentId);
            
            // 如果documentId为null，直接使用Spring AI的搜索，不进行过滤
            if (documentId == null) {
                log.info("documentId为null，不进行文档过滤，直接搜索所有文档");
                SearchRequest request = SearchRequest.builder()
                        .query(query)
                        .topK(topK)
                        .build();
                var results = vectorStore.similaritySearch(request);
                long endTime = System.currentTimeMillis();
                log.info("向量搜索完成，找到 {} 条结果，耗时: {}ms", results.size(), endTime - startTime);
                return results;
            }
            
            // 当指定了documentId时，直接返回该文档的向量记录，确保返回的是指定文档的内容
            log.info("指定了documentId，直接返回该文档的向量记录");
            String selectSql = "SELECT content, metadata FROM vector_store WHERE metadata->>'document_id' = ? LIMIT ?";
            List<org.springframework.ai.document.Document> results = jdbcTemplate.query(selectSql, 
                    new Object[]{documentId.toString(), topK}, 
                    (rs, rowNum) -> {
                        String content = rs.getString("content");
                        // 使用数据库中的metadata JSON字符串，解析为Map
                        String metadataJson = rs.getString("metadata");
                        // 简单处理，实际项目中应该使用JSON库解析
                        Map<String, Object> metadata = new HashMap<>();
                        metadata.put("document_id", documentId.toString());
                        return new org.springframework.ai.document.Document(content, metadata);
                    });
            
            long endTime = System.currentTimeMillis();
            log.info("直接JDBC查询返回 {} 条该文档的向量记录，耗时: {}ms", results.size(), endTime - startTime);
            return results;
        } catch (Exception e) {
            long endTime = System.currentTimeMillis();
            log.error("向量数据库检索失败，异常信息: {}, 耗时: {}ms", e.getMessage(), endTime - System.currentTimeMillis(), e);
            // 记录完整的异常堆栈
            log.error("异常堆栈:", e);
            
            return List.of();
        }
    }

    @Override
    public List<org.springframework.ai.document.Document> searchInKnowledgeBase(String query, Long knowledgeBaseId, int topK) {
        try {
            long startTime = System.currentTimeMillis();
            log.info("开始在知识库中搜索，知识库ID: {}, 查询: {}, topK: {}", knowledgeBaseId, query, topK);

            // 获取知识库中的文档ID列表
            List<Long> documentIds = knowledgeBaseService.getDocumentsInKnowledgeBase(knowledgeBaseId);
            if (documentIds.isEmpty()) {
                log.info("知识库中没有文档，知识库ID: {}", knowledgeBaseId);
                return List.of();
            }

            log.info("知识库中文档数量: {}, 知识库ID: {}", documentIds.size(), knowledgeBaseId);

            // 构建SQL查询，在指定文档中搜索
            StringBuilder sqlBuilder = new StringBuilder();
            sqlBuilder.append("SELECT content, metadata FROM vector_store WHERE metadata->>'document_id' IN (");
            for (int i = 0; i < documentIds.size(); i++) {
                if (i > 0) {
                    sqlBuilder.append(", ");
                }
                sqlBuilder.append("?");
            }
            sqlBuilder.append(") LIMIT ?");

            // 构建参数数组
            Object[] params = new Object[documentIds.size() + 1];
            for (int i = 0; i < documentIds.size(); i++) {
                params[i] = documentIds.get(i).toString();
            }
            params[documentIds.size()] = topK;

            // 执行查询
            List<org.springframework.ai.document.Document> results = jdbcTemplate.query(sqlBuilder.toString(), params, 
                    (rs, rowNum) -> {
                        String content = rs.getString("content");
                        String metadataJson = rs.getString("metadata");
                        Map<String, Object> metadata = new HashMap<>();
                        // 解析metadataJson，这里简化处理
                        metadata.put("knowledge_base_id", knowledgeBaseId);
                        return new org.springframework.ai.document.Document(content, metadata);
                    });

            long endTime = System.currentTimeMillis();
            log.info("知识库搜索完成，找到 {} 条结果，耗时: {}ms", results.size(), endTime - startTime);
            return results;
        } catch (Exception e) {
            long endTime = System.currentTimeMillis();
            log.error("知识库搜索失败，异常信息: {}, 耗时: {}ms", e.getMessage(), endTime - System.currentTimeMillis(), e);
            log.error("异常堆栈:", e);
            return List.of();
        }
    }

    @Override
    public List<org.springframework.ai.document.Document> searchInKnowledgeBases(String query, List<Long> knowledgeBaseIds, int topK) {
        try {
            long startTime = System.currentTimeMillis();
            log.info("开始在多个知识库中搜索，知识库数量: {}, 查询: {}, topK: {}", knowledgeBaseIds.size(), query, topK);

            // 收集所有知识库中的文档ID
            List<Long> allDocumentIds = new ArrayList<>();
            for (Long knowledgeBaseId : knowledgeBaseIds) {
                List<Long> documentIds = knowledgeBaseService.getDocumentsInKnowledgeBase(knowledgeBaseId);
                allDocumentIds.addAll(documentIds);
            }

            if (allDocumentIds.isEmpty()) {
                log.info("所有知识库中都没有文档");
                return List.of();
            }

            log.info("所有知识库中文档总数: {}", allDocumentIds.size());

            // 构建SQL查询，在所有文档中搜索
            StringBuilder sqlBuilder = new StringBuilder();
            sqlBuilder.append("SELECT content, metadata FROM vector_store WHERE metadata->>'document_id' IN (");
            for (int i = 0; i < allDocumentIds.size(); i++) {
                if (i > 0) {
                    sqlBuilder.append(", ");
                }
                sqlBuilder.append("?");
            }
            sqlBuilder.append(") LIMIT ?");

            // 构建参数数组
            Object[] params = new Object[allDocumentIds.size() + 1];
            for (int i = 0; i < allDocumentIds.size(); i++) {
                params[i] = allDocumentIds.get(i).toString();
            }
            params[allDocumentIds.size()] = topK;

            // 执行查询
            List<org.springframework.ai.document.Document> results = jdbcTemplate.query(sqlBuilder.toString(), params, 
                    (rs, rowNum) -> {
                        String content = rs.getString("content");
                        String metadataJson = rs.getString("metadata");
                        Map<String, Object> metadata = new HashMap<>();
                        // 解析metadataJson，这里简化处理
                        return new org.springframework.ai.document.Document(content, metadata);
                    });

            long endTime = System.currentTimeMillis();
            log.info("多知识库搜索完成，找到 {} 条结果，耗时: {}ms", results.size(), endTime - startTime);
            return results;
        } catch (Exception e) {
            long endTime = System.currentTimeMillis();
            log.error("多知识库搜索失败，异常信息: {}, 耗时: {}ms", e.getMessage(), endTime - System.currentTimeMillis(), e);
            log.error("异常堆栈:", e);
            return List.of();
        }
    }
}