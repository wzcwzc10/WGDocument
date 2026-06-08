package fun.wgfun.wgdocument.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import fun.wgfun.wgdocument.common.ErrorCode;
import fun.wgfun.wgdocument.exception.BusinessException;
import fun.wgfun.wgdocument.mapper.KnowledgeBaseDocumentMapper;
import fun.wgfun.wgdocument.mapper.KnowledgeBaseMapper;
import fun.wgfun.wgdocument.model.dto.knowledgebase.KnowledgeBaseAddRequest;
import fun.wgfun.wgdocument.model.dto.knowledgebase.KnowledgeBaseUpdateRequest;
import fun.wgfun.wgdocument.model.entity.KnowledgeBase;
import fun.wgfun.wgdocument.model.entity.KnowledgeBaseDocument;
import fun.wgfun.wgdocument.model.entity.User;
import fun.wgfun.wgdocument.model.vo.KnowledgeBaseVO;
import fun.wgfun.wgdocument.service.KnowledgeBaseService;
import fun.wgfun.wgdocument.service.UserService;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.lang3.ObjectUtils;
import org.apache.commons.lang3.StringUtils;
import org.springframework.beans.BeanUtils;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import jakarta.annotation.Resource;
import java.util.ArrayList;
import java.util.List;
import java.util.stream.Collectors;

/**
 * 知识库服务实现类
 */
@Service
@Slf4j
public class KnowledgeBaseServiceImpl extends ServiceImpl<KnowledgeBaseMapper, KnowledgeBase> implements KnowledgeBaseService {

    @Resource
    private UserService userService;

    @Resource
    private KnowledgeBaseDocumentMapper knowledgeBaseDocumentMapper;

    @Override
    public Long createKnowledgeBase(KnowledgeBaseAddRequest request, Long userId) {
        // 参数校验
        if (request == null || userId == null) {
            throw new BusinessException(ErrorCode.PARAMS_ERROR);
        }

        String name = request.getName();
        if (StringUtils.isBlank(name)) {
            throw new BusinessException(ErrorCode.PARAMS_ERROR, "知识库名称不能为空");
        }

        // 检查名称是否已存在
        QueryWrapper<KnowledgeBase> queryWrapper = new QueryWrapper<>();
        queryWrapper.eq("name", name);
        queryWrapper.eq("userId", userId);
        queryWrapper.eq("isDelete", 0);
        if (this.count(queryWrapper) > 0) {
            throw new BusinessException(ErrorCode.PARAMS_ERROR, "知识库名称已存在");
        }

        // 创建知识库
        KnowledgeBase knowledgeBase = new KnowledgeBase();
        BeanUtils.copyProperties(request, knowledgeBase);
        knowledgeBase.setUserId(userId);
        knowledgeBase.setDocumentCount(0);
        if (knowledgeBase.getStatus() == null) {
            knowledgeBase.setStatus(0); // 默认正常状态
        }

        boolean saveResult = this.save(knowledgeBase);
        if (!saveResult) {
            throw new BusinessException(ErrorCode.SYSTEM_ERROR, "创建知识库失败");
        }

        return knowledgeBase.getId();
    }

    @Override
    public boolean updateKnowledgeBase(KnowledgeBaseUpdateRequest request, Long userId) {
        if (request == null || userId == null) {
            throw new BusinessException(ErrorCode.PARAMS_ERROR);
        }

        Long knowledgeBaseId = request.getId();
        if (knowledgeBaseId == null) {
            throw new BusinessException(ErrorCode.PARAMS_ERROR);
        }

        // 检查知识库是否存在
        KnowledgeBase knowledgeBase = this.getById(knowledgeBaseId);
        if (knowledgeBase == null || knowledgeBase.getIsDelete() == 1) {
            throw new BusinessException(ErrorCode.NOT_FOUND, "知识库不存在");
        }

        // 检查权限
        if (!knowledgeBase.getUserId().equals(userId)) {
            throw new BusinessException(ErrorCode.NO_AUTH, "无权限操作该知识库");
        }

        // 检查名称是否已存在（排除当前知识库）
        String name = request.getName();
        if (StringUtils.isNotBlank(name)) {
            QueryWrapper<KnowledgeBase> queryWrapper = new QueryWrapper<>();
            queryWrapper.eq("name", name);
            queryWrapper.eq("userId", userId);
            queryWrapper.ne("id", knowledgeBaseId);
            queryWrapper.eq("isDelete", 0);
            if (this.count(queryWrapper) > 0) {
                throw new BusinessException(ErrorCode.PARAMS_ERROR, "知识库名称已存在");
            }
        }

        // 更新知识库
        KnowledgeBase updateKnowledgeBase = new KnowledgeBase();
        BeanUtils.copyProperties(request, updateKnowledgeBase);
        updateKnowledgeBase.setId(knowledgeBaseId);

        return this.updateById(updateKnowledgeBase);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public boolean deleteKnowledgeBase(Long knowledgeBaseId, Long userId) {
        if (knowledgeBaseId == null || userId == null) {
            throw new BusinessException(ErrorCode.PARAMS_ERROR);
        }

        // 检查知识库是否存在
        KnowledgeBase knowledgeBase = this.getById(knowledgeBaseId);
        if (knowledgeBase == null || knowledgeBase.getIsDelete() == 1) {
            throw new BusinessException(ErrorCode.NOT_FOUND, "知识库不存在");
        }

        // 检查权限
        if (!knowledgeBase.getUserId().equals(userId)) {
            throw new BusinessException(ErrorCode.NO_AUTH, "无权限操作该知识库");
        }

        // 删除知识库中的所有文档关联
        knowledgeBaseDocumentMapper.deleteByKnowledgeBaseId(knowledgeBaseId);

        // 删除知识库
        return this.removeById(knowledgeBaseId);
    }

    @Override
    public KnowledgeBaseVO getKnowledgeBaseVO(Long knowledgeBaseId) {
        if (knowledgeBaseId == null) {
            throw new BusinessException(ErrorCode.PARAMS_ERROR);
        }

        KnowledgeBase knowledgeBase = this.getById(knowledgeBaseId);
        if (knowledgeBase == null || knowledgeBase.getIsDelete() == 1) {
            throw new BusinessException(ErrorCode.NOT_FOUND, "知识库不存在");
        }

        return convertToVO(knowledgeBase);
    }

    @Override
    public List<KnowledgeBaseVO> getUserKnowledgeBases(Long userId) {
        if (userId == null) {
            throw new BusinessException(ErrorCode.PARAMS_ERROR);
        }

        QueryWrapper<KnowledgeBase> queryWrapper = new QueryWrapper<>();
        queryWrapper.eq("userId", userId);
        queryWrapper.eq("isDelete", 0);
        queryWrapper.orderByDesc("createTime");

        List<KnowledgeBase> knowledgeBaseList = this.list(queryWrapper);
        return knowledgeBaseList.stream().map(this::convertToVO).collect(Collectors.toList());
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public boolean addDocumentsToKnowledgeBase(Long knowledgeBaseId, List<Long> documentIds, Long userId) {
        if (knowledgeBaseId == null || documentIds == null || documentIds.isEmpty() || userId == null) {
            throw new BusinessException(ErrorCode.PARAMS_ERROR);
        }

        // 检查知识库是否存在
        KnowledgeBase knowledgeBase = this.getById(knowledgeBaseId);
        if (knowledgeBase == null || knowledgeBase.getIsDelete() == 1) {
            throw new BusinessException(ErrorCode.NOT_FOUND, "知识库不存在");
        }

        // 检查权限
        if (!knowledgeBase.getUserId().equals(userId)) {
            throw new BusinessException(ErrorCode.NO_AUTH, "无权限操作该知识库");
        }

        // 批量创建关联关系
        List<KnowledgeBaseDocument> relations = new ArrayList<>();
        for (Long documentId : documentIds) {
            KnowledgeBaseDocument relation = new KnowledgeBaseDocument();
            relation.setKnowledgeBaseId(knowledgeBaseId);
            relation.setDocumentId(documentId);
            relations.add(relation);
        }

        int insertCount = knowledgeBaseDocumentMapper.batchInsert(relations);

        // 更新知识库文档数量
        updateDocumentCount(knowledgeBaseId);

        return insertCount == documentIds.size();
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public boolean removeDocumentFromKnowledgeBase(Long knowledgeBaseId, Long documentId, Long userId) {
        if (knowledgeBaseId == null || documentId == null || userId == null) {
            throw new BusinessException(ErrorCode.PARAMS_ERROR);
        }

        // 检查知识库是否存在
        KnowledgeBase knowledgeBase = this.getById(knowledgeBaseId);
        if (knowledgeBase == null || knowledgeBase.getIsDelete() == 1) {
            throw new BusinessException(ErrorCode.NOT_FOUND, "知识库不存在");
        }

        // 检查权限
        if (!knowledgeBase.getUserId().equals(userId)) {
            throw new BusinessException(ErrorCode.NO_AUTH, "无权限操作该知识库");
        }

        int deleteCount = knowledgeBaseDocumentMapper.deleteByKnowledgeBaseIdAndDocumentId(knowledgeBaseId, documentId);

        // 更新知识库文档数量
        updateDocumentCount(knowledgeBaseId);

        return deleteCount > 0;
    }

    @Override
    public List<Long> getDocumentsInKnowledgeBase(Long knowledgeBaseId) {
        if (knowledgeBaseId == null) {
            throw new BusinessException(ErrorCode.PARAMS_ERROR);
        }

        // 检查知识库是否存在
        KnowledgeBase knowledgeBase = this.getById(knowledgeBaseId);
        if (knowledgeBase == null || knowledgeBase.getIsDelete() == 1) {
            throw new BusinessException(ErrorCode.NOT_FOUND, "知识库不存在");
        }

        return knowledgeBaseDocumentMapper.selectDocumentIdsByKnowledgeBaseId(knowledgeBaseId);
    }

    @Override
    public void updateDocumentCount(Long knowledgeBaseId) {
        if (knowledgeBaseId == null) {
            throw new BusinessException(ErrorCode.PARAMS_ERROR);
        }

        List<Long> documentIds = knowledgeBaseDocumentMapper.selectDocumentIdsByKnowledgeBaseId(knowledgeBaseId);
        int documentCount = documentIds.size();

        KnowledgeBase updateKnowledgeBase = new KnowledgeBase();
        updateKnowledgeBase.setId(knowledgeBaseId);
        updateKnowledgeBase.setDocumentCount(documentCount);

        this.updateById(updateKnowledgeBase);
    }

    /**
     * 将知识库实体转换为VO
     *
     * @param knowledgeBase 知识库实体
     * @return 知识库VO
     */
    private KnowledgeBaseVO convertToVO(KnowledgeBase knowledgeBase) {
        if (knowledgeBase == null) {
            return null;
        }

        KnowledgeBaseVO knowledgeBaseVO = new KnowledgeBaseVO();
        BeanUtils.copyProperties(knowledgeBase, knowledgeBaseVO);

        // 获取创建用户名
        User user = userService.getById(knowledgeBase.getUserId());
        if (user != null) {
            knowledgeBaseVO.setUserName(user.getUserName());
        }

        return knowledgeBaseVO;
    }
}