package fun.wgfun.wgdocument.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import fun.wgfun.wgdocument.mapper.ChatRecordMapper;
import fun.wgfun.wgdocument.model.entity.ChatRecord;
import fun.wgfun.wgdocument.service.ChatRecordService;

import org.springframework.stereotype.Service;

import java.util.List;

/**
* @author 86139
* @description 针对表【chat_record(AI对话记录表)】的数据库操作Service实现
* @createDate 2026-03-05 18:35:04
*/
@Service
public class ChatRecordServiceImpl extends ServiceImpl<ChatRecordMapper, ChatRecord>
    implements ChatRecordService {

    @Override
    public List<ChatRecord> getByDocumentId(Long documentId) {
        return baseMapper.selectByDocumentId(documentId);
    }
}




