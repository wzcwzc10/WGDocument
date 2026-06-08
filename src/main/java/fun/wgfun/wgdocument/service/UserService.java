package fun.wgfun.wgdocument.service;

import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.IService;
import fun.wgfun.wgdocument.model.dto.user.UserQueryRequest;
import fun.wgfun.wgdocument.model.entity.User;
import fun.wgfun.wgdocument.model.vo.LoginUserVO;
import fun.wgfun.wgdocument.model.vo.UserVO;
import jakarta.servlet.http.HttpServletRequest;

import java.util.List;

/**
* @author 86139
* @description 针对表【user(用户表)】的数据库操作Service
* @createDate 2025-12-01 18:08:40
*/
public interface UserService extends IService<User> {
    /**
     * 用户注册
     * @param userAccount 用户账户
     * @param userPassword 用户密码
     * @param checkPassword 校验密码
     * @return 新用户id
     */
    long userRegister(String userAccount, String userPassword, String checkPassword);

    /**
     * 用户登录
     * @param userAccount 用户账户
     * @param userPassword 用户密码
     * @return 脱敏后的用户信息
     */
    User userLogin(String userAccount, String userPassword, HttpServletRequest request);

    /**
     * 用户脱敏
     * @param originUser 原始用户
     * @return 脱敏后的用户
     */
    User getSafetyUser(User originUser);

    /**
     * 用户注销
     * @param request 请求
     * @return 退出登录结果
     */
    int userLogout(HttpServletRequest request);

    /**
     * 用户更新
     * @param safetyUser 用户信息
     * @return 更新结果
     */
    boolean updateUser(User safetyUser);

    /**
     * 获取当前登录用户
     *
     * @param request
     * @return
     */
    User getLoginUser(HttpServletRequest request);

    /**
     * 是否为管理员
     *
     * @param request
     * @return
     */
    boolean isAdmin(HttpServletRequest request);

    /**
     * 是否为管理员
     *
     * @param user
     * @return
     */
    boolean isAdmin(User user);

    /**
     * 是否被封号
     *
     * @param user
     * @return
     */
    boolean isBan(User user);

    /**
     * 获取脱敏的已登录用户信息
     *
     * @return
     */
    LoginUserVO getLoginUserVO(User user);

    /**
     * 获取脱敏的用户信息
     *
     * @param user
     * @return
     */
    UserVO getUserVO(User user);

    /**
     * 获取脱敏的用户信息
     *
     * @param userList
     * @return
     */
    List<UserVO> getUserVO(List<User> userList);

    /**
     * 获取查询条件
     *
     * @param userQueryRequest
     * @return
     */
    QueryWrapper<User> getQueryWrapper(UserQueryRequest userQueryRequest);

    /**
     * 分页查询用户
     * @param userQueryRequest
     */
    Page<UserVO> listUserVOByPage(UserQueryRequest userQueryRequest);
    
    /**
     * 更新用户密码
     * @param oldPassword 原密码
     * @param newPassword 新密码
     * @param confirmPassword 确认新密码
     * @param request 请求
     * @return 更新结果
     */
    boolean updatePassword(String oldPassword, String newPassword, String confirmPassword, HttpServletRequest request);
}