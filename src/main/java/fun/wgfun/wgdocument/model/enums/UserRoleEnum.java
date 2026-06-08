package fun.wgfun.wgdocument.model.enums;

import lombok.Getter;
import org.apache.commons.lang3.ObjectUtils;

import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * 用户角色枚举
 */
@Getter
public enum UserRoleEnum {

    // 此部分可扩展
    USER("用户", 1),
    ADMIN("管理员", 0),
    VIP("VIP用户", 2),
    BAN("被封号", 3);

    private final String text;
    private final int value;

    // 缓存 Map: value -> Enum，用于 O(1) 查找
    private static final Map<Integer, UserRoleEnum> VALUE_MAP = Arrays.stream(values())
            .collect(Collectors.toMap(UserRoleEnum::getValue, Function.identity()));

    UserRoleEnum(String text, int value) {
        this.text = text;
        this.value = value;
    }

    /**
     * 获取值列表
     * @return 值列表
     */
    public static List<Integer> getValues() {
        return Arrays.stream(values())
                .map(UserRoleEnum::getValue).toList();
    }

    /**
     * 根据 value 获取枚举
     * @param value 枚举值 (Integer)
     * @return 枚举，未找到返回 null
     */
    public static UserRoleEnum getEnumByValue(Integer value) {
        if (ObjectUtils.isEmpty(value)) {
            return null;
        }
        return VALUE_MAP.get(value);
    }

    public boolean matches(int roleValue) {
        return this.value == roleValue;
    }
}