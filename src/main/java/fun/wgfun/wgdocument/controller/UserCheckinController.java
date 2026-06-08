package fun.wgfun.wgdocument.controller;

import fun.wgfun.wgdocument.common.BaseResponse;
import fun.wgfun.wgdocument.common.ErrorCode;
import fun.wgfun.wgdocument.common.ResultUtils;
import fun.wgfun.wgdocument.model.entity.User;
import fun.wgfun.wgdocument.service.UserCheckinService;
import fun.wgfun.wgdocument.service.UserQuotaService;
import fun.wgfun.wgdocument.service.UserService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

import jakarta.servlet.http.HttpServletRequest;

import java.util.HashMap;
import java.util.Map;

/**
 * 用户签到Controller
 */
@RestController
@RequestMapping("/api/user/checkin")
public class UserCheckinController {

    @Autowired
    private UserCheckinService userCheckinService;

    @Autowired
    private UserService userService;

    @Autowired
    private UserQuotaService userQuotaService;

    /**
     * 用户签到
     *
     * @param request 请求
     * @return 签到结果
     */
    @PostMapping
    public BaseResponse<Integer> doCheckin(HttpServletRequest request) {
        // 获取当前登录用户
        User user = userService.getLoginUser(request);
        if (user == null) {
            return ResultUtils.error(ErrorCode.NOT_LOGIN);
        }

        // 执行签到
        Integer rewardQuota = userCheckinService.checkin(user.getId());
        return ResultUtils.success(rewardQuota);
    }

    /**
     * 获取用户签到状态和配额
     *
     * @param request 请求
     * @return 用户签到状态和配额信息
     */
    @GetMapping("/status")
    public BaseResponse<Map<String, Object>> getCheckinStatus(HttpServletRequest request) {
        // 获取当前登录用户
        User user = userService.getLoginUser(request);
        if (user == null) {
            return ResultUtils.error(ErrorCode.NOT_LOGIN);
        }

        boolean isCheckedIn = userCheckinService.hasCheckedInToday(user.getId());
        // 获取用户剩余配额
        Integer remainingQuota = userQuotaService.getRemainingQuota(user.getId());

        Map<String, Object> result = new HashMap<>();
        result.put("isCheckedIn", isCheckedIn);
        result.put("remainingQuota", remainingQuota);

        return ResultUtils.success(result);
    }

    /**
     * 检查用户今天是否已签到
     *
     * @param request 请求
     * @return 是否已签到
     */
    @GetMapping("/today")
    public BaseResponse<Boolean> checkTodayCheckin(HttpServletRequest request) {
        User user = userService.getLoginUser(request);
        if (user == null) {
            return ResultUtils.error(ErrorCode.NOT_LOGIN);
        }

        boolean hasCheckedIn = userCheckinService.hasCheckedInToday(user.getId());
        return ResultUtils.success(hasCheckedIn);
    }

    /**
     * 获取用户连续签到天数
     *
     * @param request 请求
     * @return 连续签到天数
     */
    @GetMapping("/continuous-days")
    public BaseResponse<Integer> getContinuousCheckinDays(HttpServletRequest request) {
        User user = userService.getLoginUser(request);
        if (user == null) {
            return ResultUtils.error(ErrorCode.NOT_LOGIN);
        }

        Integer days = userCheckinService.getContinuousCheckinDays(user.getId());
        return ResultUtils.success(days);
    }

    /**
     * 获取用户本月签到次数
     *
     * @param request 请求
     * @return 本月签到次数
     */
    @GetMapping("/month-count")
    public BaseResponse<Integer> getMonthCheckinCount(HttpServletRequest request) {
        User user = userService.getLoginUser(request);
        if (user == null) {
            return ResultUtils.error(ErrorCode.NOT_LOGIN);
        }

        Integer count = userCheckinService.getMonthCheckinCount(user.getId());
        return ResultUtils.success(count);
    }
}