package fun.wgfun.wgdocument.controller;

import fun.wgfun.wgdocument.common.BaseResponse;
import fun.wgfun.wgdocument.common.ResultUtils;
import fun.wgfun.wgdocument.model.dto.knowledgebase.KnowledgeBaseAddRequest;
import fun.wgfun.wgdocument.model.dto.knowledgebase.KnowledgeBaseDocumentAddRequest;
import fun.wgfun.wgdocument.model.dto.knowledgebase.KnowledgeBaseQueryRequest;
import fun.wgfun.wgdocument.model.dto.knowledgebase.KnowledgeBaseUpdateRequest;
import fun.wgfun.wgdocument.model.entity.User;
import fun.wgfun.wgdocument.model.vo.KnowledgeBaseVO;
import fun.wgfun.wgdocument.service.KnowledgeBaseService;
import fun.wgfun.wgdocument.service.QuestionAnswerService;
import fun.wgfun.wgdocument.service.UserService;
import java.util.Map;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

import java.util.List;

import jakarta.servlet.http.HttpServletRequest;

/**
 * 知识库控制器
 */
@RestController
@RequestMapping("/knowledgebase")
@Slf4j
public class KnowledgeBaseController {

    @Autowired
    private KnowledgeBaseService knowledgeBaseService;

    @Autowired
    private UserService userService;

    @Autowired
    private QuestionAnswerService questionAnswerService;

    /**
     * 创建知识库
     *
     * @param request 知识库创建请求
     * @param httpServletRequest HTTP请求
     * @return 知识库ID
     */
    @PostMapping("/add")
    public BaseResponse<Long> addKnowledgeBase(@RequestBody KnowledgeBaseAddRequest request, HttpServletRequest httpServletRequest) {
        User loginUser = userService.getLoginUser(httpServletRequest);
        Long knowledgeBaseId = knowledgeBaseService.createKnowledgeBase(request, loginUser.getId());
        return ResultUtils.success(knowledgeBaseId);
    }

    /**
     * 更新知识库
     *
     * @param request 知识库更新请求
     * @param httpServletRequest HTTP请求
     * @return 是否更新成功
     */
    @PostMapping("/update")
    public BaseResponse<Boolean> updateKnowledgeBase(@RequestBody KnowledgeBaseUpdateRequest request, HttpServletRequest httpServletRequest) {
        User loginUser = userService.getLoginUser(httpServletRequest);
        boolean result = knowledgeBaseService.updateKnowledgeBase(request, loginUser.getId());
        return ResultUtils.success(result);
    }

    /**
     * 删除知识库
     *
     * @param knowledgeBaseId 知识库ID
     * @param httpServletRequest HTTP请求
     * @return 是否删除成功
     */
    @DeleteMapping("/delete")
    public BaseResponse<Boolean> deleteKnowledgeBase(@RequestParam Long knowledgeBaseId, HttpServletRequest httpServletRequest) {
        User loginUser = userService.getLoginUser(httpServletRequest);
        boolean result = knowledgeBaseService.deleteKnowledgeBase(knowledgeBaseId, loginUser.getId());
        return ResultUtils.success(result);
    }

    /**
     * 获取知识库详情
     *
     * @param knowledgeBaseId 知识库ID
     * @return 知识库VO
     */
    @GetMapping("/detail")
    public BaseResponse<KnowledgeBaseVO> getKnowledgeBaseDetail(@RequestParam Long knowledgeBaseId) {
        KnowledgeBaseVO knowledgeBaseVO = knowledgeBaseService.getKnowledgeBaseVO(knowledgeBaseId);
        return ResultUtils.success(knowledgeBaseVO);
    }

    /**
     * 获取用户的知识库列表
     *
     * @param httpServletRequest HTTP请求
     * @return 知识库VO列表
     */
    @GetMapping("/list")
    public BaseResponse<List<KnowledgeBaseVO>> getUserKnowledgeBases(HttpServletRequest httpServletRequest) {
        User loginUser = userService.getLoginUser(httpServletRequest);
        List<KnowledgeBaseVO> knowledgeBaseVOList = knowledgeBaseService.getUserKnowledgeBases(loginUser.getId());
        return ResultUtils.success(knowledgeBaseVOList);
    }

    /**
     * 向知识库添加文档
     *
     * @param request 知识库添加文档请求
     * @param httpServletRequest HTTP请求
     * @return 是否添加成功
     */
    @PostMapping("/addDocuments")
    public BaseResponse<Boolean> addDocumentsToKnowledgeBase(@RequestBody KnowledgeBaseDocumentAddRequest request, HttpServletRequest httpServletRequest) {
        User loginUser = userService.getLoginUser(httpServletRequest);
        boolean result = knowledgeBaseService.addDocumentsToKnowledgeBase(request.getKnowledgeBaseId(), request.getDocumentIds(), loginUser.getId());
        return ResultUtils.success(result);
    }

    /**
     * 从知识库移除文档
     *
     * @param knowledgeBaseId 知识库ID
     * @param documentId 文档ID
     * @param httpServletRequest HTTP请求
     * @return 是否移除成功
     */
    @DeleteMapping("/removeDocument")
    public BaseResponse<Boolean> removeDocumentFromKnowledgeBase(@RequestParam Long knowledgeBaseId, @RequestParam Long documentId, HttpServletRequest httpServletRequest) {
        User loginUser = userService.getLoginUser(httpServletRequest);
        boolean result = knowledgeBaseService.removeDocumentFromKnowledgeBase(knowledgeBaseId, documentId, loginUser.getId());
        return ResultUtils.success(result);
    }

    /**
     * 获取知识库中的文档列表
     *
     * @param knowledgeBaseId 知识库ID
     * @return 文档ID列表
     */
    @GetMapping("/documents")
    public BaseResponse<List<Long>> getDocumentsInKnowledgeBase(@RequestParam Long knowledgeBaseId) {
        List<Long> documentIds = knowledgeBaseService.getDocumentsInKnowledgeBase(knowledgeBaseId);
        return ResultUtils.success(documentIds);
    }

    /**
     * 基于知识库的智能问答
     *
     * @param knowledgeBaseId 知识库ID
     * @param question 问题
     * @param topK 相关文档数量
     * @param request HTTP请求
     * @return 问答结果
     */
    @GetMapping("/ask")
    public BaseResponse<Map<String, Object>> askKnowledgeBase(@RequestParam Long knowledgeBaseId, @RequestParam String question, @RequestParam(required = false) Integer topK, HttpServletRequest request) {
        User loginUser = userService.getLoginUser(request);
        Map<String, Object> result = questionAnswerService.answerQuestionInKnowledgeBase(knowledgeBaseId, question, topK, loginUser.getId());
        return ResultUtils.success(result);
    }

    /**
     * 基于多个知识库的智能问答
     *
     * @param knowledgeBaseIds 知识库ID列表
     * @param question 问题
     * @param topK 相关文档数量
     * @param request HTTP请求
     * @return 问答结果
     */
    @PostMapping("/ask/multiple")
    public BaseResponse<Map<String, Object>> askMultipleKnowledgeBases(@RequestParam List<Long> knowledgeBaseIds, @RequestParam String question, @RequestParam(required = false) Integer topK, HttpServletRequest request) {
        User loginUser = userService.getLoginUser(request);
        Map<String, Object> result = questionAnswerService.answerQuestionInKnowledgeBases(knowledgeBaseIds, question, topK, loginUser.getId());
        return ResultUtils.success(result);
    }
}