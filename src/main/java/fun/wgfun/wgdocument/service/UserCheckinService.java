package fun.wgfun.wgdocument.service;

import com.baomidou.mybatisplus.extension.service.IService;
import fun.wgfun.wgdocument.model.entity.UserCheckin;

/**
 * 用户签到记录Service接口
 */
public interface UserCheckinService extends IService<UserCheckin> {

    /**
     * 用户签到
     *
     * @param userId 用户ID
     * @return 签到结果，返回赠送的配额数量
     */
    Integer checkin(Long userId);

    /**
     * 检查用户今天是否已签到
     *
     * @param userId 用户ID
     * @return 是否已签到
     */
    boolean hasCheckedInToday(Long userId);

    /**
     * 获取用户连续签到天数
     *
     * @param userId 用户ID
     * @return 连续签到天数
     */
    Integer getContinuousCheckinDays(Long userId);

    /**
     * 获取用户本月签到次数
     *
     * @param userId 用户ID
     * @return 本月签到次数
     */
    Integer getMonthCheckinCount(Long userId);
}