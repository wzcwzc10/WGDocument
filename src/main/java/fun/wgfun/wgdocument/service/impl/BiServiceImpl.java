package fun.wgfun.wgdocument.service.impl;

import cn.hutool.core.date.DateUtil;
import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import fun.wgfun.wgdocument.mapper.*;
import fun.wgfun.wgdocument.model.entity.*;
import fun.wgfun.wgdocument.model.vo.BiChartItemVO;
import fun.wgfun.wgdocument.model.vo.BiOverviewVO;
import fun.wgfun.wgdocument.model.vo.BiUserOverviewVO;
import fun.wgfun.wgdocument.service.BiService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;

import jakarta.annotation.Resource;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.*;
import java.util.stream.Collectors;

/**
 * BI 分析服务实现类
 */
@Service
@Slf4j
public class BiServiceImpl implements BiService {

    @Resource
    private BiStatisticsMapper biStatisticsMapper;

    @Resource
    private UserMapper userMapper;

    @Resource
    private DocumentMapper documentMapper;

    @Resource
    private ChatRecordMapper chatRecordMapper;

    @Resource
    private UserQuotaMapper userQuotaMapper;

    @Resource
    private JdbcTemplate jdbcTemplate;

    private static final DateTimeFormatter DATE_FORMATTER = DateTimeFormatter.ofPattern("yyyy-MM-dd");

    @Override
    public BiOverviewVO getOverview() {
        BiOverviewVO vo = new BiOverviewVO();

        try {
            // 初始化默认值
            vo.setTotalUsers(0);
            vo.setTotalDocuments(0);
            vo.setTotalQuestions(0);
            vo.setTotalQuotaUsage(0L);
            vo.setTodayNewUsers(0);
            vo.setTodayNewDocuments(0);
            vo.setTodayNewQuestions(0);
            vo.setTodayQuotaUsage(0L);
            vo.setActiveUsers(0);
            vo.setSuccessRate(BigDecimal.ZERO);
            vo.setAvgParseTime(BigDecimal.ZERO);
            
            // 1. 统计总用户数
            QueryWrapper<User> userQueryWrapper = new QueryWrapper<>();
            userQueryWrapper.select("count(*) as count");
            List<Map<String, Object>> userResultList = userMapper.selectMaps(userQueryWrapper);
            if (userResultList != null && !userResultList.isEmpty()) {
                Map<String, Object> userResult = userResultList.get(0);
                vo.setTotalUsers(((Number) userResult.get("count")).intValue());
            }

            // 2. 统计总文档数
            QueryWrapper<Document> docQueryWrapper = new QueryWrapper<>();
            docQueryWrapper.select("count(*) as count");
            List<Map<String, Object>> docResultList = documentMapper.selectMaps(docQueryWrapper);
            if (docResultList != null && !docResultList.isEmpty()) {
                Map<String, Object> docResult = docResultList.get(0);
                vo.setTotalDocuments(((Number) docResult.get("count")).intValue());
            }

            // 3. 统计总问答数
            QueryWrapper<ChatRecord> questionQueryWrapper = new QueryWrapper<>();
            questionQueryWrapper.select("count(*) as count");
            List<Map<String, Object>> questionResultList = chatRecordMapper.selectMaps(questionQueryWrapper);
            if (questionResultList != null && !questionResultList.isEmpty()) {
                Map<String, Object> questionResult = questionResultList.get(0);
                vo.setTotalQuestions(((Number) questionResult.get("count")).intValue());
            }

            // 4. 统计总配额消耗 (从用户配额表查询所有用户的已使用配额之和)
            QueryWrapper<UserQuota> quotaQueryWrapper = new QueryWrapper<>();
            quotaQueryWrapper.select("sum(usedQuota) as total");
            List<Map<String, Object>> quotaResultList = userQuotaMapper.selectMaps(quotaQueryWrapper);
            Object quotaObj = (quotaResultList != null && !quotaResultList.isEmpty() && quotaResultList.get(0) != null) ? quotaResultList.get(0).get("total") : null;
            vo.setTotalQuotaUsage(quotaObj != null ? ((Number) quotaObj).longValue() : 0L);

            // 5. 统计今日数据
            String today = LocalDate.now().format(DATE_FORMATTER);
            
            // 今日新增用户
            QueryWrapper<User> todayUserQueryWrapper = new QueryWrapper<>();
            todayUserQueryWrapper.eq("DATE(createTime)", today);
            todayUserQueryWrapper.select("count(*) as count");
            List<Map<String, Object>> todayUserResultList = userMapper.selectMaps(todayUserQueryWrapper);
            if (todayUserResultList != null && !todayUserResultList.isEmpty()) {
                Map<String, Object> todayUserResult = todayUserResultList.get(0);
                vo.setTodayNewUsers(((Number) todayUserResult.get("count")).intValue());
            }

            // 今日新增文档
            QueryWrapper<Document> todayDocQueryWrapper = new QueryWrapper<>();
            todayDocQueryWrapper.eq("DATE(createTime)", today);
            todayDocQueryWrapper.select("count(*) as count");
            List<Map<String, Object>> todayDocResultList = documentMapper.selectMaps(todayDocQueryWrapper);
            if (todayDocResultList != null && !todayDocResultList.isEmpty()) {
                Map<String, Object> todayDocResult = todayDocResultList.get(0);
                vo.setTodayNewDocuments(((Number) todayDocResult.get("count")).intValue());
            }

            // 今日新增问答
            QueryWrapper<ChatRecord> todayQuestionQueryWrapper = new QueryWrapper<>();
            todayQuestionQueryWrapper.eq("DATE(createTime)", today);
            todayQuestionQueryWrapper.select("count(*) as count");
            List<Map<String, Object>> todayQuestionResultList = chatRecordMapper.selectMaps(todayQuestionQueryWrapper);
            if (todayQuestionResultList != null && !todayQuestionResultList.isEmpty()) {
                Map<String, Object> todayQuestionResult = todayQuestionResultList.get(0);
                vo.setTodayNewQuestions(((Number) todayQuestionResult.get("count")).intValue());
            }

            // 今日配额消耗 (根据chat_record表的createTime来统计今日消耗配额次数)
            QueryWrapper<ChatRecord> todayQuotaQueryWrapper = new QueryWrapper<>();
            todayQuotaQueryWrapper.eq("DATE(createTime)", today);
            todayQuotaQueryWrapper.select("count(*) as count");
            List<Map<String, Object>> todayQuotaResultList = chatRecordMapper.selectMaps(todayQuotaQueryWrapper);
            Object todayQuotaObj = (todayQuotaResultList != null && !todayQuotaResultList.isEmpty() && todayQuotaResultList.get(0) != null) ? todayQuotaResultList.get(0).get("count") : null;
            vo.setTodayQuotaUsage(todayQuotaObj != null ? ((Number) todayQuotaObj).longValue() : 0L);

            // 6. 活跃用户数 (近 7 天有问答记录的用户)
            String sevenDaysAgo = LocalDate.now().minusDays(7).format(DATE_FORMATTER);
            QueryWrapper<ChatRecord> activeUserQueryWrapper = new QueryWrapper<>();
            activeUserQueryWrapper.select("count(distinct userId) as count");
            activeUserQueryWrapper.ge("createTime", sevenDaysAgo);
            List<Map<String, Object>> activeUserResultList = chatRecordMapper.selectMaps(activeUserQueryWrapper);
            if (activeUserResultList != null && !activeUserResultList.isEmpty()) {
                Map<String, Object> activeUserResult = activeUserResultList.get(0);
                vo.setActiveUsers(((Number) activeUserResult.get("count")).intValue());
            }

            // 7. 文档解析成功率
            QueryWrapper<Document> successQueryWrapper = new QueryWrapper<>();
            successQueryWrapper.select("parseStatus", "count(*) as count");
            successQueryWrapper.groupBy("parseStatus");
            List<Map<String, Object>> statusList = documentMapper.selectMaps(successQueryWrapper);
            
            int totalDocs = 0;
            int successDocs = 0;
            for (Map<String, Object> status : statusList) {
                int parseStatus = ((Number) status.get("parseStatus")).intValue();
                int count = ((Number) status.get("count")).intValue();
                totalDocs += count;
                if (parseStatus == Document.PARSE_STATUS_SUCCESS) {
                    successDocs += count;
                }
            }
            
            if (totalDocs > 0) {
                vo.setSuccessRate(new BigDecimal(successDocs * 100)
                        .divide(new BigDecimal(totalDocs), 2, RoundingMode.HALF_UP));
            }

            // 8. 平均解析时长 (这里简化处理，实际需要根据解析时间计算)
            vo.setAvgParseTime(BigDecimal.valueOf(5.0));

        } catch (Exception e) {
            log.error("获取 BI 概览数据失败", e);
        }

        return vo;
    }

    @Override
    public List<BiChartItemVO> getUserTrend(int days) {
        List<BiChartItemVO> result = new ArrayList<>();
        LocalDate endDate = LocalDate.now();
        LocalDate startDate = endDate.minusDays(days - 1);

        try {
            // 使用MyBatis Plus的条件构造器，避免直接编写SQL，兼容不同数据库
            QueryWrapper<User> queryWrapper = new QueryWrapper<>();
            queryWrapper.select("DATE(createTime) as statDate", "count(*) as count");
            queryWrapper.between("DATE(createTime)", startDate.format(DATE_FORMATTER), endDate.format(DATE_FORMATTER));
            queryWrapper.groupBy("DATE(createTime)");
            queryWrapper.orderByAsc("statDate");
            
            List<Map<String, Object>> queryResult = userMapper.selectMaps(queryWrapper);
            
            for (Map<String, Object> row : queryResult) {
                String dateStr = row.get("statDate") != null ? row.get("statDate").toString() : "";
                Number count = (Number) row.get("count");
                result.add(new BiChartItemVO(dateStr, count.longValue()));
            }

        } catch (Exception e) {
            log.error("获取用户趋势数据失败", e);
        }

        return fillMissingDates(result, days);
    }

    @Override
    public List<BiChartItemVO> getDocumentTrend(int days) {
        List<BiChartItemVO> result = new ArrayList<>();
        LocalDate endDate = LocalDate.now();
        LocalDate startDate = endDate.minusDays(days - 1);

        try {
            // 使用MyBatis Plus的条件构造器，避免直接编写SQL，兼容不同数据库
            QueryWrapper<Document> queryWrapper = new QueryWrapper<>();
            queryWrapper.select("DATE(createTime) as statDate", "count(*) as count");
            queryWrapper.between("DATE(createTime)", startDate.format(DATE_FORMATTER), endDate.format(DATE_FORMATTER));
            queryWrapper.eq("isDelete", 0);
            queryWrapper.groupBy("DATE(createTime)");
            queryWrapper.orderByAsc("statDate");
            
            List<Map<String, Object>> queryResult = documentMapper.selectMaps(queryWrapper);
            
            for (Map<String, Object> row : queryResult) {
                String dateStr = row.get("statDate") != null ? row.get("statDate").toString() : "";
                Number count = (Number) row.get("count");
                result.add(new BiChartItemVO(dateStr, count.longValue()));
            }

        } catch (Exception e) {
            log.error("获取文档趋势数据失败", e);
        }

        return fillMissingDates(result, days);
    }

    @Override
    public List<BiChartItemVO> getQuestionTrend(int days) {
        List<BiChartItemVO> result = new ArrayList<>();
        LocalDate endDate = LocalDate.now();
        LocalDate startDate = endDate.minusDays(days - 1);

        try {
            // 使用MyBatis Plus的条件构造器，避免直接编写SQL，兼容不同数据库
            QueryWrapper<ChatRecord> queryWrapper = new QueryWrapper<>();
            queryWrapper.select("DATE(createTime) as statDate", "count(*) as count");
            queryWrapper.between("DATE(createTime)", startDate.format(DATE_FORMATTER), endDate.format(DATE_FORMATTER));
            queryWrapper.eq("isDelete", 0);
            queryWrapper.groupBy("DATE(createTime)");
            queryWrapper.orderByAsc("statDate");
            
            List<Map<String, Object>> queryResult = chatRecordMapper.selectMaps(queryWrapper);
            
            for (Map<String, Object> row : queryResult) {
                String dateStr = row.get("statDate") != null ? row.get("statDate").toString() : "";
                Number count = (Number) row.get("count");
                result.add(new BiChartItemVO(dateStr, count.longValue()));
            }

        } catch (Exception e) {
            log.error("获取问答趋势数据失败", e);
        }

        return fillMissingDates(result, days);
    }

    @Override
    public List<BiChartItemVO> getDocumentTypeDistribution() {
        List<BiChartItemVO> result = new ArrayList<>();

        try {
            QueryWrapper<Document> queryWrapper = new QueryWrapper<>();
            queryWrapper.select("fileType", "count(*) as count");
            queryWrapper.groupBy("fileType");
            queryWrapper.eq("isDelete", 0);
            
            List<Map<String, Object>> typeList = documentMapper.selectMaps(queryWrapper);
            
            for (Map<String, Object> type : typeList) {
                String fileType = (String) type.get("fileType");
                Number count = (Number) type.get("count");
                result.add(new BiChartItemVO(fileType != null ? fileType.toUpperCase() : "UNKNOWN", count.longValue()));
            }

        } catch (Exception e) {
            log.error("获取文档类型分布失败", e);
        }

        return result;
    }

    @Override
    public List<BiChartItemVO> getUserActivityRanking(int limit) {
        List<BiChartItemVO> result = new ArrayList<>();

        try {
            // 1. 获取用户活跃度排名数据
            QueryWrapper<ChatRecord> queryWrapper = new QueryWrapper<>();
            queryWrapper.select("userId", "count(*) as activity_count");
            // 查询最近30天的数据
            queryWrapper.ge("createTime", DateUtil.offsetDay(new Date(), -30));
            queryWrapper.eq("isDelete", 0);
            queryWrapper.groupBy("userId");
            queryWrapper.orderByDesc("activity_count");
            queryWrapper.last("LIMIT " + limit);
            
            List<Map<String, Object>> activityResult = chatRecordMapper.selectMaps(queryWrapper);
            
            if (activityResult != null && !activityResult.isEmpty()) {
                // 2. 提取所有用户ID
                List<Long> userIds = new ArrayList<>();
                for (Map<String, Object> row : activityResult) {
                    Number userId = (Number) row.get("userId");
                    userIds.add(userId.longValue());
                }
                
                // 3. 批量查询用户信息，获取昵称
                QueryWrapper<User> userQueryWrapper = new QueryWrapper<>();
                userQueryWrapper.in("id", userIds);
                userQueryWrapper.select("id", "userName");
                List<User> userList = userMapper.selectList(userQueryWrapper);
                
                // 4. 构建用户ID到昵称的映射
                Map<Long, String> userIdToNameMap = new HashMap<>();
                for (User user : userList) {
                    userIdToNameMap.put(user.getId(), user.getUserName());
                }
                
                // 5. 生成最终结果，使用用户昵称显示
                for (Map<String, Object> row : activityResult) {
                    Number userId = (Number) row.get("userId");
                    Number count = (Number) row.get("activity_count");
                    // 获取昵称，如果不存在则使用默认格式
                    String userName = userIdToNameMap.getOrDefault(userId.longValue(), "用户#" + userId);
                    result.add(new BiChartItemVO(userName, count.longValue()));
                }
            } else {
                // 如果没有数据，返回空列表，确保格式正确
                log.info("没有找到用户活跃度数据");
            }

        } catch (Exception e) {
            log.error("获取用户活跃度排名失败", e);
        }

        return result;
    }

    @Override
    public List<BiChartItemVO> getHotKeywords(int limit) {
        List<BiChartItemVO> result = new ArrayList<>();

        try {
            // 使用MyBatis Plus的条件构造器，避免直接编写SQL，兼容不同数据库
            QueryWrapper<ChatRecord> queryWrapper = new QueryWrapper<>();
            queryWrapper.select("question", "count(*) as count");
            // 查询最近7天的数据
            queryWrapper.ge("createTime", DateUtil.offsetDay(new Date(), -7));
            queryWrapper.eq("isDelete", 0);
            queryWrapper.groupBy("question");
            queryWrapper.orderByDesc("count");
            queryWrapper.last("LIMIT " + limit);
            
            List<Map<String, Object>> queryResult = chatRecordMapper.selectMaps(queryWrapper);
            
            if (queryResult != null && !queryResult.isEmpty()) {
                for (Map<String, Object> row : queryResult) {
                    String question = (String) row.get("question");
                    Number count = (Number) row.get("count");
                    // 截取问题前 20 个字符作为关键词
                    String keyword = question != null && question.length() > 20 ? 
                                    question.substring(0, 20) + "..." : question;
                    result.add(new BiChartItemVO(keyword, count.longValue()));
                }
            } else {
                // 如果没有数据，返回空列表，确保格式正确
                log.info("没有找到热门关键词数据");
            }

        } catch (Exception e) {
            log.error("获取热门关键词失败", e);
        }

        return result;
    }

    @Override
    public List<BiChartItemVO> getQuotaUsageTrend(int days) {
        List<BiChartItemVO> result = new ArrayList<>();
        LocalDate endDate = LocalDate.now();
        LocalDate startDate = endDate.minusDays(days - 1);

        try {
            QueryWrapper<ChatRecord> queryWrapper = new QueryWrapper<>();
            queryWrapper.select("DATE(createTime) as statDate", "count(*) as count");
            queryWrapper.between("DATE(createTime)", startDate.format(DATE_FORMATTER), endDate.format(DATE_FORMATTER));
            queryWrapper.eq("isDelete", 0);
            queryWrapper.groupBy("DATE(createTime)");
            queryWrapper.orderByAsc("statDate");

            List<Map<String, Object>> queryResult = chatRecordMapper.selectMaps(queryWrapper);

            for (Map<String, Object> row : queryResult) {
                String dateStr = row.get("statDate") != null ? row.get("statDate").toString() : "";
                Number count = (Number) row.get("count");
                result.add(new BiChartItemVO(dateStr, count != null ? count.longValue() : 0L));
            }

        } catch (Exception e) {
            log.error("获取配额消耗趋势失败", e);
        }

        return fillMissingDates(result, days);
    }

    @Override
    public Map<String, Object> getParseSuccessRate(int days) {
        Map<String, Object> result = new HashMap<>();

        try {
            String startDate = LocalDate.now().minusDays(days - 1).format(DATE_FORMATTER);
            
            QueryWrapper<Document> queryWrapper = new QueryWrapper<>();
            queryWrapper.select("parseStatus", "count(*) as count");
            queryWrapper.ge("createTime", startDate);
            queryWrapper.groupBy("parseStatus");
            
            List<Map<String, Object>> statusList = documentMapper.selectMaps(queryWrapper);
            
            int totalDocs = 0;
            int successDocs = 0;
            int processingDocs = 0;
            int failedDocs = 0;
            
            for (Map<String, Object> status : statusList) {
                int parseStatus = ((Number) status.get("parseStatus")).intValue();
                int count = ((Number) status.get("count")).intValue();
                totalDocs += count;
                
                switch (parseStatus) {
                    case Document.PARSE_STATUS_SUCCESS:
                        successDocs += count;
                        break;
                    case Document.PARSE_STATUS_PARSING:
                    case Document.PARSE_STATUS_WAITING:
                        processingDocs += count;
                        break;
                    case Document.PARSE_STATUS_FAILED:
                        failedDocs += count;
                        break;
                }
            }
            
            result.put("total", totalDocs);
            result.put("success", successDocs);
            result.put("processing", processingDocs);
            result.put("failed", failedDocs);
            
            if (totalDocs > 0) {
                result.put("successRate", new BigDecimal(successDocs * 100)
                        .divide(new BigDecimal(totalDocs), 2, RoundingMode.HALF_UP));
            } else {
                result.put("successRate", BigDecimal.ZERO);
            }

        } catch (Exception e) {
            log.error("获取解析成功率失败", e);
        }

        return result;
    }

    @Override
    public void runStatisticsTask(String dateStr) {
        String targetDate = dateStr != null && !dateStr.isEmpty() ? 
                           dateStr : LocalDate.now().format(DATE_FORMATTER);
        
        log.info("开始执行 BI 统计任务，日期：{}", targetDate);
        
        try {
            // 1. 统计用户数据
            BiStatistics statistics = new BiStatistics();
            statistics.setStatDate(DateUtil.parseDate(targetDate));
            
            // 初始化所有必填字段的默认值
            statistics.setTotalUsers(0);
            statistics.setNewUsers(0);
            statistics.setActiveUsers(0);
            statistics.setTotalDocuments(0);
            statistics.setNewDocuments(0);
            statistics.setTotalQuestions(0);
            statistics.setNewQuestions(0);
            statistics.setTotalQuotaUsage(0L);
            statistics.setNewQuotaUsage(0L);
            statistics.setTotalExtractions(0);
            statistics.setNewExtractions(0);
            statistics.setAvgParseTime(BigDecimal.ZERO);
            statistics.setSuccessRate(BigDecimal.ZERO);
            
            // 查询累计用户数
            QueryWrapper<User> totalUserQuery = new QueryWrapper<>();
            totalUserQuery.le("createTime", targetDate + " 23:59:59");
            totalUserQuery.select("count(*) as count");
            List<Map<String, Object>> totalUserResultList = userMapper.selectMaps(totalUserQuery);
            if (totalUserResultList != null && !totalUserResultList.isEmpty()) {
                Map<String, Object> totalUserResult = totalUserResultList.get(0);
                if (totalUserResult != null && totalUserResult.get("count") != null) {
                    statistics.setTotalUsers(((Number) totalUserResult.get("count")).intValue());
                }
            }
            
            // 查询新增用户数
            QueryWrapper<User> newUserQuery = new QueryWrapper<>();
            newUserQuery.between("createTime", targetDate + " 00:00:00", targetDate + " 23:59:59");
            newUserQuery.select("count(*) as count");
            List<Map<String, Object>> newUserResultList = userMapper.selectMaps(newUserQuery);
            if (newUserResultList != null && !newUserResultList.isEmpty()) {
                Map<String, Object> newUserResult = newUserResultList.get(0);
                if (newUserResult != null && newUserResult.get("count") != null) {
                    statistics.setNewUsers(((Number) newUserResult.get("count")).intValue());
                }
            }
            
            // 查询活跃用户数 (当天有问答记录的用户)
            // 使用MyBatis Plus的方式替代原生SQL，避免语法问题
            QueryWrapper<ChatRecord> activeUserQueryWrapper = new QueryWrapper<>();
            activeUserQueryWrapper.select("count(distinct userId) as count");
            activeUserQueryWrapper.eq("DATE(createTime)", targetDate);
            activeUserQueryWrapper.eq("isDelete", 0);
            List<Map<String, Object>> activeUserResultList = chatRecordMapper.selectMaps(activeUserQueryWrapper);
            if (activeUserResultList != null && !activeUserResultList.isEmpty()) {
                Map<String, Object> activeUserResult = activeUserResultList.get(0);
                if (activeUserResult != null && activeUserResult.get("count") != null) {
                    statistics.setActiveUsers(((Number) activeUserResult.get("count")).intValue());
                }
            }
            
            // 查询文档数据
            QueryWrapper<Document> totalDocQuery = new QueryWrapper<>();
            totalDocQuery.le("createTime", targetDate + " 23:59:59");
            totalDocQuery.select("count(*) as count");
            List<Map<String, Object>> totalDocResultList = documentMapper.selectMaps(totalDocQuery);
            if (totalDocResultList != null && !totalDocResultList.isEmpty()) {
                Map<String, Object> totalDocResult = totalDocResultList.get(0);
                if (totalDocResult != null && totalDocResult.get("count") != null) {
                    statistics.setTotalDocuments(((Number) totalDocResult.get("count")).intValue());
                }
            }
            
            QueryWrapper<Document> newDocQuery = new QueryWrapper<>();
            newDocQuery.between("createTime", targetDate + " 00:00:00", targetDate + " 23:59:59");
            newDocQuery.select("count(*) as count");
            List<Map<String, Object>> newDocResultList = documentMapper.selectMaps(newDocQuery);
            if (newDocResultList != null && !newDocResultList.isEmpty()) {
                Map<String, Object> newDocResult = newDocResultList.get(0);
                if (newDocResult != null && newDocResult.get("count") != null) {
                    statistics.setNewDocuments(((Number) newDocResult.get("count")).intValue());
                }
            }
            
            // 查询问答数据
            QueryWrapper<ChatRecord> totalQuestionQuery = new QueryWrapper<>();
            totalQuestionQuery.le("createTime", targetDate + " 23:59:59");
            totalQuestionQuery.select("count(*) as count");
            List<Map<String, Object>> totalQuestionResultList = chatRecordMapper.selectMaps(totalQuestionQuery);
            if (totalQuestionResultList != null && !totalQuestionResultList.isEmpty()) {
                Map<String, Object> totalQuestionResult = totalQuestionResultList.get(0);
                if (totalQuestionResult != null && totalQuestionResult.get("count") != null) {
                    statistics.setTotalQuestions(((Number) totalQuestionResult.get("count")).intValue());
                }
            }
            
            QueryWrapper<ChatRecord> newQuestionQuery = new QueryWrapper<>();
            newQuestionQuery.between("createTime", targetDate + " 00:00:00", targetDate + " 23:59:59");
            newQuestionQuery.select("count(*) as count");
            List<Map<String, Object>> newQuestionResultList = chatRecordMapper.selectMaps(newQuestionQuery);
            if (newQuestionResultList != null && !newQuestionResultList.isEmpty()) {
                Map<String, Object> newQuestionResult = newQuestionResultList.get(0);
                if (newQuestionResult != null && newQuestionResult.get("count") != null) {
                    statistics.setNewQuestions(((Number) newQuestionResult.get("count")).intValue());
                }
            }
            
            // 查询配额消耗 (从用户配额表查询累计已使用配额)
            QueryWrapper<UserQuota> totalQuotaQuery = new QueryWrapper<>();
            totalQuotaQuery.le("updateTime", targetDate + " 23:59:59");
            totalQuotaQuery.select("sum(usedQuota) as total");
            List<Map<String, Object>> totalQuotaResultList = userQuotaMapper.selectMaps(totalQuotaQuery);
            Object totalQuotaObj = null;
            if (totalQuotaResultList != null && !totalQuotaResultList.isEmpty()) {
                Map<String, Object> totalQuotaResult = totalQuotaResultList.get(0);
                if (totalQuotaResult != null) {
                    totalQuotaObj = totalQuotaResult.get("total");
                }
            }
            statistics.setTotalQuotaUsage(totalQuotaObj != null ? ((Number) totalQuotaObj).longValue() : 0L);

            // 查询今日新增配额消耗 (根据chat_record表的createTime来统计)
            QueryWrapper<ChatRecord> newQuotaQuery = new QueryWrapper<>();
            newQuotaQuery.between("createTime", targetDate + " 00:00:00", targetDate + " 23:59:59");
            newQuotaQuery.select("count(*) as count");
            List<Map<String, Object>> newQuotaResultList = chatRecordMapper.selectMaps(newQuotaQuery);
            Object newQuotaObj = null;
            if (newQuotaResultList != null && !newQuotaResultList.isEmpty()) {
                Map<String, Object> newQuotaResult = newQuotaResultList.get(0);
                if (newQuotaResult != null) {
                    newQuotaObj = newQuotaResult.get("count");
                }
            }
            statistics.setNewQuotaUsage(newQuotaObj != null ? ((Number) newQuotaObj).longValue() : 0L);
            
            // 保存或更新统计数据
            QueryWrapper<BiStatistics> existQuery = new QueryWrapper<>();
            existQuery.eq("statDate", statistics.getStatDate());
            BiStatistics exist = biStatisticsMapper.selectOne(existQuery);
            
            if (exist != null) {
                statistics.setId(exist.getId());
                biStatisticsMapper.updateById(statistics);
            } else {
                biStatisticsMapper.insert(statistics);
            }
            
            log.info("BI 统计任务执行完成，日期：{}", targetDate);

        } catch (Exception e) {
            log.error("BI 统计任务执行失败", e);
            throw new RuntimeException("BI 统计任务执行失败: " + e.getMessage(), e);
        }
    }

    @Override
    public BiUserOverviewVO getUserOverview(Long userId) {
        BiUserOverviewVO vo = new BiUserOverviewVO();

        try {
            vo.setTotalDocuments(0);
            vo.setTotalQuestions(0);
            vo.setTotalQuotaUsage(0L);
            vo.setTodayDocuments(0);
            vo.setTodayQuestions(0);
            vo.setTodayQuotaUsage(0L);
            vo.setRemainingQuota(0);
            vo.setTotalQuota(0);

            String today = LocalDate.now().format(DATE_FORMATTER);

            QueryWrapper<Document> totalDocQuery = new QueryWrapper<>();
            totalDocQuery.eq("userId", userId);
            totalDocQuery.eq("isDelete", 0);
            totalDocQuery.select("count(*) as count");
            List<Map<String, Object>> totalDocResultList = documentMapper.selectMaps(totalDocQuery);
            if (totalDocResultList != null && !totalDocResultList.isEmpty()) {
                Map<String, Object> result = totalDocResultList.get(0);
                vo.setTotalDocuments(((Number) result.get("count")).intValue());
            }

            QueryWrapper<Document> todayDocQuery = new QueryWrapper<>();
            todayDocQuery.eq("userId", userId);
            todayDocQuery.eq("DATE(createTime)", today);
            todayDocQuery.eq("isDelete", 0);
            todayDocQuery.select("count(*) as count");
            List<Map<String, Object>> todayDocResultList = documentMapper.selectMaps(todayDocQuery);
            if (todayDocResultList != null && !todayDocResultList.isEmpty()) {
                Map<String, Object> result = todayDocResultList.get(0);
                vo.setTodayDocuments(((Number) result.get("count")).intValue());
            }

            QueryWrapper<ChatRecord> totalQuestionQuery = new QueryWrapper<>();
            totalQuestionQuery.eq("userId", userId);
            totalQuestionQuery.select("count(*) as count");
            List<Map<String, Object>> totalResultList = chatRecordMapper.selectMaps(totalQuestionQuery);
            if (totalResultList != null && !totalResultList.isEmpty()) {
                Map<String, Object> result = totalResultList.get(0);
                vo.setTotalQuestions(((Number) result.get("count")).intValue());
            }

            QueryWrapper<ChatRecord> todayQuestionQuery = new QueryWrapper<>();
            todayQuestionQuery.eq("userId", userId);
            todayQuestionQuery.eq("DATE(createTime)", today);
            todayQuestionQuery.select("count(*) as count");
            List<Map<String, Object>> todayResultList = chatRecordMapper.selectMaps(todayQuestionQuery);
            if (todayResultList != null && !todayResultList.isEmpty()) {
                Map<String, Object> result = todayResultList.get(0);
                vo.setTodayQuestions(((Number) result.get("count")).intValue());
            }

            QueryWrapper<UserQuota> quotaQuery = new QueryWrapper<>();
            quotaQuery.eq("userId", userId);
            quotaQuery.select("totalQuota", "usedQuota", "remainingQuota");
            List<Map<String, Object>> quotaResultList = userQuotaMapper.selectMaps(quotaQuery);
            if (quotaResultList != null && !quotaResultList.isEmpty()) {
                Map<String, Object> result = quotaResultList.get(0);
                vo.setTotalQuota(result.get("totalQuota") != null ? ((Number) result.get("totalQuota")).intValue() : 0);
                vo.setRemainingQuota(result.get("remainingQuota") != null ? ((Number) result.get("remainingQuota")).intValue() : 0);
                vo.setTotalQuotaUsage(result.get("usedQuota") != null ? ((Number) result.get("usedQuota")).longValue() : 0L);
            }

            QueryWrapper<ChatRecord> todayQuotaQuery = new QueryWrapper<>();
            todayQuotaQuery.eq("userId", userId);
            todayQuotaQuery.eq("DATE(createTime)", today);
            todayQuotaQuery.select("count(*) as count");
            List<Map<String, Object>> todayQuotaResultList = chatRecordMapper.selectMaps(todayQuotaQuery);
            if (todayQuotaResultList != null && !todayQuotaResultList.isEmpty()) {
                Map<String, Object> result = todayQuotaResultList.get(0);
                vo.setTodayQuotaUsage(result.get("count") != null ? ((Number) result.get("count")).longValue() : 0L);
            }

        } catch (Exception e) {
            log.error("获取用户 {} 的BI概览数据失败", userId, e);
        }

        return vo;
    }

    @Override
    public List<BiChartItemVO> getUserQuestionTrend(Long userId, int days) {
        List<BiChartItemVO> result = new ArrayList<>();
        LocalDate endDate = LocalDate.now();
        LocalDate startDate = endDate.minusDays(days - 1);

        try {
            QueryWrapper<ChatRecord> queryWrapper = new QueryWrapper<>();
            queryWrapper.eq("userId", userId);
            queryWrapper.select("DATE(createTime) as statDate", "count(*) as count");
            queryWrapper.between("DATE(createTime)", startDate.format(DATE_FORMATTER), endDate.format(DATE_FORMATTER));
            queryWrapper.eq("isDelete", 0);
            queryWrapper.groupBy("DATE(createTime)");
            queryWrapper.orderByAsc("statDate");

            List<Map<String, Object>> queryResult = chatRecordMapper.selectMaps(queryWrapper);

            for (Map<String, Object> row : queryResult) {
                String dateStr = row.get("statDate") != null ? row.get("statDate").toString() : "";
                Number count = (Number) row.get("count");
                result.add(new BiChartItemVO(dateStr, count != null ? count.longValue() : 0L));
            }

        } catch (Exception e) {
            log.error("获取用户 {} 的问答趋势数据失败", userId, e);
        }

        return fillMissingDates(result, days);
    }

    @Override
    public List<BiChartItemVO> getUserDocumentTrend(Long userId, int days) {
        List<BiChartItemVO> result = new ArrayList<>();
        LocalDate endDate = LocalDate.now();
        LocalDate startDate = endDate.minusDays(days - 1);

        try {
            QueryWrapper<Document> queryWrapper = new QueryWrapper<>();
            queryWrapper.eq("userId", userId);
            queryWrapper.eq("isDelete", 0);
            queryWrapper.select("DATE(createTime) as statDate", "count(*) as count");
            queryWrapper.between("DATE(createTime)", startDate.format(DATE_FORMATTER), endDate.format(DATE_FORMATTER));
            queryWrapper.groupBy("DATE(createTime)");
            queryWrapper.orderByAsc("statDate");

            List<Map<String, Object>> queryResult = documentMapper.selectMaps(queryWrapper);

            for (Map<String, Object> row : queryResult) {
                String dateStr = row.get("statDate") != null ? row.get("statDate").toString() : "";
                Number count = (Number) row.get("count");
                result.add(new BiChartItemVO(dateStr, count != null ? count.longValue() : 0L));
            }

        } catch (Exception e) {
            log.error("获取用户 {} 的文档趋势数据失败", userId, e);
        }

        return fillMissingDates(result, days);
    }

    @Override
    public List<BiChartItemVO> getUserQuotaTrend(Long userId, int days) {
        List<BiChartItemVO> result = new ArrayList<>();
        LocalDate endDate = LocalDate.now();
        LocalDate startDate = endDate.minusDays(days - 1);

        try {
            QueryWrapper<ChatRecord> queryWrapper = new QueryWrapper<>();
            queryWrapper.eq("userId", userId);
            queryWrapper.select("DATE(createTime) as statDate", "count(*) as count");
            queryWrapper.between("DATE(createTime)", startDate.format(DATE_FORMATTER), endDate.format(DATE_FORMATTER));
            queryWrapper.eq("isDelete", 0);
            queryWrapper.groupBy("DATE(createTime)");
            queryWrapper.orderByAsc("statDate");

            List<Map<String, Object>> queryResult = chatRecordMapper.selectMaps(queryWrapper);

            for (Map<String, Object> row : queryResult) {
                String dateStr = row.get("statDate") != null ? row.get("statDate").toString() : "";
                Number count = (Number) row.get("count");
                result.add(new BiChartItemVO(dateStr, count != null ? count.longValue() : 0L));
            }

        } catch (Exception e) {
            log.error("获取用户 {} 的配额消耗趋势数据失败", userId, e);
        }

        return fillMissingDates(result, days);
    }

    /**
     * 填充缺失的日期数据
     */
    private List<BiChartItemVO> fillMissingDates(List<BiChartItemVO> originalData, int days) {
        if (originalData.isEmpty()) {
            // 如果没有任何数据，生成完整的日期列表
            List<BiChartItemVO> result = new ArrayList<>();
            LocalDate endDate = LocalDate.now();
            for (int i = days - 1; i >= 0; i--) {
                String dateStr = endDate.minusDays(i).format(DATE_FORMATTER);
                result.add(new BiChartItemVO(dateStr, 0L));
            }
            return result;
        }

        // 创建日期到数据的映射
        Map<String, Long> dataMap = originalData.stream()
                .collect(Collectors.toMap(BiChartItemVO::getName, BiChartItemVO::getValue));

        // 生成完整的日期列表
        List<BiChartItemVO> result = new ArrayList<>();
        LocalDate endDate = LocalDate.now();
        for (int i = days - 1; i >= 0; i--) {
            String dateStr = endDate.minusDays(i).format(DATE_FORMATTER);
            Long value = dataMap.getOrDefault(dateStr, 0L);
            result.add(new BiChartItemVO(dateStr, value));
        }

        return result;
    }
}
