package fun.wgfun.wgdocument.service;

import com.baomidou.mybatisplus.extension.service.IService;
import fun.wgfun.wgdocument.model.dto.knowledgebase.KnowledgeBaseAddRequest;
import fun.wgfun.wgdocument.model.dto.knowledgebase.KnowledgeBaseUpdateRequest;
import fun.wgfun.wgdocument.model.entity.KnowledgeBase;
import fun.wgfun.wgdocument.model.vo.KnowledgeBaseVO;

import java.util.List;

/**
 * 知识库服务接口
 */
public interface KnowledgeBaseService extends IService<KnowledgeBase> {
    /**
     * 创建知识库
     *
     * @param request 知识库创建请求
     * @param userId 创建用户ID
     * @return 知识库ID
     */
    Long createKnowledgeBase(KnowledgeBaseAddRequest request, Long userId);

    /**
     * 更新知识库
     *
     * @param request 知识库更新请求
     * @param userId 操作用户ID
     * @return 是否更新成功
     */
    boolean updateKnowledgeBase(KnowledgeBaseUpdateRequest request, Long userId);

    /**
     * 删除知识库
     *
     * @param knowledgeBaseId 知识库ID
     * @param userId 操作用户ID
     * @return 是否删除成功
     */
    boolean deleteKnowledgeBase(Long knowledgeBaseId, Long userId);

    /**
     * 获取知识库详情
     *
     * @param knowledgeBaseId 知识库ID
     * @return 知识库VO
     */
    KnowledgeBaseVO getKnowledgeBaseVO(Long knowledgeBaseId);

    /**
     * 获取用户的知识库列表
     *
     * @param userId 用户ID
     * @return 知识库VO列表
     */
    List<KnowledgeBaseVO> getUserKnowledgeBases(Long userId);

    /**
     * 向知识库添加文档
     *
     * @param knowledgeBaseId 知识库ID
     * @param documentIds 文档ID列表
     * @param userId 操作用户ID
     * @return 是否添加成功
     */
    boolean addDocumentsToKnowledgeBase(Long knowledgeBaseId, List<Long> documentIds, Long userId);

    /**
     * 从知识库移除文档
     *
     * @param knowledgeBaseId 知识库ID
     * @param documentId 文档ID
     * @param userId 操作用户ID
     * @return 是否移除成功
     */
    boolean removeDocumentFromKnowledgeBase(Long knowledgeBaseId, Long documentId, Long userId);

    /**
     * 获取知识库中的文档列表
     *
     * @param knowledgeBaseId 知识库ID
     * @return 文档ID列表
     */
    List<Long> getDocumentsInKnowledgeBase(Long knowledgeBaseId);

    /**
     * 更新知识库的文档数量
     *
     * @param knowledgeBaseId 知识库ID
     */
    void updateDocumentCount(Long knowledgeBaseId);
}