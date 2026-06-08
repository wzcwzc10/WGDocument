package fun.wgfun.wgdocument.service;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.IService;
import fun.wgfun.wgdocument.model.entity.UserQuota;


/**
* @author 86139
* @description 针对表【user_quota(用户接口配额表)】的数据库操作Service
* @createDate 2026-03-05 18:35:04
*/
public interface UserQuotaService extends IService<UserQuota> {

    /**
     * 获取用户配额列表（分页）
     * @param pageNum 页码
     * @param pageSize 页大小
     * @param userId 用户ID
     * @return 用户配额列表
     */
    Page<UserQuota> getUserQuotaPage(long pageNum, long pageSize, Long userId);

    /**
     * 为用户设置配额
     * @param userId 用户ID
     * @param totalQuota 总配额
     * @return 是否成功
     */
    boolean setUserQuota(Long userId, Integer totalQuota);

    /**
     * 重置用户配额
     * @param userId 用户ID
     * @return 是否成功
     */
    boolean resetUserQuota(Long userId);
    
    /**
     * 扣除用户配额
     * @param userId 用户ID
     * @param count 扣除数量
     * @return 是否成功
     */
    boolean deductUserQuota(Long userId, Integer count);
    
    /**
     * 获取用户当前配额信息
     * @param userId 用户ID
     * @return 用户配额信息
     */
    UserQuota getUserQuotaByUserId(Long userId);
    
    /**
     * 获取用户剩余配额
     * @param userId 用户ID
     * @return 用户剩余配额
     */
    Integer getRemainingQuota(Long userId);
}
