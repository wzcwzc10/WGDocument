package fun.wgfun.wgdocument.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import fun.wgfun.wgdocument.mapper.NoticeMapper;
import fun.wgfun.wgdocument.model.entity.Notice;
import fun.wgfun.wgdocument.service.NoticeService;
import org.springframework.stereotype.Service;

import java.util.List;

/**
* @author 86139
* @description 针对表【notice(系统公告表)】的数据库操作Service实现
* @createDate 2026-03-05 18:35:04
*/
@Service
public class NoticeServiceImpl extends ServiceImpl<NoticeMapper, Notice>
    implements NoticeService {

    @Override
    public Page<Notice> getNoticePage(long pageNum, long pageSize, Integer status) {
        Page<Notice> page = new Page<>(pageNum, pageSize);
        LambdaQueryWrapper<Notice> queryWrapper = new LambdaQueryWrapper<>();
        
        // 筛选上架状态的公告
        if (status != null) {
            queryWrapper.eq(Notice::getStatus, status);
        } else {
            queryWrapper.eq(Notice::getStatus, 1); // 默认只显示上架状态
        }
        
        // 按优先级和创建时间排序
        queryWrapper.orderByDesc(Notice::getPriority);
        queryWrapper.orderByDesc(Notice::getCreateTime);
        
        return this.page(page, queryWrapper);
    }

    @Override
    public Notice getNoticeById(Long id) {
        LambdaQueryWrapper<Notice> queryWrapper = new LambdaQueryWrapper<>();
        queryWrapper.eq(Notice::getId, id);
        queryWrapper.eq(Notice::getStatus, 1); // 只返回上架状态的公告
        return this.getOne(queryWrapper);
    }

    @Override
    public boolean createNotice(Notice notice) {
        return this.save(notice);
    }

    @Override
    public boolean updateNotice(Notice notice) {
        return this.updateById(notice);
    }

    @Override
    public boolean deleteNotice(Long id) {
        return this.removeById(id);
    }

    @Override
    public List<Notice> getLatestNotices(int limit) {
        LambdaQueryWrapper<Notice> queryWrapper = new LambdaQueryWrapper<>();
        queryWrapper.eq(Notice::getStatus, 1); // 只显示上架状态
        queryWrapper.orderByDesc(Notice::getCreateTime);
        queryWrapper.last("LIMIT " + limit);
        return this.list(queryWrapper);
    }
}


