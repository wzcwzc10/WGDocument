package fun.wgfun.wgdocument.model.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableLogic;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.util.Date;

/**
 * AI对话记录表
 * @TableName chat_record
 */
@TableName(value ="chat_record")
@Data
public class ChatRecord {
    /**
     * id
     */
    @TableId(type = IdType.AUTO)
    private Long id;

    /**
     * 用户ID
     */
    private Long userId;

    /**
     * 关联文档ID (若为通用聊天则为NULL)
     */
    private Long documentId;

    /**
     * 关联知识库ID (若为通用聊天或文档聊天则为NULL)
     */
    private Long knowledgeBaseId;

    /**
     * 会话ID (用于多轮对话上下文)
     */
    private String sessionId;

    /**
     * 用户提问
     */
    private String question;

    /**
     * AI回答
     */
    private String answer;

    /**
     * 参考的文档片段ID列表 (JSON格式)
     */
    private String sourceChunks;

    /**
     * 使用的模型类型
     */
    private String modelType;

    /**
     * 消耗Token数
     */
    private Integer tokenUsage;

    /**
     * 创建时间
     */
    private Date createTime;

    /**
     * 更新时间
     */
    private Date updateTime;

    /**
     * 是否删除
     */
    @TableLogic
    private Integer isDelete;
}