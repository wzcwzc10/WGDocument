package fun.wgfun.wgdocument.service;

import fun.wgfun.wgdocument.model.dto.document.DocumentAskRequest;
import java.util.List;
import java.util.Map;

/**
 * 智能问答服务
 */
public interface QuestionAnswerService {
    /**
     * 智能问答
     * @param askRequest 问答请求
     * @param userId 用户ID
     * @return 问答结果
     */
    Map<String, Object> answerQuestion(DocumentAskRequest askRequest, Long userId);

    /**
     * 带上下文的智能问答
     * @param askRequest 问答请求
     * @param context 上下文信息
     * @param userId 用户ID
     * @return 问答结果
     */
    Map<String, Object> answerQuestionWithContext(DocumentAskRequest askRequest, String context, Long userId);

    /**
     * 提取关键信息
     * @param documentId 文档ID
     * @param templateType 模板类型
     * @param userId 用户ID
     * @return 提取结果
     */
    Map<String, Object> extractInformation(Long documentId, String templateType, Long userId);

    /**
     * 基于知识库的智能问答
     * @param knowledgeBaseId 知识库ID
     * @param question 问题
     * @param topK 相关文档数量
     * @param userId 用户ID
     * @return 问答结果
     */
    Map<String, Object> answerQuestionInKnowledgeBase(Long knowledgeBaseId, String question, Integer topK, Long userId);

    /**
     * 基于多个知识库的智能问答
     * @param knowledgeBaseIds 知识库ID列表
     * @param question 问题
     * @param topK 相关文档数量
     * @param userId 用户ID
     * @return 问答结果
     */
    Map<String, Object> answerQuestionInKnowledgeBases(List<Long> knowledgeBaseIds, String question, Integer topK, Long userId);
}