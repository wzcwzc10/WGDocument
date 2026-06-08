package fun.wgfun.wgdocument.controller;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import fun.wgfun.wgdocument.annotation.AuthCheck;
import fun.wgfun.wgdocument.common.BaseResponse;
import fun.wgfun.wgdocument.common.DeleteRequest;
import fun.wgfun.wgdocument.common.ErrorCode;
import fun.wgfun.wgdocument.common.ResultUtils;
import fun.wgfun.wgdocument.exception.BusinessException;
import fun.wgfun.wgdocument.model.entity.User;
import fun.wgfun.wgdocument.model.entity.UserQuota;
import fun.wgfun.wgdocument.service.UserQuotaService;
import fun.wgfun.wgdocument.service.UserService;
import jakarta.annotation.Resource;
import jakarta.servlet.http.HttpServletRequest;
import lombok.extern.slf4j.Slf4j;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

import static fun.wgfun.wgdocument.constant.UserConstant.ADMIN_ROLE;

/**
 * 用户接口配额管理Controller
 */
@RestController
@RequestMapping("/api/userQuota")
@Slf4j
public class UserQuotaController {

    @Resource
    private UserQuotaService userQuotaService;
    
    @Resource
    private UserService userService;

    /**
     * 获取用户配额列表（分页）- 支持前端调用
     */
    @GetMapping("/list/page")
    @AuthCheck(mustRole = ADMIN_ROLE)
    public BaseResponse<Page<Map<String, Object>>> getUserQuotaPageGet(
            @RequestParam(defaultValue = "1") long pageNum,
            @RequestParam(required = false) Long current,
            @RequestParam(defaultValue = "10") long pageSize,
            @RequestParam(required = false) Long userId) {
        long actualPage = current != null ? current : pageNum;
        Page<UserQuota> quotaPage = userQuotaService.getUserQuotaPage(actualPage, pageSize, userId);
        
        // 转换并关联用户数据
        Page<Map<String, Object>> resultPage = new Page<>(quotaPage.getCurrent(), quotaPage.getSize(), quotaPage.getTotal());
        List<Map<String, Object>> records = quotaPage.getRecords().stream().map(quota -> {
            Map<String, Object> map = new java.util.HashMap<>();
            map.put("id", quota.getId());
            map.put("userId", quota.getUserId());
            map.put("totalQuota", quota.getTotalQuota());
            map.put("usedQuota", quota.getUsedQuota());
            map.put("createTime", quota.getCreateTime());
            
            // 关联用户信息
            User user = userService.getById(quota.getUserId());
            if (user != null) {
                map.put("userAccount", user.getUserAccount());
                map.put("userName", user.getUserName());
            }
            
            return map;
        }).collect(java.util.stream.Collectors.toList());
        resultPage.setRecords(records);
        
        return ResultUtils.success(resultPage);
    }
    
    /**
     * 获取用户配额列表（分页）- 支持 POST 方式
     */
    @PostMapping("/list/page")
    @AuthCheck(mustRole = ADMIN_ROLE)
    public BaseResponse<Page<Map<String, Object>>> getUserQuotaPagePost(@RequestBody Map<String, Object> requestBody) {
        long current = requestBody.get("current") != null ? Long.parseLong(requestBody.get("current").toString()) : 1;
        long pageSize = requestBody.get("pageSize") != null ? Long.parseLong(requestBody.get("pageSize").toString()) : 10;
        Long userId = requestBody.get("userId") != null ? Long.parseLong(requestBody.get("userId").toString()) : null;
        
        Page<UserQuota> quotaPage = userQuotaService.getUserQuotaPage(current, pageSize, userId);
        
        // 转换并关联用户数据
        Page<Map<String, Object>> resultPage = new Page<>(quotaPage.getCurrent(), quotaPage.getSize(), quotaPage.getTotal());
        List<Map<String, Object>> records = quotaPage.getRecords().stream().map(quota -> {
            Map<String, Object> map = new java.util.HashMap<>();
            map.put("id", quota.getId());
            map.put("userId", quota.getUserId());
            map.put("totalQuota", quota.getTotalQuota());
            map.put("usedQuota", quota.getUsedQuota());
            map.put("createTime", quota.getCreateTime());
            
            // 关联用户信息
            User user = userService.getById(quota.getUserId());
            if (user != null) {
                map.put("userAccount", user.getUserAccount());
                map.put("userName", user.getUserName());
            }
            
            return map;
        }).collect(java.util.stream.Collectors.toList());
        resultPage.setRecords(records);
        
        return ResultUtils.success(resultPage);
    }

    /**
     * 获取用户配额详情
     */
    @GetMapping("/detail/{id}")
    @AuthCheck(mustRole = ADMIN_ROLE)
    public BaseResponse<UserQuota> getUserQuotaDetail(@PathVariable Long id) {
        if (id == null || id <= 0) {
            throw new BusinessException(ErrorCode.PARAMS_ERROR);
        }
        UserQuota userQuota = userQuotaService.getById(id);
        if (userQuota == null) {
            throw new BusinessException(ErrorCode.NULL_ERROR, "用户配额不存在");
        }
        return ResultUtils.success(userQuota);
    }

    /**
     * 为用户设置配额
     */
    @PostMapping("/set")
    @AuthCheck(mustRole = ADMIN_ROLE)
    public BaseResponse<Boolean> setUserQuota(@RequestBody UserQuota userQuota) {
        if (userQuota == null || userQuota.getUserId() == null || userQuota.getTotalQuota() == null) {
            throw new BusinessException(ErrorCode.PARAMS_ERROR);
        }
        boolean result = userQuotaService.setUserQuota(userQuota.getUserId(), userQuota.getTotalQuota());
        if (!result) {
            throw new BusinessException(ErrorCode.SYSTEM_ERROR, "设置用户配额失败");
        }
        return ResultUtils.success(true);
    }
    
    /**
     * 新增用户配额（前端调用
     */
    @PostMapping("/add")
    @AuthCheck(mustRole = ADMIN_ROLE)
    public BaseResponse<Boolean> addUserQuota(@RequestBody Map<String, Object> requestBody) {
        if (requestBody == null || requestBody.get("userId") == null || requestBody.get("totalQuota") == null) {
            throw new BusinessException(ErrorCode.PARAMS_ERROR);
        }
        Long userId = Long.parseLong(requestBody.get("userId").toString());
        Integer totalQuota = Integer.parseInt(requestBody.get("totalQuota").toString());
        
        boolean result = userQuotaService.setUserQuota(userId, totalQuota);
        if (!result) {
            throw new BusinessException(ErrorCode.SYSTEM_ERROR, "新增用户配额失败");
        }
        return ResultUtils.success(true);
    }
    
    /**
     * 更新用户配额
     */
    @PostMapping("/update")
    @AuthCheck(mustRole = ADMIN_ROLE)
    public BaseResponse<Boolean> updateUserQuota(@RequestBody Map<String, Object> requestBody) {
        if (requestBody == null || requestBody.get("id") == null) {
            throw new BusinessException(ErrorCode.PARAMS_ERROR);
        }
        
        Long id = Long.parseLong(requestBody.get("id").toString());
        UserQuota userQuota = userQuotaService.getById(id);
        if (userQuota == null) {
            throw new BusinessException(ErrorCode.NULL_ERROR, "用户配额不存在");
        }
        
        if (requestBody.get("totalQuota") != null) {
            Integer totalQuota = Integer.parseInt(requestBody.get("totalQuota").toString());
            userQuota.setTotalQuota(totalQuota);
            userQuota.setRemainingQuota(totalQuota - userQuota.getUsedQuota());
        }
        if (requestBody.get("usedQuota") != null) {
            Integer usedQuota = Integer.parseInt(requestBody.get("usedQuota").toString());
            userQuota.setUsedQuota(usedQuota);
            userQuota.setRemainingQuota(userQuota.getTotalQuota() - usedQuota);
        }
        
        boolean result = userQuotaService.updateById(userQuota);
        if (!result) {
            throw new BusinessException(ErrorCode.SYSTEM_ERROR, "更新用户配额失败");
        }
        return ResultUtils.success(true);
    }

    /**
     * 重置用户配额 - 路径变量方式
     */
    @PostMapping("/reset/{userId}")
    @AuthCheck(mustRole = ADMIN_ROLE)
    public BaseResponse<Boolean> resetUserQuotaPath(@PathVariable Long userId) {
        if (userId == null || userId <= 0) {
            throw new BusinessException(ErrorCode.PARAMS_ERROR);
        }
        boolean result = userQuotaService.resetUserQuota(userId);
        if (!result) {
            throw new BusinessException(ErrorCode.SYSTEM_ERROR, "重置用户配额失败");
        }
        return ResultUtils.success(true);
    }
    
    /**
     * 重置用户配额 - 前端调用方式
     */
    @PostMapping("/reset")
    @AuthCheck(mustRole = ADMIN_ROLE)
    public BaseResponse<Boolean> resetUserQuota(@RequestBody Map<String, Object> requestBody) {
        if (requestBody == null || requestBody.get("userId") == null) {
            throw new BusinessException(ErrorCode.PARAMS_ERROR);
        }
        Long userId = Long.parseLong(requestBody.get("userId").toString());
        
        boolean result = userQuotaService.resetUserQuota(userId);
        if (!result) {
            throw new BusinessException(ErrorCode.SYSTEM_ERROR, "重置用户配额失败");
        }
        return ResultUtils.success(true);
    }

    /**
     * 删除用户配额 - 路径变量方式
     */
    @PostMapping("/delete/{id}")
    @AuthCheck(mustRole = ADMIN_ROLE)
    public BaseResponse<Boolean> deleteUserQuotaPath(@PathVariable Long id) {
        if (id == null || id <= 0) {
            throw new BusinessException(ErrorCode.PARAMS_ERROR);
        }
        boolean result = userQuotaService.removeById(id);
        if (!result) {
            throw new BusinessException(ErrorCode.SYSTEM_ERROR, "删除用户配额失败");
        }
        return ResultUtils.success(true);
    }
    
    /**
     * 删除用户配额 - DeleteRequest 方式
     */
    @PostMapping("/delete")
    @AuthCheck(mustRole = ADMIN_ROLE)
    public BaseResponse<Boolean> deleteUserQuota(@RequestBody DeleteRequest deleteRequest) {
        if (deleteRequest == null || deleteRequest.getId() == null || deleteRequest.getId() <= 0) {
            throw new BusinessException(ErrorCode.PARAMS_ERROR);
        }
        boolean result = userQuotaService.removeById(deleteRequest.getId());
        if (!result) {
            throw new BusinessException(ErrorCode.SYSTEM_ERROR, "删除用户配额失败");
        }
        return ResultUtils.success(true);
    }
    
    /**
     * 获取当前用户的配额信息
     */
    @GetMapping("/current")
    public BaseResponse<UserQuota> getCurrentUserQuota(HttpServletRequest request) {
        User user = userService.getLoginUser(request);
        UserQuota userQuota = userQuotaService.getUserQuotaByUserId(user.getId());
        return ResultUtils.success(userQuota);
    }
}