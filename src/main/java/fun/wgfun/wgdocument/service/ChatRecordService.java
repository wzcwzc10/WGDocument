package fun.wgfun.wgdocument.service;

import com.baomidou.mybatisplus.extension.service.IService;
import fun.wgfun.wgdocument.model.entity.ChatRecord;

import java.util.List;


/**
* @author 86139
* @description 针对表【chat_record(AI对话记录表)】的数据库操作Service
* @createDate 2026-03-05 18:35:04
*/
public interface ChatRecordService extends IService<ChatRecord> {

    /**
     * 根据文档ID获取对话记录
     * @param documentId 文档ID
     * @return 对话记录列表
     */
    List<ChatRecord> getByDocumentId(Long documentId);
}
