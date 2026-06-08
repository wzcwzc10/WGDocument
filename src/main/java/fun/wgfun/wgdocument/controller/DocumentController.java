package fun.wgfun.wgdocument.controller;

import cn.hutool.core.io.FileUtil;
import cn.hutool.core.util.IdUtil;
import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import fun.wgfun.wgdocument.common.BaseResponse;
import fun.wgfun.wgdocument.common.DeleteRequest;
import fun.wgfun.wgdocument.common.ErrorCode;
import fun.wgfun.wgdocument.common.ResultUtils;
import fun.wgfun.wgdocument.exception.BusinessException;
import fun.wgfun.wgdocument.exception.ThrowUtils;
import fun.wgfun.wgdocument.model.dto.document.DocumentQueryRequest;
import fun.wgfun.wgdocument.model.entity.Document;
import fun.wgfun.wgdocument.model.entity.ExtractedInfo;
import fun.wgfun.wgdocument.model.entity.User;
import fun.wgfun.wgdocument.model.entity.ChatRecord;
import fun.wgfun.wgdocument.model.vo.DocumentVO;
import fun.wgfun.wgdocument.model.dto.document.DocumentAskRequest;
import fun.wgfun.wgdocument.service.DocumentService;
import fun.wgfun.wgdocument.service.ExtractedInfoService;
import fun.wgfun.wgdocument.service.UserService;
import fun.wgfun.wgdocument.service.VectorStoreService;
import fun.wgfun.wgdocument.service.QuestionAnswerService;
import fun.wgfun.wgdocument.service.UserQuotaService;
import fun.wgfun.wgdocument.service.ChatRecordService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import jakarta.annotation.Resource;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import java.io.InputStream;
import java.io.OutputStream;
import java.net.URLEncoder;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.stream.Collectors;

/**
 * 文档接口
 */
@RestController
@RequestMapping("/api/document")
@Slf4j
public class DocumentController {

    @Resource
    private UserService userService;

    @Resource
    private DocumentService documentService;
    
    @Resource
    private VectorStoreService vectorStoreService;
    
    @Resource
    private fun.wgfun.wgdocument.service.DocumentParseService documentParseService;

    /**
     * 文件上传
     * @param multipartFile 用户上传的文件
     * @param categoryId    文档分类ID（可选）
     * @param request       HTTP请求对象，用于获取当前用户信息
     * @return 返回新创建的文档的ID
     */
    @PostMapping("/upload")
    @Transactional(rollbackFor = Exception.class)
    public BaseResponse<Long> uploadDocument(@RequestParam("file") MultipartFile multipartFile,
                                             @RequestParam(value = "categoryId", required = false) Long categoryId,
                                             HttpServletRequest request) {
        // 1. 记录调试信息
        log.info("收到文件上传请求，文件名：{}, 文件大小：{}, categoryId：{}", 
                multipartFile.getOriginalFilename(), multipartFile.getSize(), categoryId);
        
        // 2. 校验文件
        if (multipartFile.isEmpty()) {
            log.error("文件为空：originalFilename={}, size={}, isEmpty={}", 
                    multipartFile.getOriginalFilename(), multipartFile.getSize(), multipartFile.isEmpty());
            throw new BusinessException(ErrorCode.PARAMS_ERROR, "上传文件不能为空");
        }
        
        String originalFilename = multipartFile.getOriginalFilename();
        log.info("原始文件名：{}, 扩展名：{}", originalFilename, FileUtil.extName(originalFilename));
        
        if (originalFilename == null || originalFilename.length() > 256) {
            throw new BusinessException(ErrorCode.PARAMS_ERROR, "文件名过长");
        }

        // 获取当前登录用户（如果未登录会抛出异常）
        User loginUser = userService.getLoginUser(request);
        
        // 文件大小限制，例如 100MB
        long ONE_HUNDRED_MB = 100 * 1024 * 1024L;
        if (multipartFile.getSize() > ONE_HUNDRED_MB) {
            throw new BusinessException(ErrorCode.PARAMS_ERROR, "文件大小不能超过 100MB");
        }

        // 3. 生成唯一文件名，防止冲突
        String suffix = FileUtil.extName(originalFilename);
        String uniqueId = IdUtil.fastSimpleUUID();
        String filename = uniqueId + "." + suffix;
        log.info("新文件名 (UUID): {}", filename);

        // 4. 上传文件到对象存储
        log.info("开始上传文件到对象存储");
        String filepath = documentService.uploadFileToOss(multipartFile, filename);
        log.info("文件上传到对象存储成功，路径：{}", filepath);

        // 5. 保存文档信息到数据库
        Document document = new Document();
        document.setUserId(loginUser.getId());
        document.setFileName(originalFilename); // 设置原始文件名
        document.setTitle(originalFilename); // 保存原始文件名作为标题
        document.setFileSize(multipartFile.getSize());
        document.setFileType(suffix);
        document.setFilePath(filepath);
        document.setCategoryId(categoryId); // 设置文档分类ID
        document.setParseStatus(Document.PARSE_STATUS_WAITING); // 初始状态设为等待解析
        boolean saveResult = documentService.save(document);
        ThrowUtils.throwIf(!saveResult, ErrorCode.SYSTEM_ERROR, "文件记录保存失败");

        log.info("用户 {} 上传文件成功，文件 ID: {}, 原始文件名：{}, 分类ID：{}", loginUser.getId(), document.getId(), originalFilename, categoryId);

        // 上传成功后立即触发文档解析，确保文档能被及时处理
        try {
            documentParseService.parseDocument(document);
            log.info("已触发文档解析，文档ID: {}", document.getId());
        } catch (Exception e) {
            log.error("触发文档解析失败，文档ID: {}", document.getId(), e);
            // 解析触发失败不影响上传结果
        }

        return ResultUtils.success(document.getId());
    }


    /**
     * 分页获取我的文档列表
     */
    @GetMapping("/my/list/page")
    public BaseResponse<Map<String, Object>> listMyDocumentByPage(
            @RequestParam(value = "page", required = false) Long page,
            @RequestParam(value = "current", required = false) Long currentParam,
            @RequestParam(value = "pageSize", required = false) Long pageSize,
            @RequestParam(value = "fileName", required = false) String fileName,
            @RequestParam(value = "fileType", required = false) String fileType,
            @RequestParam(value = "categoryId", required = false) Long categoryId,
            HttpServletRequest request) {
        
        log.info("开始查询文档列表，参数：page={}, current={}, pageSize={}, fileName={}, fileType={}, categoryId={}", 
                page, currentParam, pageSize, fileName, fileType, categoryId);
        
        // 构建查询请求对象
        DocumentQueryRequest documentQueryRequest = new DocumentQueryRequest();
        
        // 处理分页参数：优先使用 current，如果没有则使用 page
        if (currentParam != null) {
            documentQueryRequest.setCurrent(currentParam);
        } else if (page != null) {
            documentQueryRequest.setCurrent(page);
        } else {
            // 默认值为 1
            documentQueryRequest.setCurrent(1);
        }
        
        // 处理页面大小参数
        if (pageSize != null) {
            documentQueryRequest.setPageSize(pageSize);
        } else {
            // 默认值为 10
            documentQueryRequest.setPageSize(10);
        }
        
        // 处理其他查询参数
        documentQueryRequest.setFileName(fileName);
        documentQueryRequest.setFileType(fileType);
        documentQueryRequest.setCategoryId(categoryId);
        
        User loginUser = userService.getLoginUser(request);
        long current = documentQueryRequest.getCurrent();
        long size = documentQueryRequest.getPageSize();
        // 限制爬虫，允许更大的pageSize以满足知识库文档选择需求
        ThrowUtils.throwIf(size > 100 || size <= 0, ErrorCode.PARAMS_ERROR);
        
        // 使用service层提供的getQueryWrapper方法构建查询条件
        QueryWrapper<Document> queryWrapper = documentService.getQueryWrapper(documentQueryRequest);
        // 确保只查询当前用户的文档
        queryWrapper.eq("userId", loginUser.getId());
        
        Page<Document> documentPage = documentService.page(new Page<>(current, size), queryWrapper);
        List<DocumentVO> documentVOList = documentService.getDocumentVO(documentPage.getRecords());
        
        log.info("文档列表查询完成，用户ID: {}, 查询到文档数: {}, 总数: {}", 
                loginUser.getId(), documentVOList.size(), documentPage.getTotal());
        
        // 转换为前端期望的格式：{list: [...], total: 0}
        Map<String, Object> resultMap = new HashMap<>();
        resultMap.put("list", documentVOList);
        resultMap.put("total", documentPage.getTotal());
        
        return ResultUtils.success(resultMap);
    }

    /**
     * 分页获取所有文档列表（管理员专用）
     */
    @GetMapping("/admin/list/page")
    public BaseResponse<Map<String, Object>> listAllDocumentByPage(
            @RequestParam(value = "page", required = false) Long page,
            @RequestParam(value = "current", required = false) Long currentParam,
            @RequestParam(value = "pageSize", required = false) Long pageSize,
            @RequestParam(value = "fileName", required = false) String fileName,
            @RequestParam(value = "fileType", required = false) String fileType,
            @RequestParam(value = "categoryId", required = false) Long categoryId,
            HttpServletRequest request) {
        
        log.info("管理员查询所有文档列表，参数：page={}, current={}, pageSize={}, fileName={}, fileType={}, categoryId={}", 
                page, currentParam, pageSize, fileName, fileType, categoryId);
        
        // 构建查询请求对象
        DocumentQueryRequest documentQueryRequest = new DocumentQueryRequest();
        
        // 处理分页参数：优先使用 current，如果没有则使用 page
        if (currentParam != null) {
            documentQueryRequest.setCurrent(currentParam);
        } else if (page != null) {
            documentQueryRequest.setCurrent(page);
        } else {
            documentQueryRequest.setCurrent(1);
        }
        
        // 处理页面大小参数
        if (pageSize != null) {
            documentQueryRequest.setPageSize(pageSize);
        } else {
            documentQueryRequest.setPageSize(10);
        }
        
        // 处理其他查询参数
        documentQueryRequest.setFileName(fileName);
        documentQueryRequest.setFileType(fileType);
        documentQueryRequest.setCategoryId(categoryId);
        
        // 验证用户已登录
        userService.getLoginUser(request);
        
        long current = documentQueryRequest.getCurrent();
        long size = documentQueryRequest.getPageSize();
        ThrowUtils.throwIf(size > 100 || size <= 0, ErrorCode.PARAMS_ERROR);
        
        // 使用service层提供的getQueryWrapper方法构建查询条件（不限制用户）
        QueryWrapper<Document> queryWrapper = documentService.getQueryWrapper(documentQueryRequest);
        
        Page<Document> documentPage = documentService.page(new Page<>(current, size), queryWrapper);
        List<DocumentVO> documentVOList = documentService.getDocumentVO(documentPage.getRecords());
        
        log.info("管理员文档列表查询完成，查询到文档数: {}, 总数: {}", 
                documentVOList.size(), documentPage.getTotal());
        
        // 转换为前端期望的格式：{list: [...], total: 0}
        Map<String, Object> resultMap = new HashMap<>();
        resultMap.put("list", documentVOList);
        resultMap.put("total", documentPage.getTotal());
        
        return ResultUtils.success(resultMap);
    }

    /**
     * 删除文档
     */
    @DeleteMapping("/delete")
    public BaseResponse<Boolean> deleteDocument(@RequestBody DeleteRequest deleteRequest, HttpServletRequest request) {
        if (deleteRequest == null || deleteRequest.getId() <= 0) {
            throw new BusinessException(ErrorCode.PARAMS_ERROR);
        }
        User user = userService.getLoginUser(request);
        long id = deleteRequest.getId();
        // 判断是否存在
        Document oldDocument = documentService.getById(id);
        ThrowUtils.throwIf(oldDocument == null, ErrorCode.NULL_ERROR);
        // 仅本人或管理员可删除
        if (!oldDocument.getUserId().equals(user.getId()) && !userService.isAdmin(user)) {
            throw new BusinessException(ErrorCode.NO_AUTH);
        }
        boolean b = documentService.removeById(id);
        return ResultUtils.success(b);
    }

    /**
     * 根据ID获取文档（仅本人或管理员可看）
     */
    @GetMapping("/get/vo")
    public BaseResponse<DocumentVO> getDocumentVOById(long id, HttpServletRequest request) {
        if (id <= 0) {
            throw new BusinessException(ErrorCode.PARAMS_ERROR);
        }
        User loginUser = userService.getLoginUser(request);
        Document document = documentService.getById(id);
        ThrowUtils.throwIf(document == null, ErrorCode.NULL_ERROR);
        if (!document.getUserId().equals(loginUser.getId()) && !userService.isAdmin(loginUser)) {
            throw new BusinessException(ErrorCode.NO_AUTH);
        }
        return ResultUtils.success(documentService.getDocumentVO(document));
    }


    /**
     * 测试向量搜索
     */
    @Resource
    private JdbcTemplate jdbcTemplate;

    @GetMapping("/search")
    public BaseResponse<List<Map<String, Object>>> searchDocuments(@RequestParam String query) {
        try {
            List<org.springframework.ai.document.Document> results = vectorStoreService.searchInVectorStore(query, 5);
            List<Map<String, Object>> formattedResults = results.stream().map(doc -> {
                Map<String, Object> map = new HashMap<>();
                // Spring AI Document 使用 getText() 或 getContent() 获取文本内容
                // 但某些版本可能需要通过 getFormattedContent() 或其他方法
                // 尝试使用 getText() 方法
                String content = doc.getText();
                map.put("content", content);
                map.put("metadata", doc.getMetadata());
                // 可能还有相似度分数等，取决于 VectorStore 实现
                return map;
            }).collect(Collectors.toList());
            return ResultUtils.success(formattedResults);
        } catch (Exception e) {
            log.error("检索失败", e);
            throw new BusinessException(ErrorCode.SYSTEM_ERROR, "检索失败");
        }
    }

    /**
     * 检查文档向量状态
     */
    @GetMapping("/vector/status")
    public BaseResponse<Map<String, Object>> checkDocumentVectorStatus(@RequestParam Long documentId) {
        try {
            Map<String, Object> result = new HashMap<>();
            
            // 1. 检查文档状态
            Document document = documentService.getById(documentId);
            if (document == null) {
                throw new BusinessException(ErrorCode.PARAMS_ERROR, "文档不存在");
            }
            result.put("documentId", documentId);
            result.put("fileName", document.getFileName());
            result.put("parseStatus", document.getParseStatus());
            result.put("parseStatusText", getParseStatusText(document.getParseStatus()));
            result.put("contentLength", document.getContent() != null ? document.getContent().length() : 0);
            
            // 2. 检查向量存储状态
            String countSql = "SELECT COUNT(*) FROM vector_store WHERE metadata->>'document_id' = ?";
            Long vectorCount = jdbcTemplate.queryForObject(countSql, Long.class, documentId.toString());
            result.put("vectorCount", vectorCount);
            
            // 3. 尝试搜索该文档的向量
            String testQuery = "这个文档里有什么内容";
            List<org.springframework.ai.document.Document> searchResults = vectorStoreService.searchInVectorStore(testQuery, 5, documentId);
            result.put("searchResultCount", searchResults.size());
            
            // 4. 如果有搜索结果，返回前2条
            if (!searchResults.isEmpty()) {
                List<Map<String, Object>> formattedResults = searchResults.stream().limit(2).map(doc -> {
                    Map<String, Object> map = new HashMap<>();
                    map.put("content", doc.getText().substring(0, Math.min(200, doc.getText().length())) + "...");
                    map.put("metadata", doc.getMetadata());
                    return map;
                }).collect(Collectors.toList());
                result.put("sampleResults", formattedResults);
            }
            
            return ResultUtils.success(result);
        } catch (Exception e) {
            log.error("检查文档向量状态失败", e);
            throw new BusinessException(ErrorCode.SYSTEM_ERROR, "检查失败");
        }
    }
    
    /**
     * 重新向量化文档
     */
    @PostMapping("/vector/reindex")
    public BaseResponse<Map<String, Object>> reindexDocumentVector(@RequestParam Long documentId) {
        try {
            Map<String, Object> result = new HashMap<>();
            
            // 1. 检查文档状态
            Document document = documentService.getById(documentId);
            if (document == null) {
                throw new BusinessException(ErrorCode.PARAMS_ERROR, "文档不存在");
            }
            
            result.put("documentId", documentId);
            result.put("fileName", document.getFileName());
            
            // 2. 检查文档内容
            if (document.getContent() == null || document.getContent().isBlank()) {
                throw new BusinessException(ErrorCode.PARAMS_ERROR, "文档内容为空，无法向量化");
            }
            
            // 3. 先删除现有向量记录
            String deleteSql = "DELETE FROM vector_store WHERE metadata->>'document_id' = ?";
            int deleteCount = jdbcTemplate.update(deleteSql, documentId.toString());
            result.put("deletedVectorCount", deleteCount);
            
            // 4. 重新向量化文档
            boolean vectorResult = vectorStoreService.addDocumentToVectorStore(document);
            result.put("reindexSuccess", vectorResult);
            
            // 5. 检查重新向量化后的状态
            String countSql = "SELECT COUNT(*) FROM vector_store WHERE metadata->>'document_id' = ?";
            Long newVectorCount = jdbcTemplate.queryForObject(countSql, Long.class, documentId.toString());
            result.put("newVectorCount", newVectorCount);
            
            return ResultUtils.success(result);
        } catch (Exception e) {
            log.error("重新向量化文档失败", e);
            throw new BusinessException(ErrorCode.SYSTEM_ERROR, "重新向量化失败");
        }
    }
    
    /**
     * 获取解析状态文本
     */
    private String getParseStatusText(Integer status) {
        switch (status) {
            case 0: return "等待解析";
            case 1: return "解析中";
            case 2: return "解析完成";
            case 3: return "解析失败";
            default: return "未知状态";
        }
    }

    /**
     * RAG 问答接口
     */
    @Resource
    private QuestionAnswerService questionAnswerService;
    
    @Resource
    private UserQuotaService userQuotaService;

    @Resource
    private ExtractedInfoService extractedInfoService;

    @Resource
    private ChatRecordService chatRecordService;

    @PostMapping("/ask")
    public BaseResponse<Map<String, Object>> askDocument(@RequestBody DocumentAskRequest askRequest, HttpServletRequest request) {
        if (askRequest == null || askRequest.getQuestion() == null || askRequest.getQuestion().trim().isEmpty()) {
            throw new BusinessException(ErrorCode.PARAMS_ERROR, "提问内容不能为空");
        }

        try {
            // 1. 获取当前用户，允许匿名访问
            log.info("开始获取当前用户");
            Long userId = 1L; // 默认测试用户ID
            boolean isAnonymous = true;
            boolean isVip = false;
            try {
                User loginUser = userService.getLoginUser(request);
                userId = loginUser.getId();
                isAnonymous = false;
                isVip = loginUser.getUserRole() == 2; // VIP用户角色值为2
                log.info("成功获取当前用户，用户ID: {}, 是否VIP: {}", userId, isVip);
            } catch (Exception userEx) {
                log.warn("获取登录用户失败，使用默认测试用户ID: {}", userId);
            }
            log.info("用户 {} 提问: {}", userId, askRequest.getQuestion());

            // 2. 非匿名用户且非VIP用户需要扣除配额
            if (!isAnonymous && !isVip) {
                boolean quotaDeducted = userQuotaService.deductUserQuota(userId, 1);
                if (!quotaDeducted) {
                    throw new BusinessException(ErrorCode.OPERATION_ERROR, "配额不足，请联系管理员");
                }
                log.info("用户 {} 扣除配额成功", userId);
            }

            // 3. 调用智能问答服务
            log.info("开始调用智能问答服务");
            Map<String, Object> result = questionAnswerService.answerQuestion(askRequest, userId);
            log.info("智能问答服务调用成功，结果: {}", result);

            return ResultUtils.success(result);
        } catch (BusinessException be) {
            log.error("文档问答业务异常: {}", be.getMessage());
            throw be;
        } catch (Exception e) {
            log.error("文档问答失败，异常类型: {}", e.getClass().getName(), e);
            log.error("异常详情: {}", e.getMessage());
            log.error("异常堆栈:", e);
            throw new BusinessException(ErrorCode.SYSTEM_ERROR, "文档问答失败: " + e.getMessage());
        }
    }

    // 使用ConcurrentHashMap作为本地锁，防止同一文档短时间内被多次提取
    private static final ConcurrentHashMap<Long, Long> EXTRACT_LOCK_MAP = new ConcurrentHashMap<>();
    // 锁定时间：5秒
    private static final long LOCK_DURATION = 5000;

    /**
     * 关键信息提取接口
     */
    @PostMapping("/extract")
    public BaseResponse<List<Map<String, String>>> extractInformation(@RequestParam Long documentId,
                                                               @RequestParam(required = false, defaultValue = "default") String templateType,
                                                               HttpServletRequest request) {
        if (documentId <= 0) {
            throw new BusinessException(ErrorCode.PARAMS_ERROR, "文档ID不能为空");
        }

        try {
            // 1. 检查是否在锁定时间内
            Long lastExtractTime = EXTRACT_LOCK_MAP.get(documentId);
            if (lastExtractTime != null) {
                long currentTime = System.currentTimeMillis();
                if (currentTime - lastExtractTime < LOCK_DURATION) {
                    log.warn("文档 {} 正在提取中或刚提取过，请勿重复请求", documentId);
                    throw new BusinessException(ErrorCode.OPERATION_ERROR, "文档正在提取中或刚提取过，请勿重复请求");
                }
            }
            
            // 2. 设置锁定
            EXTRACT_LOCK_MAP.put(documentId, System.currentTimeMillis());
            
            // 3. 获取当前用户
            User loginUser = userService.getLoginUser(request);
            log.info("用户 {} 提取文档 {} 的关键信息，模板类型: {}", loginUser.getId(), documentId, templateType);

            // 4. 调用关键信息提取服务
            Map<String, Object> result = questionAnswerService.extractInformation(documentId, templateType, loginUser.getId());
            
            // 5. 转换为前端期望的格式：[{fieldName: "xxx", fieldValue: "xxx"}]
            List<Map<String, String>> extractedInfoList = new ArrayList<>();
            
            // 从result中获取extractedInfo字段
            if (result.containsKey("extractedInfo") && result.get("extractedInfo") instanceof Map) {
                Map<?, ?> extractedInfo = (Map<?, ?>) result.get("extractedInfo");
                
                // 将extractedInfo中的每个键值对转换为前端期望的格式
                for (Map.Entry<?, ?> entry : extractedInfo.entrySet()) {
                    Map<String, String> infoItem = new HashMap<>();
                    infoItem.put("fieldName", entry.getKey().toString());
                    infoItem.put("fieldValue", entry.getValue().toString());
                    extractedInfoList.add(infoItem);
                }
            }
            
            // 6. 移除锁定
            EXTRACT_LOCK_MAP.remove(documentId);
            
            return ResultUtils.success(extractedInfoList);
        } catch (BusinessException e) {
            // 移除锁定
            EXTRACT_LOCK_MAP.remove(documentId);
            throw e;
        } catch (Exception e) {
            // 移除锁定
            EXTRACT_LOCK_MAP.remove(documentId);
            log.error("提取文档关键信息失败", e);
            throw new BusinessException(ErrorCode.SYSTEM_ERROR, "提取文档关键信息失败: " + e.getMessage());
        }
    }

    /**
     * 获取文档已提取的关键信息
     */
    @GetMapping("/extracted-info")
    public BaseResponse<List<Map<String, String>>> getExtractedInfo(@RequestParam Long documentId) {
        if (documentId == null || documentId <= 0) {
            throw new BusinessException(ErrorCode.PARAMS_ERROR, "文档ID不能为空");
        }

        try {
            // 查询该文档的所有提取信息
            QueryWrapper<ExtractedInfo> queryWrapper = new QueryWrapper<>();
            queryWrapper.eq("documentId", documentId);
            queryWrapper.orderByDesc("createTime");
            List<ExtractedInfo> extractedInfoList = extractedInfoService.list(queryWrapper);

            // 转换为前端期望的格式：[{fieldName: "xxx", fieldValue: "xxx"}]
            List<Map<String, String>> result = new ArrayList<>();
            for (ExtractedInfo info : extractedInfoList) {
                Map<String, String> infoItem = new HashMap<>();
                infoItem.put("fieldName", info.getFieldName());
                infoItem.put("fieldValue", info.getFieldValue());
                result.add(infoItem);
            }

            log.info("获取文档 {} 的已提取关键信息，共 {} 条", documentId, result.size());
            return ResultUtils.success(result);
        } catch (Exception e) {
            log.error("获取文档关键信息失败，文档ID: {}", documentId, e);
            throw new BusinessException(ErrorCode.SYSTEM_ERROR, "获取关键信息失败: " + e.getMessage());
        }
    }

    /**
     * 获取文档的问答历史记录
     */
    @GetMapping("/chat-history")
    public BaseResponse<List<Map<String, Object>>> getChatHistory(@RequestParam Long documentId) {
        if (documentId == null || documentId <= 0) {
            throw new BusinessException(ErrorCode.PARAMS_ERROR, "文档ID不能为空");
        }

        try {
            List<ChatRecord> chatRecords = chatRecordService.getByDocumentId(documentId);

            List<Map<String, Object>> result = new ArrayList<>();
            for (ChatRecord record : chatRecords) {
                Map<String, Object> item = new HashMap<>();
                item.put("id", record.getId());
                item.put("question", record.getQuestion());
                item.put("answer", record.getAnswer());
                item.put("sourceChunks", record.getSourceChunks());
                item.put("createTime", record.getCreateTime());
                result.add(item);
            }

            log.info("获取文档 {} 的问答历史记录，共 {} 条", documentId, result.size());
            return ResultUtils.success(result);
        } catch (Exception e) {
            log.error("获取问答历史失败，文档ID: {}", documentId, e);
            throw new BusinessException(ErrorCode.SYSTEM_ERROR, "获取问答历史失败: " + e.getMessage());
        }
    }

    /**
     * 预览文档（主要用于图片）
     */
    @GetMapping("/preview")
    public void previewDocument(@RequestParam long id, HttpServletRequest request, HttpServletResponse response) {
        try {
            // 1. 验证文档ID
            if (id <= 0) {
                throw new BusinessException(ErrorCode.PARAMS_ERROR, "文档ID无效");
            }

            // 2. 获取当前用户
            User loginUser = userService.getLoginUser(request);

            // 3. 获取文档信息
            Document document = documentService.getById(id);
            ThrowUtils.throwIf(document == null, ErrorCode.NULL_ERROR, "文档不存在");

            // 4. 验证权限
            if (!document.getUserId().equals(loginUser.getId()) && !userService.isAdmin(loginUser)) {
                throw new BusinessException(ErrorCode.NO_AUTH, "无权访问该文档");
            }

            // 5. 获取文件路径
            String filePath = document.getFilePath();
            ThrowUtils.throwIf(filePath == null || filePath.isEmpty(), ErrorCode.NULL_ERROR, "文件路径不存在");

            // 6. 从RustFS获取文件输入流
            InputStream inputStream = rustFsTemplate.get(filePath);
            ThrowUtils.throwIf(inputStream == null, ErrorCode.SYSTEM_ERROR, "文件获取失败");

            // 7. 设置响应头
            // 根据文件类型设置合适的Content-Type
            String contentType = getContentType(document.getFileType());
            response.setContentType(contentType);
            response.setHeader("Content-Disposition", "inline; filename=" + URLEncoder.encode(document.getFileName(), "UTF-8"));
            response.setHeader("Content-Length", String.valueOf(document.getFileSize()));

            // 8. 写入响应输出流
            OutputStream outputStream = response.getOutputStream();
            byte[] buffer = new byte[1024 * 1024]; // 1MB buffer
            int length;
            while ((length = inputStream.read(buffer)) > 0) {
                outputStream.write(buffer, 0, length);
            }

            // 9. 关闭流
            outputStream.flush();
            outputStream.close();
            inputStream.close();
        } catch (Exception e) {
            log.error("预览文档失败", e);
            response.setStatus(HttpServletResponse.SC_INTERNAL_SERVER_ERROR);
        }
    }

    /**
     * 获取文件Content-Type
     */
    private String getContentType(String fileType) {
        switch (fileType.toLowerCase()) {
            case "jpg":
            case "jpeg":
                return "image/jpeg";
            case "png":
                return "image/png";
            case "gif":
                return "image/gif";
            case "webp":
                return "image/webp";
            case "bmp":
                return "image/bmp";
            case "tiff":
                return "image/tiff";
            case "pdf":
                return "application/pdf";
            case "txt":
                return "text/plain";
            case "docx":
                return "application/vnd.openxmlformats-officedocument.wordprocessingml.document";
            default:
                return "application/octet-stream";
        }
    }

    /**
     * 下载文档
     */
    @GetMapping("/download")
    public void downloadDocument(@RequestParam long id, HttpServletRequest request, HttpServletResponse response) {
        try {
            // 1. 验证文档ID
            if (id <= 0) {
                throw new BusinessException(ErrorCode.PARAMS_ERROR, "文档ID无效");
            }

            // 2. 获取当前用户
            User loginUser = userService.getLoginUser(request);

            // 3. 获取文档信息
            Document document = documentService.getById(id);
            ThrowUtils.throwIf(document == null, ErrorCode.NULL_ERROR, "文档不存在");

            // 4. 验证权限
            if (!document.getUserId().equals(loginUser.getId()) && !userService.isAdmin(loginUser)) {
                throw new BusinessException(ErrorCode.NO_AUTH, "无权访问该文档");
            }

            // 5. 获取文件路径
            String filePath = document.getFilePath();
            ThrowUtils.throwIf(filePath == null || filePath.isEmpty(), ErrorCode.NULL_ERROR, "文件路径不存在");

            // 6. 从RustFS获取文件输入流
            InputStream inputStream = rustFsTemplate.get(filePath);
            ThrowUtils.throwIf(inputStream == null, ErrorCode.SYSTEM_ERROR, "文件获取失败");

            // 7. 设置响应头
            response.setContentType("application/octet-stream");
            response.setHeader("Content-Disposition", "attachment; filename=" + URLEncoder.encode(document.getFileName(), "UTF-8"));
            response.setHeader("Content-Length", String.valueOf(document.getFileSize()));

            // 8. 写入响应输出流
            OutputStream outputStream = response.getOutputStream();
            byte[] buffer = new byte[1024 * 1024]; // 1MB buffer
            int length;
            while ((length = inputStream.read(buffer)) > 0) {
                outputStream.write(buffer, 0, length);
            }

            // 9. 关闭流
            outputStream.flush();
            outputStream.close();
            inputStream.close();

            log.info("用户 {} 下载文档成功，文档ID: {}, 文件名: {}", loginUser.getId(), id, document.getFileName());
        } catch (Exception e) {
            log.error("下载文档失败，文档ID: {}", id, e);
            // 如果是业务异常，直接抛出；否则返回系统错误
            if (e instanceof BusinessException) {
                throw (BusinessException) e;
            } else {
                throw new BusinessException(ErrorCode.SYSTEM_ERROR, "下载文档失败: " + e.getMessage());
            }
        }
    }

    /**
     * OCR识别接口
     * 重新解析文档，触发OCR功能
     */
    @PostMapping("/ocr/recognize")
    public BaseResponse<Boolean> ocrRecognize(@RequestParam Long documentId, HttpServletRequest request) {
        if (documentId == null || documentId <= 0) {
            throw new BusinessException(ErrorCode.PARAMS_ERROR, "文档ID不能为空");
        }

        try {
            // 1. 获取当前用户
            User loginUser = userService.getLoginUser(request);
            log.info("用户 {} 触发文档 {} 的OCR识别", loginUser.getId(), documentId);

            // 2. 获取文档信息
            Document document = documentService.getById(documentId);
            ThrowUtils.throwIf(document == null, ErrorCode.NULL_ERROR, "文档不存在");

            // 3. 验证权限
            if (!document.getUserId().equals(loginUser.getId()) && !userService.isAdmin(loginUser)) {
                throw new BusinessException(ErrorCode.NO_AUTH, "无权操作该文档");
            }

            // 4. 验证是否为图片文档
            String fileType = document.getFileType().toLowerCase();
            List<String> imageTypes = List.of("png", "jpg", "jpeg", "gif", "webp", "bmp", "tiff");
            if (!imageTypes.contains(fileType)) {
                throw new BusinessException(ErrorCode.PARAMS_ERROR, "该文档类型不支持OCR识别");
            }

            // 5. 设置文档状态为等待解析，触发重新解析
            document.setParseStatus(Document.PARSE_STATUS_WAITING);
            document.setContent(null); // 清空原有内容
            boolean updateResult = documentService.updateById(document);
            ThrowUtils.throwIf(!updateResult, ErrorCode.SYSTEM_ERROR, "更新文档状态失败");

            // 6. 调用文档服务的重新解析方法
            boolean parseResult = documentService.reparseDocument(document);
            ThrowUtils.throwIf(!parseResult, ErrorCode.SYSTEM_ERROR, "触发OCR识别失败");

            log.info("用户 {} 触发文档 {} 的OCR识别成功", loginUser.getId(), documentId);
            return ResultUtils.success(true);
        } catch (BusinessException e) {
            log.error("OCR识别业务异常: {}", e.getMessage());
            throw e;
        } catch (Exception e) {
            log.error("OCR识别失败，文档ID: {}", documentId, e);
            throw new BusinessException(ErrorCode.SYSTEM_ERROR, "OCR识别失败: " + e.getMessage());
        }
    }

    // 注入RustFS客户端，用于文件下载
    @Resource
    private fun.wgfun.wgdocument.Rustfs.RustfsS3 rustFsTemplate;
}