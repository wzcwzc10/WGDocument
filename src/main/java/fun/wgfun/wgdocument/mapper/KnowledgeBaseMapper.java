package fun.wgfun.wgdocument.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import fun.wgfun.wgdocument.model.entity.KnowledgeBase;
import org.apache.ibatis.annotations.Mapper;

/**
 * 知识库Mapper
 */
@Mapper
public interface KnowledgeBaseMapper extends BaseMapper<KnowledgeBase> {
}