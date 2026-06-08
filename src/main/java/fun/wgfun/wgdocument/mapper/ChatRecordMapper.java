package fun.wgfun.wgdocument.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import fun.wgfun.wgdocument.model.entity.ChatRecord;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

import java.util.List;

/**
* @author 86139
* @description 针对表【chat_record(AI对话记录表)】的数据库操作Mapper
*/
public interface ChatRecordMapper extends BaseMapper<ChatRecord> {

    @Select("SELECT id, userId, documentId, sessionId, question, answer, sourceChunks, modelType, tokenUsage, createTime, updateTime FROM chat_record WHERE documentId = #{documentId} AND isDelete = 0 ORDER BY createTime DESC")
    List<ChatRecord> selectByDocumentId(@Param("documentId") Long documentId);
}




