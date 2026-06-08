package fun.wgfun.wgdocument.model.vo;

import lombok.Data;

import java.io.Serial;
import java.io.Serializable;

/**
 * BI 统计图表数据项 VO
 */
@Data
public class BiChartItemVO implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    /**
     * 日期或分类名称
     */
    private String name;

    /**
     * 数值
     */
    private Long value;

    /**
     * 额外数据 (可选)
     */
    private Object extra;

    public BiChartItemVO() {
    }

    public BiChartItemVO(String name, Long value) {
        this.name = name;
        this.value = value;
    }
}
