package fun.wgfun.wgdocument.service;

import com.baomidou.mybatisplus.extension.service.IService;
import fun.wgfun.wgdocument.model.entity.DocumentCategory;

import java.util.List;

/**
 * 文档分类Service
 */
public interface DocumentCategoryService extends IService<DocumentCategory> {
    /**
     * 创建分类
     * @param category 分类信息
     * @return 创建的分类
     */
    DocumentCategory createCategory(DocumentCategory category);

    /**
     * 获取用户的所有分类
     * @param userId 用户ID
     * @return 分类列表
     */
    List<DocumentCategory> getUserCategories(Long userId);

    /**
     * 更新分类
     * @param category 分类信息
     * @return 更新后的分类
     */
    DocumentCategory updateCategory(DocumentCategory category);

    /**
     * 删除分类
     * @param id 分类ID
     * @param userId 用户ID
     * @return 是否删除成功
     */
    boolean deleteCategory(Long id, Long userId);

    /**
     * 根据分类ID获取分类名称
     * @param id 分类ID
     * @return 分类名称，不存在则返回null
     */
    String getCategoryNameById(Long id);
}