package fun.wgfun.wgdocument.service.impl;

import fun.wgfun.wgdocument.model.dto.document.DocumentAskRequest;
import fun.wgfun.wgdocument.model.entity.ChatRecord;
import fun.wgfun.wgdocument.model.entity.Document;
import fun.wgfun.wgdocument.model.entity.ExtractedInfo;
import fun.wgfun.wgdocument.service.ChatRecordService;
import fun.wgfun.wgdocument.service.DocumentService;
import fun.wgfun.wgdocument.service.ExtractedInfoService;
import fun.wgfun.wgdocument.service.QuestionAnswerService;
import fun.wgfun.wgdocument.service.VectorStoreService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.ai.chat.messages.Message;
import org.springframework.ai.chat.messages.SystemMessage;
import org.springframework.ai.chat.messages.UserMessage;
import org.springframework.ai.chat.model.ChatModel;
import org.springframework.ai.chat.prompt.Prompt;
import org.springframework.ai.chat.prompt.PromptTemplate;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

/**
 * 智能问答服务实现
 */
@Service
@Slf4j
@RequiredArgsConstructor
public class QuestionAnswerServiceImpl implements QuestionAnswerService {

    private final VectorStoreService vectorStoreService;
    private final ChatModel dashscopeChatModel;
    private final DocumentService documentService;
    private final ChatRecordService chatRecordService;
    private final ExtractedInfoService extractedInfoService;

    @Override
    public Map<String, Object> answerQuestion(DocumentAskRequest askRequest, Long userId) {
        long startTime = System.currentTimeMillis();
        String question = askRequest.getQuestion().trim();
        Integer topK = askRequest.getTopK() != null ? askRequest.getTopK() : 5;
        Long documentId = askRequest.getDocumentId();

        log.info("用户 {} 提问: {}", userId, question);
        log.info("提问参数: documentId={}, topK={}", documentId, topK);

        try {
            // 1. 查询向量数据库，获取相关文档片段
            log.info("开始查询向量数据库");
            List<org.springframework.ai.document.Document> relevantDocs = vectorStoreService.searchInVectorStore(question, topK, documentId);
            log.info("找到相关文档片段: {}", relevantDocs.size());
            
            // 只打印第一个文档片段的内容，进一步减少日志量
            if (!relevantDocs.isEmpty()) {
                org.springframework.ai.document.Document doc = relevantDocs.get(0);
                log.info("文档片段 1 内容: {}", doc.getText());
            }

            // 2. 构建 RAG 提示词
            String systemPrompt = "你是一个智能文档助手，根据提供的文档内容回答用户的问题。" +
                    "请严格基于提供的文档内容进行回答，不要添加任何外部信息。" +
                    "如果文档内容中没有相关信息，请明确表示不知道。" +
                    "回答要简洁明了，直接针对问题，控制在200字以内。";

            // 构建上下文信息
            StringBuilder contextBuilder = new StringBuilder();
            for (int i = 0; i < relevantDocs.size(); i++) {
                org.springframework.ai.document.Document doc = relevantDocs.get(i);
                contextBuilder.append("文档片段 ").append(i + 1).append(":\n")
                        .append(doc.getText()).append("\n\n");
            }
            String context = contextBuilder.toString();
            log.info("构建的上下文信息长度: {} 字符", context.length());
            
            // 3. 检查是否找到相关文档
            if (relevantDocs.isEmpty()) {
                log.warn("向量数据库中未找到相关文档片段，尝试从原始文档内容中获取");
                
                // 尝试从原始文档内容获取相关信息作为上下文
                Document document = documentService.getById(documentId);
                if (document != null && document.getContent() != null && !document.getContent().isBlank()) {
                    String rawContent = document.getContent();
                    log.info("找到原始文档内容，长度: {} 字符", rawContent.length());
                    
                    // 使用原始文档内容作为上下文
                    contextBuilder = new StringBuilder();
                    // 如果内容太长，只使用前5000字符
                    if (rawContent.length() > 5000) {
                        rawContent = rawContent.substring(0, 5000) + "\n\n[...文档内容过长已截断...]";
                    }
                    contextBuilder.append("文档内容:\n").append(rawContent).append("\n\n");
                    context = contextBuilder.toString();
                    log.info("使用原始文档内容作为上下文，上下文长度: {} 字符", context.length());
                    
                    // 调用 LLM 生成回答
                    log.info("开始调用 LLM 生成回答（使用原始文档内容）");
                    long llmStartTime = System.currentTimeMillis();
                    String answer = generateAnswer(systemPrompt, context, question);
                    long llmEndTime = System.currentTimeMillis();
                    log.info("LLM 生成的回答: {}, 耗时: {}ms", answer, llmEndTime - llmStartTime);
                    
                    // 构建返回结果
                    Map<String, Object> result = new HashMap<>();
                    result.put("answer", answer);
                    result.put("question", question);
                    result.put("contextCount", 1);
                    result.put("context", List.of(Map.of("content", rawContent, "metadata", Map.of())));
                    // 限制原始文档内容作为参考来源的长度
                    String sourceChunks = "参考文档内容:\n" + (rawContent.length() > 300 ? rawContent.substring(0, 300) + "..." : rawContent);
                    // 整体限制在500字符以内
                    if (sourceChunks.length() > 500) {
                        sourceChunks = sourceChunks.substring(0, 500) + "...";
                    }
                    result.put("sourceChunks", sourceChunks);
                    result.put("usingRawContent", true);
                    
                    // 保存对话记录到数据库
                    ChatRecord chatRecord = new ChatRecord();
                    chatRecord.setUserId(userId);
                    chatRecord.setDocumentId(documentId);
                    chatRecord.setQuestion(question);
                    chatRecord.setAnswer(answer);
                    chatRecord.setSourceChunks(rawContent);
                    chatRecordService.save(chatRecord);
                    log.info("对话记录已保存到数据库，记录ID: {}", chatRecord.getId());
                    
                    long endTime = System.currentTimeMillis();
                    log.info("问答处理完成（使用原始文档内容），耗时: {}ms", endTime - startTime);
                    return result;
                } else {
                    log.warn("无法获取原始文档内容，文档ID: {}, 文档是否存在: {}", documentId, document != null);
                    Map<String, Object> result = new HashMap<>();
                    result.put("answer", "未找到相关文档内容，无法回答该问题。请确认文档已正确上传并处理。");
                    result.put("question", question);
                    result.put("contextCount", 0);
                    result.put("context", List.of());
                    result.put("sourceChunks", "");
                    long endTime = System.currentTimeMillis();
                    log.info("问答处理完成，耗时: {}ms", endTime - startTime);
                    return result;
                }
            }

            // 4. 调用 LLM 生成回答，设置超时
            log.info("开始调用 LLM 生成回答");
            long llmStartTime = System.currentTimeMillis();
            String answer = generateAnswer(systemPrompt, context, question);
            long llmEndTime = System.currentTimeMillis();
            log.info("LLM 生成的回答: {}, 耗时: {}ms", answer, llmEndTime - llmStartTime);

            // 5. 构建返回结果
            Map<String, Object> result = buildResult(question, answer, relevantDocs);
            
            // 6. 保存对话记录到数据库
            ChatRecord chatRecord = new ChatRecord();
            chatRecord.setUserId(userId);
            chatRecord.setDocumentId(documentId);
            chatRecord.setQuestion(question);
            chatRecord.setAnswer(answer);
            chatRecord.setSourceChunks(relevantDocs.stream().map(doc -> doc.getText()).collect(java.util.stream.Collectors.joining("\n\n")));
            chatRecordService.save(chatRecord);
            log.info("对话记录已保存到数据库，记录ID: {}", chatRecord.getId());
            
            long endTime = System.currentTimeMillis();
            log.info("构建的返回结果: {}, 总耗时: {}ms", result, endTime - startTime);
            return result;
        } catch (Exception e) {
            long endTime = System.currentTimeMillis();
            log.error("文档问答失败，异常类型: {}, 异常详情: {}, 耗时: {}ms", 
                    e.getClass().getName(), e.getMessage(), endTime - startTime, e);
            // 打印完整的异常堆栈
            log.error("异常堆栈:", e);
            
            Map<String, Object> errorResult = new HashMap<>();
            errorResult.put("answer", "文档问答处理失败，请稍后重试。");
            errorResult.put("question", question);
            errorResult.put("contextCount", 0);
            errorResult.put("context", List.of());
            errorResult.put("sourceChunks", "");
            return errorResult;
        }
    }

    @Override
    public Map<String, Object> answerQuestionWithContext(DocumentAskRequest askRequest, String context, Long userId) {
        String question = askRequest.getQuestion().trim();

        log.info("用户 {} 带上下文提问: {}", userId, question);

        try {
            // 1. 构建 RAG 提示词
            String systemPrompt = "你是一个智能文档助手，根据提供的上下文和文档内容回答用户的问题。" +
                    "请严格基于提供的内容进行回答，不要添加任何外部信息。" +
                    "如果内容中没有相关信息，请明确表示不知道。" +
                    "回答要简洁明了，直接针对问题。";

            // 2. 调用 LLM 生成回答
            String answer = generateAnswer(systemPrompt, context, question);

            // 3. 构建返回结果
            Map<String, Object> result = new HashMap<>();
            result.put("answer", answer);
            result.put("question", question);
            result.put("contextCount", 1);
            result.put("context", List.of(Map.of("content", context, "metadata", Map.of())));
            return result;
        } catch (Exception e) {
            log.error("带上下文文档问答失败", e);
            Map<String, Object> errorResult = new HashMap<>();
            errorResult.put("answer", "处理失败，请稍后重试。");
            errorResult.put("question", question);
            errorResult.put("contextCount", 1);
            errorResult.put("context", List.of(Map.of("content", context, "metadata", Map.of())));
            return errorResult;
        }
    }

    @Override
    public Map<String, Object> extractInformation(Long documentId, String templateType, Long userId) {
        log.info("用户 {} 提取文档 {} 的关键信息，模板类型: {}", userId, documentId, templateType);

        try {
            // 1. 根据文档ID获取文档内容
            Document document = documentService.getById(documentId);
            if (document == null) {
                log.error("文档不存在，ID: {}", documentId);
                throw new RuntimeException("文档不存在");
            }
            
            String documentContent = document.getContent();
            if (documentContent == null || documentContent.trim().isEmpty()) {
                log.warn("文档内容为空，ID: {}", documentId);
                documentContent = "文档内容为空或无法提取";
            }
            
            // 2. 构建提示词模板，调用LLM提取关键信息
            String systemPrompt = "你是一个专业的文档分析专家，请从以下文档中提取关键信息。";
            String userPromptTemplate = "请从以下文档中提取关键信息，包括但不限于：标题、关键词、摘要等。\n\n文档内容：{documentContent}\n\n请以JSON格式返回提取结果，键名为英文，值为提取的内容。";
            PromptTemplate promptTemplate = new PromptTemplate(userPromptTemplate);
            String userPrompt = promptTemplate.render(Map.of("documentContent", documentContent));
            
            // 构建消息列表
            List<Message> messages = new ArrayList<>();
            messages.add(new SystemMessage(systemPrompt));
            messages.add(new UserMessage(userPrompt));
            
            // 调用LLM生成回答
            Prompt prompt = new Prompt(messages);
            org.springframework.ai.chat.model.ChatResponse response = dashscopeChatModel.call(prompt);
            String extractedJson = response.getResult().getOutput().getText();
            
            // 3. 处理LLM返回的结果
            log.info("LLM返回的提取结果: {}", extractedJson);
            
            // 4. 解析JSON结果
            // 首先清理LLM返回的结果，移除可能的markdown格式标记
            String cleanJson = extractedJson;
            if (cleanJson.startsWith("```json")) {
                cleanJson = cleanJson.substring(7);
            }
            if (cleanJson.endsWith("```")) {
                cleanJson = cleanJson.substring(0, cleanJson.length() - 3);
            }
            cleanJson = cleanJson.trim();
            log.info("清理后的JSON: {}", cleanJson);
            
            // 直接返回提取的信息，使用简化的处理方式，避免复杂的JSON解析
            Map<String, Object> extractedInfo = new HashMap<>();
            
            try {
                // 使用更可靠的方式提取关键信息
                // 提取标题
                String title = extractValueFromJson(cleanJson, "title");
                if (title != null && !title.isEmpty()) {
                    extractedInfo.put("标题", title);
                } else {
                    extractedInfo.put("标题", document.getFileName());
                }
                
                // 提取关键词
                String keywords = extractValueFromJson(cleanJson, "keywords");
                if (keywords != null && !keywords.isEmpty()) {
                    extractedInfo.put("关键词", keywords);
                } else {
                    extractedInfo.put("关键词", List.of("未提取到关键词"));
                }
                
                // 提取中文摘要
                String abstractZh = extractValueFromJson(cleanJson, "abstract_zh");
                if (abstractZh != null && !abstractZh.isEmpty()) {
                    extractedInfo.put("摘要", abstractZh);
                } else {
                    // 尝试提取英文摘要
                    String abstractEn = extractValueFromJson(cleanJson, "abstract_en");
                    if (abstractEn != null && !abstractEn.isEmpty()) {
                        extractedInfo.put("摘要", abstractEn);
                    } else {
                        // 生成简单摘要
                        String summary = documentContent.length() > 100 ? documentContent.substring(0, 100) + "..." : documentContent;
                        extractedInfo.put("摘要", summary);
                    }
                }
                
                // 提取文档类型
                extractedInfo.put("文件类型", document.getFileType());
                
                // 提取文档大小
                extractedInfo.put("文件大小", document.getFileSize());
                
                // 提取其他可能的信息
                String author = extractValueFromJson(cleanJson, "author");
                if (author != null && !author.isEmpty()) {
                    extractedInfo.put("作者", author);
                }
                
                String institution = extractValueFromJson(cleanJson, "institution");
                if (institution != null && !institution.isEmpty()) {
                    extractedInfo.put("机构", institution);
                }
                
                // 提取导师
                String supervisor = extractValueFromJson(cleanJson, "supervisor");
                if (supervisor != null && !supervisor.isEmpty()) {
                    extractedInfo.put("导师", supervisor);
                }
                
                // 提取专业
                String major = extractValueFromJson(cleanJson, "major");
                if (major != null && !major.isEmpty()) {
                    extractedInfo.put("专业", major);
                }
                
                // 提取学号
                String studentId = extractValueFromJson(cleanJson, "student_id");
                if (studentId != null && !studentId.isEmpty()) {
                    extractedInfo.put("学号", studentId);
                }
                
                // 提取提交日期
                String submissionDate = extractValueFromJson(cleanJson, "submission_date");
                if (submissionDate != null && !submissionDate.isEmpty()) {
                    extractedInfo.put("提交日期", submissionDate);
                }
                
            } catch (Exception e) {
                log.warn("解析LLM返回结果失败，使用默认提取结果", e);
                // 使用默认提取结果
                extractedInfo.put("标题", document.getFileName());
                extractedInfo.put("关键词", List.of("文档", "关键信息", document.getFileType()));
                extractedInfo.put("摘要", documentContent.length() > 100 ? documentContent.substring(0, 100) + "..." : documentContent);
                extractedInfo.put("文件类型", document.getFileType());
                extractedInfo.put("文件大小", document.getFileSize());
            }
            
            // 5. 保存关键信息提取结果到数据库
            for (Map.Entry<String, Object> entry : extractedInfo.entrySet()) {
                ExtractedInfo info = new ExtractedInfo();
                info.setDocumentId(documentId);
                info.setUserId(userId);
                info.setFieldName(entry.getKey());
                info.setFieldValue(entry.getValue().toString());
                extractedInfoService.save(info);
            }
            log.info("关键信息提取结果已保存到数据库，文档ID: {}", documentId);
            
            Map<String, Object> result = new HashMap<>();
            result.put("documentId", documentId);
            result.put("templateType", templateType);
            result.put("extractedInfo", extractedInfo);
            result.put("status", "success");
            return result;
        } catch (Exception e) {
            log.error("提取文档关键信息失败，文档ID: {}, 模板类型: {}", documentId, templateType, e);
            Map<String, Object> errorResult = new HashMap<>();
            errorResult.put("documentId", documentId);
            errorResult.put("templateType", templateType);
            errorResult.put("status", "failed");
            errorResult.put("message", "提取失败，请稍后重试。");
            return errorResult;
        }
    }

    @Override
    public Map<String, Object> answerQuestionInKnowledgeBase(Long knowledgeBaseId, String question, Integer topK, Long userId) {
        long startTime = System.currentTimeMillis();
        String trimmedQuestion = question.trim();
        Integer finalTopK = topK != null ? topK : 5;

        log.info("用户 {} 在知识库 {} 中提问: {}", userId, knowledgeBaseId, trimmedQuestion);
        log.info("提问参数: topK={}", finalTopK);

        try {
            // 1. 查询向量数据库，获取知识库中的相关文档片段
            log.info("开始在知识库中搜索相关文档");
            List<org.springframework.ai.document.Document> relevantDocs = vectorStoreService.searchInKnowledgeBase(trimmedQuestion, knowledgeBaseId, finalTopK);
            log.info("找到相关文档片段: {}", relevantDocs.size());
            
            // 只打印第一个文档片段的内容，进一步减少日志量
            if (!relevantDocs.isEmpty()) {
                org.springframework.ai.document.Document doc = relevantDocs.get(0);
                log.info("文档片段 1 内容: {}", doc.getText());
            }

            // 2. 构建 RAG 提示词
            String systemPrompt = "你是一个智能知识库助手，根据提供的知识库文档内容回答用户的问题。" +
                    "请严格基于提供的文档内容进行回答，不要添加任何外部信息。" +
                    "如果文档内容中没有相关信息，请明确表示不知道。" +
                    "回答要简洁明了，直接针对问题，控制在200字以内。";

            // 构建上下文信息
            StringBuilder contextBuilder = new StringBuilder();
            for (int i = 0; i < relevantDocs.size(); i++) {
                org.springframework.ai.document.Document doc = relevantDocs.get(i);
                contextBuilder.append("文档片段 " + (i + 1) + ":\n")
                        .append(doc.getText()).append("\n\n");
            }
            String context = contextBuilder.toString();
            log.info("构建的上下文信息长度: {} 字符", context.length());
            
            // 3. 检查是否找到相关文档
            if (relevantDocs.isEmpty()) {
                log.warn("未找到相关文档片段，无法基于知识库内容回答");
                Map<String, Object> result = new HashMap<>();
                result.put("answer", "未找到相关文档内容，无法回答该问题。请确认知识库中已添加文档并正确处理。");
                result.put("question", trimmedQuestion);
                result.put("contextCount", 0);
                result.put("context", List.of());
                result.put("sourceChunks", "");
                long endTime = System.currentTimeMillis();
                log.info("问答处理完成，耗时: {}ms", endTime - startTime);
                return result;
            }

            // 4. 调用 LLM 生成回答，设置超时
            log.info("开始调用 LLM 生成回答");
            long llmStartTime = System.currentTimeMillis();
            String answer = generateAnswer(systemPrompt, context, trimmedQuestion);
            long llmEndTime = System.currentTimeMillis();
            log.info("LLM 生成的回答: {}, 耗时: {}ms", answer, llmEndTime - llmStartTime);

            // 5. 构建返回结果
            Map<String, Object> result = buildResult(trimmedQuestion, answer, relevantDocs);
            result.put("knowledgeBaseId", knowledgeBaseId);
            
            // 6. 保存对话记录到数据库
            ChatRecord chatRecord = new ChatRecord();
            chatRecord.setUserId(userId);
            chatRecord.setQuestion(trimmedQuestion);
            chatRecord.setAnswer(answer);
            chatRecord.setSourceChunks(relevantDocs.stream().map(doc -> doc.getText()).collect(java.util.stream.Collectors.joining("\n\n")));
            chatRecordService.save(chatRecord);
            log.info("对话记录已保存到数据库，记录ID: {}", chatRecord.getId());
            
            long endTime = System.currentTimeMillis();
            log.info("构建的返回结果: {}, 总耗时: {}ms", result, endTime - startTime);
            return result;
        } catch (Exception e) {
            long endTime = System.currentTimeMillis();
            log.error("知识库问答失败，异常类型: {}, 异常详情: {}, 耗时: {}ms", 
                    e.getClass().getName(), e.getMessage(), endTime - startTime, e);
            // 打印完整的异常堆栈
            log.error("异常堆栈:", e);
            
            Map<String, Object> errorResult = new HashMap<>();
            errorResult.put("answer", "知识库问答处理失败，请稍后重试。");
            errorResult.put("question", trimmedQuestion);
            errorResult.put("contextCount", 0);
            errorResult.put("context", List.of());
            errorResult.put("sourceChunks", "");
            errorResult.put("knowledgeBaseId", knowledgeBaseId);
            return errorResult;
        }
    }

    @Override
    public Map<String, Object> answerQuestionInKnowledgeBases(List<Long> knowledgeBaseIds, String question, Integer topK, Long userId) {
        long startTime = System.currentTimeMillis();
        String trimmedQuestion = question.trim();
        Integer finalTopK = topK != null ? topK : 5;

        log.info("用户 {} 在多个知识库中提问: {}", userId, trimmedQuestion);
        log.info("提问参数: knowledgeBaseIds={}, topK={}", knowledgeBaseIds, finalTopK);

        try {
            // 1. 查询向量数据库，获取多个知识库中的相关文档片段
            log.info("开始在多个知识库中搜索相关文档");
            List<org.springframework.ai.document.Document> relevantDocs = vectorStoreService.searchInKnowledgeBases(trimmedQuestion, knowledgeBaseIds, finalTopK);
            log.info("找到相关文档片段: {}", relevantDocs.size());
            
            // 只打印第一个文档片段的内容，进一步减少日志量
            if (!relevantDocs.isEmpty()) {
                org.springframework.ai.document.Document doc = relevantDocs.get(0);
                log.info("文档片段 1 内容: {}", doc.getText());
            }

            // 2. 构建 RAG 提示词
            String systemPrompt = "你是一个智能知识库助手，根据提供的多个知识库文档内容回答用户的问题。" +
                    "请严格基于提供的文档内容进行回答，不要添加任何外部信息。" +
                    "如果文档内容中没有相关信息，请明确表示不知道。" +
                    "回答要简洁明了，直接针对问题，控制在200字以内。";

            // 构建上下文信息
            StringBuilder contextBuilder = new StringBuilder();
            for (int i = 0; i < relevantDocs.size(); i++) {
                org.springframework.ai.document.Document doc = relevantDocs.get(i);
                contextBuilder.append("文档片段 " + (i + 1) + ":\n")
                        .append(doc.getText()).append("\n\n");
            }
            String context = contextBuilder.toString();
            log.info("构建的上下文信息长度: {} 字符", context.length());
            
            // 3. 检查是否找到相关文档
            if (relevantDocs.isEmpty()) {
                log.warn("未找到相关文档片段，无法基于知识库内容回答");
                Map<String, Object> result = new HashMap<>();
                result.put("answer", "未找到相关文档内容，无法回答该问题。请确认知识库中已添加文档并正确处理。");
                result.put("question", trimmedQuestion);
                result.put("contextCount", 0);
                result.put("context", List.of());
                result.put("sourceChunks", "");
                long endTime = System.currentTimeMillis();
                log.info("问答处理完成，耗时: {}ms", endTime - startTime);
                return result;
            }

            // 4. 调用 LLM 生成回答，设置超时
            log.info("开始调用 LLM 生成回答");
            long llmStartTime = System.currentTimeMillis();
            String answer = generateAnswer(systemPrompt, context, trimmedQuestion);
            long llmEndTime = System.currentTimeMillis();
            log.info("LLM 生成的回答: {}, 耗时: {}ms", answer, llmEndTime - llmStartTime);

            // 5. 构建返回结果
            Map<String, Object> result = buildResult(trimmedQuestion, answer, relevantDocs);
            result.put("knowledgeBaseIds", knowledgeBaseIds);
            
            // 6. 保存对话记录到数据库
            ChatRecord chatRecord = new ChatRecord();
            chatRecord.setUserId(userId);
            chatRecord.setQuestion(trimmedQuestion);
            chatRecord.setAnswer(answer);
            chatRecord.setSourceChunks(relevantDocs.stream().map(doc -> doc.getText()).collect(java.util.stream.Collectors.joining("\n\n")));
            chatRecordService.save(chatRecord);
            log.info("对话记录已保存到数据库，记录ID: {}", chatRecord.getId());
            
            long endTime = System.currentTimeMillis();
            log.info("构建的返回结果: {}, 总耗时: {}ms", result, endTime - startTime);
            return result;
        } catch (Exception e) {
            long endTime = System.currentTimeMillis();
            log.error("多知识库问答失败，异常类型: {}, 异常详情: {}, 耗时: {}ms", 
                    e.getClass().getName(), e.getMessage(), endTime - startTime, e);
            // 打印完整的异常堆栈
            log.error("异常堆栈:", e);
            
            Map<String, Object> errorResult = new HashMap<>();
            errorResult.put("answer", "多知识库问答处理失败，请稍后重试。");
            errorResult.put("question", trimmedQuestion);
            errorResult.put("contextCount", 0);
            errorResult.put("context", List.of());
            errorResult.put("sourceChunks", "");
            errorResult.put("knowledgeBaseIds", knowledgeBaseIds);
            return errorResult;
        }
    }
    
    /**
     * 从JSON字符串中提取指定键的值（简化实现）
     */
    private String extractValueFromJson(String json, String key) {
        try {
            // 简化处理，实际项目中应使用JSON解析库
            // 使用更简单的方式提取值，避免复杂的正则表达式
            int keyIndex = json.indexOf('"' + key + '"');
            if (keyIndex == -1) {
                return "";
            }
            
            // 找到键值对的开始位置
            int colonIndex = json.indexOf(':', keyIndex);
            if (colonIndex == -1) {
                return "";
            }
            
            // 跳过空格，找到值的开始位置
            int valueStartIndex = colonIndex + 1;
            while (valueStartIndex < json.length() && Character.isWhitespace(json.charAt(valueStartIndex))) {
                valueStartIndex++;
            }
            
            // 确定值的结束位置
            int valueEndIndex;
            char startChar = json.charAt(valueStartIndex);
            
            if (startChar == '"') {
                // 字符串类型
                valueEndIndex = json.indexOf('"', valueStartIndex + 1);
                // 处理转义字符
                while (valueEndIndex != -1 && json.charAt(valueEndIndex - 1) == '\\') {
                    valueEndIndex = json.indexOf('"', valueEndIndex + 1);
                }
                if (valueEndIndex == -1) {
                    return "";
                }
                // 提取字符串内容，移除引号
                return json.substring(valueStartIndex + 1, valueEndIndex);
            } else if (startChar == '[') {
                // 数组类型
                int bracketCount = 1;
                valueEndIndex = valueStartIndex + 1;
                while (valueEndIndex < json.length() && bracketCount > 0) {
                    char c = json.charAt(valueEndIndex);
                    if (c == '[') {
                        bracketCount++;
                    } else if (c == ']') {
                        bracketCount--;
                    }
                    valueEndIndex++;
                }
                if (bracketCount > 0) {
                    return "";
                }
                // 提取数组内容
                String arrayContent = json.substring(valueStartIndex + 1, valueEndIndex - 1);
                // 移除所有引号，使用更简单的方式
                arrayContent = arrayContent.replace("\"", "");
                arrayContent = arrayContent.replace("'", "");
                // 替换逗号和空格为中文逗号
                return arrayContent.replaceAll(",\\s*", "、");
            } else {
                // 其他类型，如数字、布尔值等
                valueEndIndex = json.indexOf(',', valueStartIndex);
                if (valueEndIndex == -1) {
                    valueEndIndex = json.indexOf('}', valueStartIndex);
                }
                if (valueEndIndex == -1) {
                    valueEndIndex = json.length();
                }
                return json.substring(valueStartIndex, valueEndIndex).trim();
            }
        } catch (Exception e) {
            log.warn("提取JSON值失败，键: {}", key, e);
        }
        return "";
    }

    /**
     * 生成回答
     */
    private String generateAnswer(String systemPrompt, String context, String question) {
        // 构建用户提示模板
        String userPromptTemplate = "请基于以下文档内容回答问题:\n\n{context}\n\n用户问题: {question}";
        PromptTemplate promptTemplate = new PromptTemplate(userPromptTemplate);
        String userPrompt = promptTemplate.render(Map.of("context", context, "question", question));

        // 构建消息列表
        List<Message> messages = new ArrayList<>();
        messages.add(new SystemMessage(systemPrompt));
        messages.add(new UserMessage(userPrompt));

        // 调用LLM生成回答
        Prompt prompt = new Prompt(messages);
        org.springframework.ai.chat.model.ChatResponse response = dashscopeChatModel.call(prompt);
        return response.getResult().getOutput().getText();
    }

    /**
     * 构建返回结果
     */
    private Map<String, Object> buildResult(String question, String answer, List<org.springframework.ai.document.Document> relevantDocs) {
        Map<String, Object> result = new HashMap<>();
        result.put("answer", answer);
        result.put("question", question);
        result.put("contextCount", relevantDocs.size());
        result.put("context", relevantDocs.stream().map(doc -> Map.of(
                "content", doc.getText(),
                "metadata", doc.getMetadata()
        )).collect(Collectors.toList()));
        // 添加sourceChunks字段，供前端使用，限制长度并格式化
        StringBuilder sourceBuilder = new StringBuilder();
        for (int i = 0; i < relevantDocs.size(); i++) {
            String text = relevantDocs.get(i).getText();
            // 每个片段限制在150字符以内
            if (text.length() > 150) {
                text = text.substring(0, 150) + "...";
            }
            sourceBuilder.append("参考片段 " + (i + 1) + ":\n").append(text).append("\n\n");
        }
        String sourceChunks = sourceBuilder.toString();
        // 整体限制在500字符以内
        if (sourceChunks.length() > 500) {
            sourceChunks = sourceChunks.substring(0, 500) + "...";
        }
        result.put("sourceChunks", sourceChunks);
        return result;
    }
}