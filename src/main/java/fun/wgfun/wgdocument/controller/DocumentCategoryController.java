package fun.wgfun.wgdocument.controller;

import fun.wgfun.wgdocument.common.BaseResponse;
import fun.wgfun.wgdocument.common.ErrorCode;
import fun.wgfun.wgdocument.common.ResultUtils;
import fun.wgfun.wgdocument.exception.BusinessException;
import fun.wgfun.wgdocument.model.entity.DocumentCategory;
import fun.wgfun.wgdocument.model.entity.User;
import fun.wgfun.wgdocument.service.DocumentCategoryService;
import fun.wgfun.wgdocument.service.UserService;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.lang3.StringUtils;
import org.springframework.web.bind.annotation.*;

import jakarta.annotation.Resource;
import jakarta.servlet.http.HttpServletRequest;

import java.util.List;

/**
 * 文档分类Controller
 */
@RestController
@RequestMapping("/api/document/category")
@Slf4j
public class DocumentCategoryController {

    @Resource
    private DocumentCategoryService documentCategoryService;

    @Resource
    private UserService userService;

    /**
     * 创建分类
     */
    @PostMapping("/create")
    public BaseResponse<DocumentCategory> createCategory(@RequestBody DocumentCategory category, HttpServletRequest request) {
        if (category == null || StringUtils.isBlank(category.getCategoryName())) {
            throw new BusinessException(ErrorCode.PARAMS_ERROR, "分类名称不能为空");
        }

        // 获取当前用户
        User loginUser = userService.getLoginUser(request);
        category.setUserId(loginUser.getId());

        try {
            DocumentCategory createdCategory = documentCategoryService.createCategory(category);
            return ResultUtils.success(createdCategory);
        } catch (Exception e) {
            log.error("创建分类失败", e);
            throw new BusinessException(ErrorCode.SYSTEM_ERROR, "创建分类失败: " + e.getMessage());
        }
    }

    /**
     * 获取我的分类列表
     */
    @GetMapping("/my/list")
    public BaseResponse<List<DocumentCategory>> getMyCategories(HttpServletRequest request) {
        // 获取当前用户
        User loginUser = userService.getLoginUser(request);

        try {
            List<DocumentCategory> categories = documentCategoryService.getUserCategories(loginUser.getId());
            return ResultUtils.success(categories);
        } catch (Exception e) {
            log.error("获取分类列表失败", e);
            throw new BusinessException(ErrorCode.SYSTEM_ERROR, "获取分类列表失败: " + e.getMessage());
        }
    }

    /**
     * 更新分类
     */
    @PostMapping("/update")
    public BaseResponse<DocumentCategory> updateCategory(@RequestBody DocumentCategory category, HttpServletRequest request) {
        if (category == null || category.getId() == null) {
            throw new BusinessException(ErrorCode.PARAMS_ERROR, "分类ID不能为空");
        }

        // 获取当前用户
        User loginUser = userService.getLoginUser(request);

        try {
            // 检查分类是否属于当前用户
            DocumentCategory existingCategory = documentCategoryService.getById(category.getId());
            if (existingCategory == null) {
                throw new BusinessException(ErrorCode.NULL_ERROR, "分类不存在");
            }
            if (!existingCategory.getUserId().equals(loginUser.getId())) {
                throw new BusinessException(ErrorCode.NO_AUTH, "无权操作该分类");
            }

            DocumentCategory updatedCategory = documentCategoryService.updateCategory(category);
            return ResultUtils.success(updatedCategory);
        } catch (BusinessException e) {
            throw e;
        } catch (Exception e) {
            log.error("更新分类失败", e);
            throw new BusinessException(ErrorCode.SYSTEM_ERROR, "更新分类失败: " + e.getMessage());
        }
    }

    /**
     * 删除分类
     */
    @PostMapping("/delete")
    public BaseResponse<Boolean> deleteCategory(@RequestParam Long id, HttpServletRequest request) {
        if (id == null) {
            throw new BusinessException(ErrorCode.PARAMS_ERROR, "分类ID不能为空");
        }

        // 获取当前用户
        User loginUser = userService.getLoginUser(request);

        try {
            boolean deleted = documentCategoryService.deleteCategory(id, loginUser.getId());
            return ResultUtils.success(deleted);
        } catch (Exception e) {
            log.error("删除分类失败", e);
            throw new BusinessException(ErrorCode.SYSTEM_ERROR, "删除分类失败: " + e.getMessage());
        }
    }
}