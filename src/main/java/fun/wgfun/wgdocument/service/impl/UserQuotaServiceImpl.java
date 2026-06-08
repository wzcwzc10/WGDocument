package fun.wgfun.wgdocument.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import fun.wgfun.wgdocument.mapper.UserQuotaMapper;
import fun.wgfun.wgdocument.model.entity.UserQuota;
import fun.wgfun.wgdocument.service.UserQuotaService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.util.Date;


/**
* @author 86139
* @description 针对表【user_quota(用户接口配额表)】的数据库操作Service实现
* @createDate 2026-03-05 18:35:04
*/
@Service
public class UserQuotaServiceImpl extends ServiceImpl<UserQuotaMapper, UserQuota> implements UserQuotaService {


    @Override
    public Page<UserQuota> getUserQuotaPage(long pageNum, long pageSize, Long userId) {
        QueryWrapper<UserQuota> queryWrapper = new QueryWrapper<>();
        if (userId != null) {
            queryWrapper.eq("userId", userId);
        }
        return this.page(new Page<>(pageNum, pageSize), queryWrapper);
    }

    @Override
    public boolean setUserQuota(Long userId, Integer totalQuota) {
        QueryWrapper<UserQuota> queryWrapper = new QueryWrapper<>();
        queryWrapper.eq("userId", userId);
        UserQuota userQuota = this.getOne(queryWrapper);
        boolean result;
        if (userQuota == null) {
            // 创建新的配额记录
            userQuota = new UserQuota();
            userQuota.setUserId(userId);
            userQuota.setTotalQuota(totalQuota);
            userQuota.setUsedQuota(0);
            userQuota.setRemainingQuota(totalQuota);
            userQuota.setResetTime(new Date());
            result = this.save(userQuota);
        } else {
            // 更新现有配额记录
            userQuota.setTotalQuota(totalQuota);
            userQuota.setRemainingQuota(totalQuota - userQuota.getUsedQuota());
            result = this.updateById(userQuota);
        }
        return result;
    }

    @Override
    public boolean resetUserQuota(Long userId) {
        QueryWrapper<UserQuota> queryWrapper = new QueryWrapper<>();
        queryWrapper.eq("userId", userId);
        UserQuota userQuota = this.getOne(queryWrapper);
        if (userQuota == null) {
            return false;
        }
        // 重置配额
        userQuota.setUsedQuota(0);
        userQuota.setRemainingQuota(userQuota.getTotalQuota());
        userQuota.setResetTime(new Date());
        return this.updateById(userQuota);
    }

    @Override
    public boolean deductUserQuota(Long userId, Integer count) {
        QueryWrapper<UserQuota> queryWrapper = new QueryWrapper<>();
        queryWrapper.eq("userId", userId);
        UserQuota userQuota = this.getOne(queryWrapper);
        
        // 对于没有明确配额记录的用户，返回false，禁止使用AI功能
        if (userQuota == null) {
            return false;
        }
        
        // 检查剩余配额是否足够
        if (userQuota.getRemainingQuota() < count) {
            return false;
        }
        
        // 扣除配额
        int newUsedQuota = userQuota.getUsedQuota() + count;
        int newRemainingQuota = userQuota.getRemainingQuota() - count;
        
        // 防止配额出现负数或异常值
        newUsedQuota = Math.max(0, newUsedQuota);
        newRemainingQuota = Math.max(0, newRemainingQuota);
        
        userQuota.setUsedQuota(newUsedQuota);
        userQuota.setRemainingQuota(newRemainingQuota);
        return this.updateById(userQuota);
    }

    @Override
    public UserQuota getUserQuotaByUserId(Long userId) {
        QueryWrapper<UserQuota> queryWrapper = new QueryWrapper<>();
        queryWrapper.eq("userId", userId);
        UserQuota userQuota = this.getOne(queryWrapper);
        if (userQuota == null) {
            // 如果用户没有明确配额记录，创建并保存初始配额记录
            userQuota = new UserQuota();
            userQuota.setUserId(userId);
            userQuota.setTotalQuota(100); // 给新用户默认分配100次配额
            userQuota.setUsedQuota(0);
            userQuota.setRemainingQuota(100);
            userQuota.setResetTime(new Date());
            userQuota.setCreateTime(new Date());
            userQuota.setUpdateTime(new Date());
            this.save(userQuota); // 保存到数据库
        }
        
        // 确保配额不会出现负数或异常值
        userQuota.setUsedQuota(Math.max(0, userQuota.getUsedQuota()));
        userQuota.setTotalQuota(Math.max(0, userQuota.getTotalQuota()));
        userQuota.setRemainingQuota(Math.max(0, userQuota.getRemainingQuota()));
        
        // 确保剩余配额等于总配额减去已使用配额
        int calculatedRemaining = userQuota.getTotalQuota() - userQuota.getUsedQuota();
        userQuota.setRemainingQuota(Math.max(0, calculatedRemaining));
        
        return userQuota;
    }

    @Override
    public Integer getRemainingQuota(Long userId) {
        UserQuota userQuota = getUserQuotaByUserId(userId);
        return userQuota.getRemainingQuota();
    }
}




