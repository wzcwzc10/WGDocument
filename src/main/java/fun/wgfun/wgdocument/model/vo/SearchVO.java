package fun.wgfun.wgdocument.model.vo;


import lombok.Data;

import java.io.Serial;
import java.io.Serializable;
import java.util.List;

/**
 * 聚合搜索
 */
@Data
public class SearchVO implements Serializable {

    private List<UserVO> userList;

    private List<?> dataList;

    @Serial
    private static final long serialVersionUID = 1L;

}
