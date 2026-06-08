package fun.wgfun.wgdocument.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import fun.wgfun.wgdocument.mapper.UserCheckinMapper;
import fun.wgfun.wgdocument.model.entity.UserCheckin;
import fun.wgfun.wgdocument.service.UserCheckinService;
import fun.wgfun.wgdocument.service.UserQuotaService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.List;

/**
 * 用户签到记录Service实现
 */
@Service
public class UserCheckinServiceImpl extends ServiceImpl<UserCheckinMapper, UserCheckin> implements UserCheckinService {

    @Autowired
    private UserQuotaService userQuotaService;

    // 签到赠送的配额数量
    private static final Integer CHECKIN_REWARD_QUOTA = 10;
    // 日期格式
    private static final SimpleDateFormat DATE_FORMAT = new SimpleDateFormat("yyyy-MM-dd");
    private static final SimpleDateFormat MONTH_FORMAT = new SimpleDateFormat("yyyy-MM");

    @Override
    @Transactional(rollbackFor = Exception.class)
    public Integer checkin(Long userId) {
        // 检查用户今天是否已签到
        if (hasCheckedInToday(userId)) {
            return 0; // 已签到，不重复赠送
        }

        // 获取当前日期
        String today = DATE_FORMAT.format(new Date());
        String currentMonth = MONTH_FORMAT.format(new Date());

        // 1. 创建签到记录
        UserCheckin checkin = new UserCheckin();
        checkin.setUserId(userId);
        checkin.setCheckinDate(today);
        checkin.setRewardQuota(CHECKIN_REWARD_QUOTA);
        checkin.setCreateTime(new Date());
        checkin.setUpdateTime(new Date());
        this.save(checkin);

        // 2. 增加用户配额
        // 获取用户当前配额
        userQuotaService.setUserQuota(userId, userQuotaService.getUserQuotaByUserId(userId).getTotalQuota() + CHECKIN_REWARD_QUOTA);

        return CHECKIN_REWARD_QUOTA;
    }

    @Override
    public boolean hasCheckedInToday(Long userId) {
        String today = DATE_FORMAT.format(new Date());
        QueryWrapper<UserCheckin> queryWrapper = new QueryWrapper<>();
        queryWrapper.eq("userId", userId)
                .eq("checkinDate", today)
                .eq("isDelete", 0);
        return this.count(queryWrapper) > 0;
    }

    @Override
    public Integer getContinuousCheckinDays(Long userId) {
        // 简化实现，返回30天内的连续签到天数
        // 实际项目中需要更复杂的逻辑来计算连续签到
        return 0;
    }

    @Override
    public Integer getMonthCheckinCount(Long userId) {
        String currentMonth = MONTH_FORMAT.format(new Date());
        QueryWrapper<UserCheckin> queryWrapper = new QueryWrapper<>();
        queryWrapper.eq("userId", userId)
                .likeRight("checkinDate", currentMonth)
                .eq("isDelete", 0);
        long count = this.count(queryWrapper);
        return (int) count;
    }
}