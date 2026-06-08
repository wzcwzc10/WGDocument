package fun.wgfun.wgdocument.service;

import fun.wgfun.wgdocument.model.vo.BiChartItemVO;
import fun.wgfun.wgdocument.model.vo.BiOverviewVO;

import java.util.List;
import java.util.Map;

/**
 * BI 分析服务接口
 */
public interface BiService {

    /**
     * 获取概览数据
     * @return 概览数据
     */
    BiOverviewVO getOverview();

    /**
     * 获取用户趋势数据
     * @param days 天数
     * @return 用户趋势列表
     */
    List<BiChartItemVO> getUserTrend(int days);

    /**
     * 获取文档趋势数据
     * @param days 天数
     * @return 文档趋势列表
     */
    List<BiChartItemVO> getDocumentTrend(int days);

    /**
     * 获取问答趋势数据
     * @param days 天数
     * @return 问答趋势列表
     */
    List<BiChartItemVO> getQuestionTrend(int days);

    /**
     * 获取文档类型分布
     * @return 文档类型分布列表
     */
    List<BiChartItemVO> getDocumentTypeDistribution();

    /**
     * 获取用户活跃度排名
     * @param limit 返回数量
     * @return 用户活跃度列表
     */
    List<BiChartItemVO> getUserActivityRanking(int limit);

    /**
     * 获取热门关键词
     * @param limit 返回数量
     * @return 热门关键词列表
     */
    List<BiChartItemVO> getHotKeywords(int limit);

    /**
     * 获取配额消耗趋势
     * @param days 天数
     * @return 配额消耗趋势列表
     */
    List<BiChartItemVO> getQuotaUsageTrend(int days);

    /**
     * 获取文档解析成功率
     * @param days 天数
     * @return 成功率数据
     */
    Map<String, Object> getParseSuccessRate(int days);

    /**
     * 手动触发统计任务
     * @param dateStr 日期字符串 (yyyy-MM-dd), 为空则统计今天
     */
    void runStatisticsTask(String dateStr);

    /**
     * 获取普通用户自己的概览数据
     * @param userId 用户ID
     * @return 用户自己的BI概览数据
     */
    fun.wgfun.wgdocument.model.vo.BiUserOverviewVO getUserOverview(Long userId);

    /**
     * 获取普通用户自己的问答趋势数据
     * @param userId 用户ID
     * @param days 天数
     * @return 用户自己的问答趋势列表
     */
    List<BiChartItemVO> getUserQuestionTrend(Long userId, int days);

    /**
     * 获取普通用户自己的文档趋势数据
     * @param userId 用户ID
     * @param days 天数
     * @return 用户自己的文档趋势列表
     */
    List<BiChartItemVO> getUserDocumentTrend(Long userId, int days);

    /**
     * 获取普通用户自己的配额消耗趋势数据
     * @param userId 用户ID
     * @param days 天数
     * @return 用户自己的配额消耗趋势列表
     */
    List<BiChartItemVO> getUserQuotaTrend(Long userId, int days);
}
