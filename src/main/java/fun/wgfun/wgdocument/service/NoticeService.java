package fun.wgfun.wgdocument.service;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.IService;
import fun.wgfun.wgdocument.model.entity.Notice;

import java.util.List;

/**
* @author 86139
* @description 针对表【notice(系统公告表)】的数据库操作Service
* @createDate 2026-03-05 18:35:04
*/
public interface NoticeService extends IService<Notice> {

    /**
     * 获取公告列表（分页）
     * @param pageNum 页码
     * @param pageSize 每页大小
     * @param status 状态，可选
     * @return 公告列表
     */
    Page<Notice> getNoticePage(long pageNum, long pageSize, Integer status);

    /**
     * 获取公告详情
     * @param id 公告ID
     * @return 公告详情
     */
    Notice getNoticeById(Long id);

    /**
     * 创建公告
     * @param notice 公告信息
     * @return 创建结果
     */
    boolean createNotice(Notice notice);

    /**
     * 更新公告
     * @param notice 公告信息
     * @return 更新结果
     */
    boolean updateNotice(Notice notice);

    /**
     * 删除公告
     * @param id 公告ID
     * @return 删除结果
     */
    boolean deleteNotice(Long id);

    /**
     * 获取最新公告
     * @param limit 数量限制
     * @return 最新公告列表
     */
    List<Notice> getLatestNotices(int limit);
}
