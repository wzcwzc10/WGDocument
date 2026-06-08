package fun.wgfun.wgdocument.controller;

import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import fun.wgfun.wgdocument.annotation.AuthCheck;
import fun.wgfun.wgdocument.common.BaseResponse;
import fun.wgfun.wgdocument.common.DeleteRequest;
import fun.wgfun.wgdocument.common.ErrorCode;
import fun.wgfun.wgdocument.common.ResultUtils;
import fun.wgfun.wgdocument.exception.BusinessException;
import fun.wgfun.wgdocument.exception.ThrowUtils;
import fun.wgfun.wgdocument.model.dto.user.*;
import fun.wgfun.wgdocument.model.entity.User;
import fun.wgfun.wgdocument.model.vo.LoginUserVO;
import fun.wgfun.wgdocument.model.vo.UserVO;
import fun.wgfun.wgdocument.service.UserQuotaService;
import fun.wgfun.wgdocument.service.UserService;
import jakarta.annotation.Resource;
import jakarta.servlet.http.HttpServletRequest;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.lang3.StringUtils;
import org.springframework.beans.BeanUtils;
import org.springframework.util.DigestUtils;
import org.springframework.web.bind.annotation.*;

import java.util.Date;
import java.util.List;

import static fun.wgfun.wgdocument.constant.UserConstant.ADMIN_ROLE;

/**
 * 用户接口
 */
@RestController
@RequestMapping("/api/user")
@Slf4j
public class UserController {

    @Resource
    private UserService userService;
    
    @Resource
    private UserQuotaService userQuotaService;

    // region 登录相关

    /**
     * 用户注册
     */
    @PostMapping("/register")
    public BaseResponse<Long> userRegister(@RequestBody UserRegisterRequest userRegisterRequest) {
        if (userRegisterRequest == null) {
            throw new BusinessException(ErrorCode.PARAMS_ERROR);
        }
        String userAccount = userRegisterRequest.getUserAccount();
        String userPassword = userRegisterRequest.getUserPassword();
        String checkPassword = userRegisterRequest.getCheckPassword();

        // 统一抛异常，不再返回 error 对象
        if (StringUtils.isAnyBlank(userAccount, userPassword, checkPassword)) {
            throw new BusinessException(ErrorCode.PARAMS_ERROR, "参数不能为空");
        }

        long result = userService.userRegister(userAccount, userPassword, checkPassword);
        return ResultUtils.success(result);
    }

    /**
     * 用户登录
     * 返回 LoginUserVO 而不是 User 实体
     */
    @PostMapping("/login")
    public BaseResponse<LoginUserVO> userLogin(@RequestBody UserLoginRequest userLoginRequest, HttpServletRequest request) {
        if (userLoginRequest == null) {
            throw new BusinessException(ErrorCode.PARAMS_ERROR);
        }
        String userAccount = userLoginRequest.getUserAccount();
        String userPassword = userLoginRequest.getUserPassword();
        if (StringUtils.isAnyBlank(userAccount, userPassword)) {
            throw new BusinessException(ErrorCode.PARAMS_ERROR);
        }
        User user = userService.userLogin(userAccount, userPassword, request);
        if (user == null) {
            throw new BusinessException(ErrorCode.LOGIN_FAILED);
        }
        LoginUserVO loginUserVO = userService.getLoginUserVO(user);
        return ResultUtils.success(loginUserVO);
    }

    /**
     * 用户注销
     */
    @PostMapping("/logout")
    public BaseResponse<Boolean> userLogout(HttpServletRequest request) {
        if (request == null) {
            throw new BusinessException(ErrorCode.PARAMS_ERROR);
        }
        userService.userLogout(request);
        return ResultUtils.success(true);
    }

    /**
     * 获取当前登录用户
     * 返回脱敏后的 VO
     */
    @GetMapping("/current")
    public BaseResponse<LoginUserVO> getCurrentUser(HttpServletRequest request) {
        User user = userService.getLoginUser(request); // 假设 Service 有此方法获取当前用户
        return ResultUtils.success(userService.getLoginUserVO(user));
    }

    // endregion

    // region 增删改查 (管理员功能)

    /**
     * 创建用户 (仅管理员)
     * 使用 @AuthCheck 替代手动判断
     */
    @PostMapping("/add")
    @AuthCheck(mustRole = ADMIN_ROLE)
    public BaseResponse<Long> addUser(@RequestBody UserAddRequest userAddRequest) {
        if (userAddRequest == null) {
            throw new BusinessException(ErrorCode.PARAMS_ERROR);
        }
        if (StringUtils.isAnyBlank(userAddRequest.getUserAccount(), userAddRequest.getUserPassword())) {
            throw new BusinessException(ErrorCode.PARAMS_ERROR, "账号或密码不能为空");
        }
        if (userAddRequest.getUserPassword().length() < 5) {
            throw new BusinessException(ErrorCode.PARAMS_ERROR, "用户密码过短");
        }
        User user = new User();
        BeanUtils.copyProperties(userAddRequest, user);
        // 密码加密
        String encryptPassword = DigestUtils.md5DigestAsHex(("wgzc" + userAddRequest.getUserPassword()).getBytes());
        user.setUserPassword(encryptPassword);
        // 实际调用 Service 保存
        boolean result = userService.save(user);
        ThrowUtils.throwIf(!result, ErrorCode.SYSTEM_ERROR);
        // 为新用户分配初始 AI 功能使用配额 100 次
        boolean quotaResult = userQuotaService.setUserQuota(user.getId(), 100);
        if (!quotaResult) {
            log.error("为用户" + user.getId() + "分配初始配额失败");
        }
        return ResultUtils.success(user.getId());
    }

    /**
     * 删除用户 (仅管理员)
     * 使用 DeleteRequest DTO，避免直接传 long
     */
    @PostMapping("/delete")
    @AuthCheck(mustRole = ADMIN_ROLE)
    public BaseResponse<Boolean> deleteUser(@RequestBody DeleteRequest deleteRequest) {
        if (deleteRequest == null || deleteRequest.getId() <= 0) {
            throw new BusinessException(ErrorCode.PARAMS_ERROR);
        }
        boolean b = userService.removeById(deleteRequest.getId());
        return ResultUtils.success(b);
    }

    /**
     * 更新用户 (仅管理员)
     * 注意：这是管理员修改他人信息，与下方的 updateMyUser 区分
     */
    @PostMapping("/update")
    @AuthCheck(mustRole = ADMIN_ROLE)
    public BaseResponse<Boolean> updateUser(@RequestBody UserUpdateRequest userUpdateRequest) {
        if (userUpdateRequest == null || userUpdateRequest.getId() == null) {
            throw new BusinessException(ErrorCode.PARAMS_ERROR);
        }
        User user = new User();
        BeanUtils.copyProperties(userUpdateRequest, user);
        boolean result = userService.updateById(user);
        ThrowUtils.throwIf(!result, ErrorCode.SYSTEM_ERROR);
        return ResultUtils.success(true);
    }

    /**
     * 根据 id 获取用户 (仅管理员)
     */
    @GetMapping("/get")
    @AuthCheck(mustRole = ADMIN_ROLE)
    public BaseResponse<UserVO> getUserById(long id) {
        if (id <= 0) {
            throw new BusinessException(ErrorCode.PARAMS_ERROR);
        }
        User user = userService.getById(id);
        ThrowUtils.throwIf(user == null, ErrorCode.NULL_ERROR);
        UserVO userVO = userService.getUserVO(user);
        return ResultUtils.success(userVO);
    }

    /**
     * 分页获取用户列表 (仅管理员)
     * 返回原始 User 列表供管理后台使用
     */
    @PostMapping("/list/page")
    @AuthCheck(mustRole = ADMIN_ROLE)
    public BaseResponse<Page<User>> listUserByPage(@RequestBody UserQueryRequest userQueryRequest) {
        long current = userQueryRequest.getCurrent();
        long size = userQueryRequest.getPageSize();
        Page<User> userPage = userService.page(new Page<>(current, size),
                userService.getQueryWrapper(userQueryRequest));
        return ResultUtils.success(userPage);
    }

    // endregion

    // region 普通用户功能

    /**
     * 分页获取用户封装列表 (公开或登录可见)
     * 返回脱敏的 UserVO 列表
     */
    @PostMapping("/list/page/vo")
  public BaseResponse<Page<UserVO>> listUserVOByPage(@RequestBody UserQueryRequest userQueryRequest) {
        if (userQueryRequest == null) {
            throw new BusinessException(ErrorCode.PARAMS_ERROR);
        }
        long current = userQueryRequest.getCurrent();
        long size = userQueryRequest.getPageSize();
        
        // 限制分页大小，最大为 20
        if (size > 20) {
            size = 20;
        }
        if (current < 1) {
            current = 1;
        }

        Page<User> userPage = userService.page(new Page<>(current, size),
               userService.getQueryWrapper(userQueryRequest));

        // 转换为 VO
        Page<UserVO> userVOPage = new Page<>(current, size, userPage.getTotal());
        List<UserVO> userVOList = userService.getUserVO(userPage.getRecords());
       userVOPage.setRecords(userVOList);

        return ResultUtils.success(userVOPage);
    }

    /**
     * 搜索用户
     * 逻辑：仅管理员可搜索
     */
    @GetMapping("/search")
    @AuthCheck(mustRole = ADMIN_ROLE) // 如果允许所有人搜索，则注释掉
    public BaseResponse<List<UserVO>> searchUsers(String username) {
        QueryWrapper<User> queryWrapper = new QueryWrapper<>();
        if (StringUtils.isNotBlank(username)) {
            queryWrapper.like("userName", username);
        }
        // 只查询非敏感字段或通过 Service 转换
        List<User> userList = userService.list(queryWrapper);
        List<UserVO> userVOList = userService.getUserVO(userList);
        return ResultUtils.success(userVOList);
    }

    /**
     * 更新个人信息 (用户修改自己的信息)
     * 自动获取当前登录用户 ID，防止越权
     */
    @PostMapping("/update/my")
    public BaseResponse<Boolean> updateMyUser(@RequestBody UserUpdateMyRequest userUpdateMyRequest,
                                              HttpServletRequest request) {
        if (userUpdateMyRequest == null) {
            throw new BusinessException(ErrorCode.PARAMS_ERROR);
        }
        // 获取当前登录用户
        User loginUser = userService.getLoginUser(request);

        User user = new User();
        BeanUtils.copyProperties(userUpdateMyRequest, user);
        // 强制绑定当前用户 ID，防止前端篡改
        user.setId(loginUser.getId());
        // 设置更新时间
        user.setUpdateTime(new Date());

        boolean result = userService.updateById(user);
        ThrowUtils.throwIf(!result, ErrorCode.SYSTEM_ERROR);
        return ResultUtils.success(true);
    }
    
    /**
     * 更新用户密码
     * 自动获取当前登录用户 ID，防止越权
     */
    @PostMapping("/update/password")
    public BaseResponse<Boolean> updatePassword(@RequestBody UserUpdatePasswordRequest userUpdatePasswordRequest,
                                               HttpServletRequest request) {
        if (userUpdatePasswordRequest == null) {
            throw new BusinessException(ErrorCode.PARAMS_ERROR);
        }
        
        String oldPassword = userUpdatePasswordRequest.getOldPassword();
        String newPassword = userUpdatePasswordRequest.getNewPassword();
        String confirmPassword = userUpdatePasswordRequest.getConfirmPassword();
        
        boolean result = userService.updatePassword(oldPassword, newPassword, confirmPassword, request);
        ThrowUtils.throwIf(!result, ErrorCode.SYSTEM_ERROR);
        return ResultUtils.success(true);
    }
}