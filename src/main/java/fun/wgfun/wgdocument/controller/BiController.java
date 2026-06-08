package fun.wgfun.wgdocument.controller;

import fun.wgfun.wgdocument.common.BaseResponse;
import fun.wgfun.wgdocument.common.ErrorCode;
import fun.wgfun.wgdocument.common.ResultUtils;
import fun.wgfun.wgdocument.exception.BusinessException;
import fun.wgfun.wgdocument.model.entity.User;
import fun.wgfun.wgdocument.model.vo.BiChartItemVO;
import fun.wgfun.wgdocument.model.vo.BiOverviewVO;
import fun.wgfun.wgdocument.model.vo.BiUserOverviewVO;
import fun.wgfun.wgdocument.service.BiService;
import fun.wgfun.wgdocument.service.UserService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.web.bind.annotation.*;

import jakarta.annotation.Resource;
import jakarta.servlet.http.HttpServletRequest;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * BI 分析控制器
 */
@RestController
@RequestMapping("/api/bi")
@Slf4j
public class BiController {

    @Resource
    private BiService biService;

    @Resource
    private UserService userService;

    /**
     * 获取 BI 概览数据
     * 管理员返回所有用户的统计数据，普通用户返回自己的数据
     */
    @GetMapping("/overview")
    public BaseResponse<?> getBiOverview(HttpServletRequest request) {
        try {
            User loginUser = userService.getLoginUser(request);
            boolean isAdminUser = userService.isAdmin(loginUser);

            if (isAdminUser) {
                BiOverviewVO overview = biService.getOverview();
                return ResultUtils.success(overview);
            } else {
                BiUserOverviewVO userOverview = biService.getUserOverview(loginUser.getId());
                return ResultUtils.success(userOverview);
            }
        } catch (Exception e) {
            log.error("获取 BI 概览数据失败", e);
            throw new BusinessException(ErrorCode.SYSTEM_ERROR, "获取 BI 概览数据失败：" + e.getMessage());
        }
    }

    /**
     * 获取用户趋势数据
     * 管理员获取所有用户的趋势，普通用户获取自己的趋势
     */
    @GetMapping("/user/trend")
    public BaseResponse<List<BiChartItemVO>> getUserTrend(
            @RequestParam(defaultValue = "7") int days, HttpServletRequest request) {
        try {
            if (days <= 0 || days > 365) {
                throw new BusinessException(ErrorCode.PARAMS_ERROR, "天数参数必须在 1-365 之间");
            }
            User loginUser = userService.getLoginUser(request);
            boolean isAdminUser = userService.isAdmin(loginUser);

            List<BiChartItemVO> trend;
            if (isAdminUser) {
                trend = biService.getUserTrend(days);
            } else {
                trend = biService.getUserQuestionTrend(loginUser.getId(), days);
            }
            return ResultUtils.success(trend);
        } catch (BusinessException e) {
            throw e;
        } catch (Exception e) {
            log.error("获取用户趋势数据失败", e);
            throw new BusinessException(ErrorCode.SYSTEM_ERROR, "获取用户趋势数据失败：" + e.getMessage());
        }
    }

    /**
     * 获取用户文档趋势数据
     * 管理员获取所有用户的文档趋势，普通用户获取自己的文档趋势
     */
    @GetMapping("/user/document/trend")
    public BaseResponse<List<BiChartItemVO>> getUserDocumentTrend(
            @RequestParam(defaultValue = "7") int days, HttpServletRequest request) {
        try {
            if (days <= 0 || days > 365) {
                throw new BusinessException(ErrorCode.PARAMS_ERROR, "天数参数必须在 1-365 之间");
            }
            User loginUser = userService.getLoginUser(request);
            boolean isAdminUser = userService.isAdmin(loginUser);

            List<BiChartItemVO> trend;
            if (isAdminUser) {
                trend = biService.getDocumentTrend(days);
            } else {
                trend = biService.getUserDocumentTrend(loginUser.getId(), days);
            }
            return ResultUtils.success(trend);
        } catch (BusinessException e) {
            throw e;
        } catch (Exception e) {
            log.error("获取用户文档趋势数据失败", e);
            throw new BusinessException(ErrorCode.SYSTEM_ERROR, "获取用户文档趋势数据失败：" + e.getMessage());
        }
    }

    /**
     * 获取用户配额消耗趋势数据
     * 管理员获取所有用户的配额消耗趋势，普通用户获取自己的配额消耗趋势
     */
    @GetMapping("/user/quota/trend")
    public BaseResponse<List<BiChartItemVO>> getUserQuotaTrend(
            @RequestParam(defaultValue = "7") int days, HttpServletRequest request) {
        try {
            if (days <= 0 || days > 365) {
                throw new BusinessException(ErrorCode.PARAMS_ERROR, "天数参数必须在 1-365 之间");
            }
            User loginUser = userService.getLoginUser(request);
            boolean isAdminUser = userService.isAdmin(loginUser);

            List<BiChartItemVO> trend;
            if (isAdminUser) {
                trend = biService.getQuotaUsageTrend(days);
            } else {
                trend = biService.getUserQuotaTrend(loginUser.getId(), days);
            }
            return ResultUtils.success(trend);
        } catch (BusinessException e) {
            throw e;
        } catch (Exception e) {
            log.error("获取用户配额消耗趋势数据失败", e);
            throw new BusinessException(ErrorCode.SYSTEM_ERROR, "获取用户配额消耗趋势数据失败：" + e.getMessage());
        }
    }

    /**
     * 获取文档趋势数据 (仅管理员)
     */
    @GetMapping("/document/trend")
    public BaseResponse<List<BiChartItemVO>> getDocumentTrend(
            @RequestParam(defaultValue = "7") int days, HttpServletRequest request) {
        try {
            userService.getLoginUser(request);
            if (!userService.isAdmin(request)) {
                throw new BusinessException(ErrorCode.NO_AUTH, "仅管理员可访问此接口");
            }
            if (days <= 0 || days > 365) {
                throw new BusinessException(ErrorCode.PARAMS_ERROR, "天数参数必须在 1-365 之间");
            }
            List<BiChartItemVO> trend = biService.getDocumentTrend(days);
            return ResultUtils.success(trend);
        } catch (BusinessException e) {
            throw e;
        } catch (Exception e) {
            log.error("获取文档趋势数据失败", e);
            throw new BusinessException(ErrorCode.SYSTEM_ERROR, "获取文档趋势数据失败：" + e.getMessage());
        }
    }

    /**
     * 获取问答趋势数据
     * 管理员获取所有用户的趋势，普通用户获取自己的趋势
     */
    @GetMapping("/question/trend")
    public BaseResponse<List<BiChartItemVO>> getQuestionTrend(
            @RequestParam(defaultValue = "7") int days, HttpServletRequest request) {
        try {
            if (days <= 0 || days > 365) {
                throw new BusinessException(ErrorCode.PARAMS_ERROR, "天数参数必须在 1-365 之间");
            }
            User loginUser = userService.getLoginUser(request);
            boolean isAdminUser = userService.isAdmin(loginUser);

            List<BiChartItemVO> trend;
            if (isAdminUser) {
                trend = biService.getQuestionTrend(days);
            } else {
                trend = biService.getUserQuestionTrend(loginUser.getId(), days);
            }
            return ResultUtils.success(trend);
        } catch (BusinessException e) {
            throw e;
        } catch (Exception e) {
            log.error("获取问答趋势数据失败", e);
            throw new BusinessException(ErrorCode.SYSTEM_ERROR, "获取问答趋势数据失败：" + e.getMessage());
        }
    }

    /**
     * 获取文档类型分布 (仅管理员)
     */
    @GetMapping("/document/type")
    public BaseResponse<List<BiChartItemVO>> getDocumentTypeDistribution(HttpServletRequest request) {
        try {
            userService.getLoginUser(request);
            if (!userService.isAdmin(request)) {
                throw new BusinessException(ErrorCode.NO_AUTH, "仅管理员可访问此接口");
            }
            List<BiChartItemVO> distribution = biService.getDocumentTypeDistribution();
            return ResultUtils.success(distribution);
        } catch (BusinessException e) {
            throw e;
        } catch (Exception e) {
            log.error("获取文档类型分布失败", e);
            throw new BusinessException(ErrorCode.SYSTEM_ERROR, "获取文档类型分布失败：" + e.getMessage());
        }
    }

    /**
     * 获取用户活跃度排名 (仅管理员)
     */
    @GetMapping("/user/activity")
    public BaseResponse<List<BiChartItemVO>> getUserActivityRanking(
            @RequestParam(defaultValue = "10") int limit, HttpServletRequest request) {
        try {
            userService.getLoginUser(request);
            if (!userService.isAdmin(request)) {
                throw new BusinessException(ErrorCode.NO_AUTH, "仅管理员可访问此接口");
            }
            if (limit <= 0 || limit > 100) {
                throw new BusinessException(ErrorCode.PARAMS_ERROR, "限制参数必须在 1-100 之间");
            }
            List<BiChartItemVO> ranking = biService.getUserActivityRanking(limit);
            return ResultUtils.success(ranking);
        } catch (BusinessException e) {
            throw e;
        } catch (Exception e) {
            log.error("获取用户活跃度排名失败", e);
            throw new BusinessException(ErrorCode.SYSTEM_ERROR, "获取用户活跃度排名失败：" + e.getMessage());
        }
    }

    /**
     * 获取热门关键词 (仅管理员)
     */
    @GetMapping("/keywords/hot")
    public BaseResponse<List<BiChartItemVO>> getHotKeywords(
            @RequestParam(defaultValue = "10") int limit, HttpServletRequest request) {
        try {
            userService.getLoginUser(request);
            if (!userService.isAdmin(request)) {
                throw new BusinessException(ErrorCode.NO_AUTH, "仅管理员可访问此接口");
            }
            if (limit <= 0 || limit > 100) {
                throw new BusinessException(ErrorCode.PARAMS_ERROR, "限制参数必须在 1-100 之间");
            }
            List<BiChartItemVO> keywords = biService.getHotKeywords(limit);
            return ResultUtils.success(keywords);
        } catch (BusinessException e) {
            throw e;
        } catch (Exception e) {
            log.error("获取热门关键词失败", e);
            throw new BusinessException(ErrorCode.SYSTEM_ERROR, "获取热门关键词失败：" + e.getMessage());
        }
    }

    /**
     * 获取配额消耗趋势 (仅管理员)
     */
    @GetMapping("/quota/trend")
    public BaseResponse<List<BiChartItemVO>> getQuotaUsageTrend(
            @RequestParam(defaultValue = "7") int days, HttpServletRequest request) {
        try {
            userService.getLoginUser(request);
            if (!userService.isAdmin(request)) {
                throw new BusinessException(ErrorCode.NO_AUTH, "仅管理员可访问此接口");
            }
            if (days <= 0 || days > 365) {
                throw new BusinessException(ErrorCode.PARAMS_ERROR, "天数参数必须在 1-365 之间");
            }
            List<BiChartItemVO> trend = biService.getQuotaUsageTrend(days);
            return ResultUtils.success(trend);
        } catch (BusinessException e) {
            throw e;
        } catch (Exception e) {
            log.error("获取配额消耗趋势失败", e);
            throw new BusinessException(ErrorCode.SYSTEM_ERROR, "获取配额消耗趋势失败：" + e.getMessage());
        }
    }

    /**
     * 获取文档解析成功率 (仅管理员)
     */
    @GetMapping("/document/parse-rate")
    public BaseResponse<Map<String, Object>> getParseSuccessRate(
            @RequestParam(defaultValue = "7") int days, HttpServletRequest request) {
        try {
            userService.getLoginUser(request);
            if (!userService.isAdmin(request)) {
                throw new BusinessException(ErrorCode.NO_AUTH, "仅管理员可访问此接口");
            }
            if (days <= 0 || days > 365) {
                throw new BusinessException(ErrorCode.PARAMS_ERROR, "天数参数必须在 1-365 之间");
            }
            Map<String, Object> result = biService.getParseSuccessRate(days);
            return ResultUtils.success(result);
        } catch (BusinessException e) {
            throw e;
        } catch (Exception e) {
            log.error("获取文档解析成功率失败", e);
            throw new BusinessException(ErrorCode.SYSTEM_ERROR, "获取文档解析成功率失败：" + e.getMessage());
        }
    }

    /**
     * 手动触发统计任务 (管理员专用)
     */
    @PostMapping("/statistics/run")
    public BaseResponse<String> runStatisticsTask(
            @RequestBody(required = false) Map<String, String> params, HttpServletRequest request) {
        try {
            userService.getLoginUser(request);
            if (!userService.isAdmin(request)) {
                throw new BusinessException(ErrorCode.NO_AUTH, "仅管理员可执行统计任务");
            }
            String dateStr = params != null ? params.get("date") : null;
            biService.runStatisticsTask(dateStr);
            return ResultUtils.success("统计任务执行成功");
        } catch (BusinessException e) {
            throw e;
        } catch (Exception e) {
            log.error("执行统计任务失败", e);
            throw new BusinessException(ErrorCode.SYSTEM_ERROR, "执行统计任务失败：" + e.getMessage());
        }
    }

    /**
     * 获取完整的 BI 仪表盘数据
     * 管理员获取完整仪表盘数据，普通用户获取简化的个人数据
     */
    @GetMapping("/dashboard")
    public BaseResponse<Map<String, Object>> getDashboardData(
            @RequestParam(defaultValue = "7") int days, HttpServletRequest request) {
        try {
            User loginUser = userService.getLoginUser(request);
            boolean isAdminUser = userService.isAdmin(loginUser);
            Map<String, Object> dashboard = new HashMap<>();

            if (isAdminUser) {
                dashboard.put("overview", biService.getOverview());
                dashboard.put("userTrend", biService.getUserTrend(days));
                dashboard.put("documentTrend", biService.getDocumentTrend(days));
                dashboard.put("questionTrend", biService.getQuestionTrend(days));
                dashboard.put("quotaTrend", biService.getQuotaUsageTrend(days));
                dashboard.put("documentType", biService.getDocumentTypeDistribution());
                dashboard.put("userActivity", biService.getUserActivityRanking(10));
                dashboard.put("hotKeywords", biService.getHotKeywords(10));
                dashboard.put("parseRate", biService.getParseSuccessRate(days));
            } else {
                dashboard.put("overview", biService.getUserOverview(loginUser.getId()));
                dashboard.put("questionTrend", biService.getUserQuestionTrend(loginUser.getId(), days));
                dashboard.put("documentTrend", biService.getUserDocumentTrend(loginUser.getId(), days));
                dashboard.put("quotaTrend", biService.getUserQuotaTrend(loginUser.getId(), days));
            }

            return ResultUtils.success(dashboard);
        } catch (BusinessException e) {
            throw e;
        } catch (Exception e) {
            log.error("获取仪表盘数据失败", e);
            throw new BusinessException(ErrorCode.SYSTEM_ERROR, "获取仪表盘数据失败：" + e.getMessage());
        }
    }
}
