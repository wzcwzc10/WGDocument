package fun.wgfun.wgdocument.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import fun.wgfun.wgdocument.mapper.DocumentCategoryMapper;
import fun.wgfun.wgdocument.model.entity.DocumentCategory;
import fun.wgfun.wgdocument.service.DocumentCategoryService;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.lang3.StringUtils;
import org.springframework.stereotype.Service;

import java.util.Date;
import java.util.List;

/**
 * 文档分类Service实现
 */
@Service
@Slf4j
public class DocumentCategoryServiceImpl extends ServiceImpl<DocumentCategoryMapper, DocumentCategory> implements DocumentCategoryService {

    @Override
    public DocumentCategory createCategory(DocumentCategory category) {
        if (category == null || StringUtils.isBlank(category.getCategoryName())) {
            throw new IllegalArgumentException("分类名称不能为空");
        }

        // 设置默认值
        if (category.getParentId() == null) {
            category.setParentId(0L); // 0表示根分类
        }
        if (category.getSortOrder() == null) {
            category.setSortOrder(0);
        }
        if (category.getIsDelete() == null) {
            category.setIsDelete(0);
        }

        // 设置时间
        Date now = new Date();
        category.setCreateTime(now);
        category.setUpdateTime(now);

        boolean saved = save(category);
        if (!saved) {
            throw new RuntimeException("创建分类失败");
        }

        log.info("创建分类成功，分类ID: {}, 分类名称: {}", category.getId(), category.getCategoryName());
        return category;
    }

    @Override
    public List<DocumentCategory> getUserCategories(Long userId) {
        if (userId == null) {
            throw new IllegalArgumentException("用户ID不能为空");
        }

        QueryWrapper<DocumentCategory> queryWrapper = new QueryWrapper<>();
        queryWrapper.eq("userId", userId)
                .eq("isDelete", 0)
                .orderByAsc("sortOrder")
                .orderByDesc("createTime");

        return list(queryWrapper);
    }

    @Override
    public DocumentCategory updateCategory(DocumentCategory category) {
        if (category == null || category.getId() == null) {
            throw new IllegalArgumentException("分类ID不能为空");
        }

        // 检查分类是否存在
        DocumentCategory existingCategory = getById(category.getId());
        if (existingCategory == null) {
            throw new RuntimeException("分类不存在");
        }

        // 更新字段
        if (StringUtils.isNotBlank(category.getCategoryName())) {
            existingCategory.setCategoryName(category.getCategoryName());
        }
        if (category.getParentId() != null) {
            existingCategory.setParentId(category.getParentId());
        }
        if (StringUtils.isNotBlank(category.getDescription())) {
            existingCategory.setDescription(category.getDescription());
        }
        if (category.getSortOrder() != null) {
            existingCategory.setSortOrder(category.getSortOrder());
        }

        // 更新时间
        existingCategory.setUpdateTime(new Date());

        boolean updated = updateById(existingCategory);
        if (!updated) {
            throw new RuntimeException("更新分类失败");
        }

        log.info("更新分类成功，分类ID: {}", category.getId());
        return existingCategory;
    }

    @Override
    public boolean deleteCategory(Long id, Long userId) {
        if (id == null || userId == null) {
            throw new IllegalArgumentException("分类ID和用户ID不能为空");
        }

        // 检查分类是否存在且属于该用户
        DocumentCategory category = getById(id);
        if (category == null) {
            throw new RuntimeException("分类不存在");
        }
        if (!category.getUserId().equals(userId)) {
            throw new RuntimeException("无权删除该分类");
        }

        // 软删除
        category.setIsDelete(1);
        category.setUpdateTime(new Date());

        boolean deleted = updateById(category);
        if (deleted) {
            log.info("删除分类成功，分类ID: {}", id);
        } else {
            log.error("删除分类失败，分类ID: {}", id);
        }

        return deleted;
    }

    @Override
    public String getCategoryNameById(Long id) {
        if (id == null) {
            return null;
        }
        DocumentCategory category = getById(id);
        return category != null ? category.getCategoryName() : null;
    }
}