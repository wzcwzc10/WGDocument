package fun.wgfun.wgdocument.model.dto.user;

import lombok.Data;

/**
 * 更新密码请求
 *
 * @author 86139
 * @description 用于用户更新密码的请求DTO
 * @createDate 2026-03-10 16:00:00
 */
@Data
public class UserUpdatePasswordRequest {
    /**
     * 原密码
     */
    private String oldPassword;
    
    /**
     * 新密码
     */
    private String newPassword;
    
    /**
     * 确认新密码
     */
    private String confirmPassword;
}
