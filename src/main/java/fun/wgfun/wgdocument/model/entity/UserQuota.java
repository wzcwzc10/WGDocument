package fun.wgfun.wgdocument.model.entity;

import com.baomidou.mybatisplus.annotation.*;
import lombok.Data;

import java.util.Date;

/**
 * 用户接口配额表
 * @TableName user_quota
 */
@TableName(value ="user_quota")
@Data
public class UserQuota {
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
     * 总配额次数
     */
    private Integer totalQuota;

    /**
     * 已使用次数
     */
    private Integer usedQuota;

    /**
     * 剩余可用次数
     */
    private Integer remainingQuota;

    /**
     * 配额重置时间
     */
    private Date resetTime;

    /**
     * 创建时间
     */
    @TableField("createTime")
    private Date createTime;

    /**
     * 更新时间
     */
    @TableField("updateTime")
    private Date updateTime;

    /**
     * 是否删除
     */
    @TableLogic
    private Integer isDelete;
}