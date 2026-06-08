package fun.wgfun.wgdocument.model.entity;

import com.baomidou.mybatisplus.annotation.*;
import lombok.Data;

import java.io.Serializable;
import java.util.Date;

/**
 * BI 用户行为统计表实体
 */
@TableName(value = "bi_user_behavior")
@Data
public class BiUserBehavior implements Serializable {

    private static final long serialVersionUID = 1L;

    /**
     * id
     */
    @TableId(type = IdType.AUTO)
    private Long id;

    /**
     * 统计日期
     */
    private Date statDate;

    /**
     * 用户 ID (0 表示汇总)
     */
    private Long userId;

    /**
     * 登录次数
     */
    private Integer loginCount;

    /**
     * 上传文档次数
     */
    private Integer uploadCount;

    /**
     * 提问次数
     */
    private Integer questionCount;

    /**
     * 下载文档次数
     */
    private Integer downloadCount;

    /**
     * 浏览文档次数
     */
    private Integer viewCount;

    /**
     * 总在线时长 (秒)
     */
    private Long totalDuration;

    /**
     * 创建时间
     */
    @TableField(fill = FieldFill.INSERT)
    private Date createTime;

    /**
     * 更新时间
     */
    @TableField(fill = FieldFill.INSERT_UPDATE)
    private Date updateTime;

    /**
     * 是否删除
     */
    @TableLogic
    private Integer isDelete;
}
