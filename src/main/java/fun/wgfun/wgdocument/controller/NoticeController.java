package fun.wgfun.wgdocument.controller;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import fun.wgfun.wgdocument.annotation.AuthCheck;
import fun.wgfun.wgdocument.common.BaseResponse;
import fun.wgfun.wgdocument.common.DeleteRequest;
import fun.wgfun.wgdocument.common.ErrorCode;
import fun.wgfun.wgdocument.common.ResultUtils;
import fun.wgfun.wgdocument.exception.BusinessException;
import fun.wgfun.wgdocument.model.entity.Notice;
import fun.wgfun.wgdocument.model.entity.User;
import fun.wgfun.wgdocument.service.NoticeService;
import jakarta.annotation.Resource;
import jakarta.servlet.http.HttpServletRequest;
import lombok.extern.slf4j.Slf4j;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

import static fun.wgfun.wgdocument.constant.UserConstant.ADMIN_ROLE;

/**
 * 系统公告接口
 */
@RestController
@RequestMapping("/api/notice")
@Slf4j
public class NoticeController {

    @Resource
    private NoticeService noticeService;

    @Resource
    private fun.wgfun.wgdocument.service.UserService userService;

    /**
     * 获取公告列表（分页）- 支持前端两种调用方式
     */
    @GetMapping("/list/page")
    public BaseResponse<Page<Map<String, Object>>> getNoticePage(
            @RequestParam(defaultValue = "1") long pageNum,
            @RequestParam(required = false) Long current,
            @RequestParam(defaultValue = "10") long pageSize,
            @RequestParam(required = false) Integer status) {
        long actualPage = current != null ? current : pageNum;
        Page<Notice> noticePage = noticeService.getNoticePage(actualPage, pageSize, status);
        
        // 转换字段名以匹配前端
        Page<Map<String, Object>> resultPage = new Page<>(noticePage.getCurrent(), noticePage.getSize(), noticePage.getTotal());
        List<Map<String, Object>> records = noticePage.getRecords().stream().map(notice -> {
            Map<String, Object> map = new java.util.HashMap<>();
            map.put("id", notice.getId());
            map.put("noticeTitle", notice.getTitle());
            map.put("noticeContent", notice.getContent());
            map.put("status", notice.getStatus());
            map.put("createTime", notice.getCreateTime());
            map.put("updateTime", notice.getUpdateTime());
            return map;
        }).collect(java.util.stream.Collectors.toList());
        resultPage.setRecords(records);
        
        return ResultUtils.success(resultPage);
    }

    /**
     * 获取公告详情
     */
    @GetMapping("/detail/{id}")
    public BaseResponse<Notice> getNoticeDetail(@PathVariable Long id) {
        if (id == null || id <= 0) {
            throw new BusinessException(ErrorCode.PARAMS_ERROR);
        }
        Notice notice = noticeService.getNoticeById(id);
        if (notice == null) {
            throw new BusinessException(ErrorCode.NULL_ERROR, "公告不存在");
        }
        return ResultUtils.success(notice);
    }

    /**
     * 获取最新公告
     */
    @GetMapping("/latest")
    public BaseResponse<List<Notice>> getLatestNotices(
            @RequestParam(defaultValue = "5") int limit) {
        if (limit <= 0 || limit > 20) {
            throw new BusinessException(ErrorCode.PARAMS_ERROR, "获取数量超出限制");
        }
        List<Notice> latestNotices = noticeService.getLatestNotices(limit);
        return ResultUtils.success(latestNotices);
    }

    /**
     * 创建公告（仅管理员）- 支持前端字段名
     */
    @PostMapping("/add")
    @AuthCheck(mustRole = ADMIN_ROLE)
    public BaseResponse<Long> createNotice(@RequestBody Map<String, Object> requestBody, HttpServletRequest request) {
        if (requestBody == null) {
            throw new BusinessException(ErrorCode.PARAMS_ERROR);
        }
        
        String noticeTitle = (String) requestBody.get("noticeTitle");
        String noticeContent = (String) requestBody.get("noticeContent");
        Integer status = 1;
        if (requestBody.get("status") != null) {
            Object statusObj = requestBody.get("status");
            if (statusObj instanceof Boolean) {
                status = (Boolean) statusObj ? 1 : 0;
            } else if (statusObj instanceof Integer) {
                status = (Integer) statusObj;
            } else {
                // 尝试转换
                try {
                    status = Integer.parseInt(statusObj.toString());
                } catch (NumberFormatException e) {
                    status = 1;
                }
            }
        }
        
        if (noticeTitle == null || noticeContent == null) {
            throw new BusinessException(ErrorCode.PARAMS_ERROR, "标题和内容不能为空");
        }
        
        // 获取当前登录用户并设置发布者 ID
        User loginUser = userService.getLoginUser(request);
        
        Notice notice = new Notice();
        notice.setTitle(noticeTitle);
        notice.setContent(noticeContent);
        notice.setStatus(status);
        notice.setPublisherId(loginUser.getId());
        
        boolean result = noticeService.createNotice(notice);
        if (!result) {
            throw new BusinessException(ErrorCode.SYSTEM_ERROR, "创建公告失败");
        }
        return ResultUtils.success(notice.getId());
    }

    /**
     * 更新公告（仅管理员）- 支持前端字段名
     */
    @PostMapping("/update")
    @AuthCheck(mustRole = ADMIN_ROLE)
    public BaseResponse<Boolean> updateNotice(@RequestBody Map<String, Object> requestBody) {
        if (requestBody == null || requestBody.get("id") == null) {
            throw new BusinessException(ErrorCode.PARAMS_ERROR);
        }
        
        Long id = Long.valueOf(requestBody.get("id").toString());
        Notice notice = noticeService.getNoticeById(id);
        if (notice == null) {
            throw new BusinessException(ErrorCode.NULL_ERROR, "公告不存在");
        }
        
        if (requestBody.get("noticeTitle") != null) {
            notice.setTitle((String) requestBody.get("noticeTitle"));
        }
        if (requestBody.get("noticeContent") != null) {
            notice.setContent((String) requestBody.get("noticeContent"));
        }
        if (requestBody.get("status") != null) {
            Object statusObj = requestBody.get("status");
            Integer status = 1;
            if (statusObj instanceof Boolean) {
                status = (Boolean) statusObj ? 1 : 0;
            } else if (statusObj instanceof Integer) {
                status = (Integer) statusObj;
            } else {
                // 尝试转换
                try {
                    status = Integer.parseInt(statusObj.toString());
                } catch (NumberFormatException e) {
                    status = 1;
                }
            }
            notice.setStatus(status);
        }
        
        boolean result = noticeService.updateNotice(notice);
        if (!result) {
            throw new BusinessException(ErrorCode.SYSTEM_ERROR, "更新公告失败");
        }
        return ResultUtils.success(true);
    }

    /**
     * 删除公告（仅管理员）- 支持 DeleteRequest
     */
    @PostMapping("/delete")
    @AuthCheck(mustRole = ADMIN_ROLE)
    public BaseResponse<Boolean> deleteNotice(@RequestBody DeleteRequest deleteRequest) {
        if (deleteRequest == null || deleteRequest.getId() == null || deleteRequest.getId() <= 0) {
            throw new BusinessException(ErrorCode.PARAMS_ERROR);
        }
        boolean result = noticeService.deleteNotice(deleteRequest.getId());
        if (!result) {
            throw new BusinessException(ErrorCode.SYSTEM_ERROR, "删除公告失败");
        }
        return ResultUtils.success(true);
    }
    
    /**
     * 删除公告（仅管理员）- 保留路径变量方式以兼容旧接口
     */
    @PostMapping("/delete/{id}")
    @AuthCheck(mustRole = ADMIN_ROLE)
    public BaseResponse<Boolean> deleteNoticePath(@PathVariable Long id) {
        if (id == null || id <= 0) {
            throw new BusinessException(ErrorCode.PARAMS_ERROR);
        }
        boolean result = noticeService.deleteNotice(id);
        if (!result) {
            throw new BusinessException(ErrorCode.SYSTEM_ERROR, "删除公告失败");
        }
        return ResultUtils.success(true);
    }
}
