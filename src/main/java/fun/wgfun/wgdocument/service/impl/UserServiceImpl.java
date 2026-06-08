package fun.wgfun.wgdocument.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.baomidou.mybatisplus.core.toolkit.CollectionUtils;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import fun.wgfun.wgdocument.common.ErrorCode;
import fun.wgfun.wgdocument.constant.Common;
import fun.wgfun.wgdocument.exception.BusinessException;
import fun.wgfun.wgdocument.mapper.UserMapper;
import fun.wgfun.wgdocument.model.dto.user.UserQueryRequest;
import fun.wgfun.wgdocument.model.entity.User;
import fun.wgfun.wgdocument.model.enums.UserRoleEnum;
import fun.wgfun.wgdocument.model.vo.LoginUserVO;
import fun.wgfun.wgdocument.model.vo.UserVO;
import fun.wgfun.wgdocument.service.UserQuotaService;
import fun.wgfun.wgdocument.service.UserService;
import fun.wgfun.wgdocument.util.JwtUtil;
import jakarta.annotation.Resource;
import jakarta.servlet.http.HttpServletRequest;
import org.apache.commons.lang3.StringUtils;
import org.springframework.beans.BeanUtils;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.DigestUtils;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Collectors;

import static fun.wgfun.wgdocument.constant.UserConstant.USER_LOGIN_STATE;

/**
* @author 86139
* @description 针对表【user(用户表)】的数据库操作Service实现
* @createDate 2025-12-01 18:08:40
*/
@Service
public class UserServiceImpl extends ServiceImpl<UserMapper, User> implements UserService {
    // 注入 UserMapper
    @Resource
    private UserMapper userMapper;
    
    @Resource
    private UserQuotaService userQuotaService;

    /**
     * 盐值，混淆密码
     */
    private static final String SALT = "wgzc";

    @Override
    public long userRegister(String userAccount, String userPassword, String checkPassword) {
        /* 1. 校验 */
        if (StringUtils.isAnyBlank(userAccount, userPassword, checkPassword)) {
            throw new BusinessException(ErrorCode.PARAMS_ERROR, "参数为空");
        }
        if (userAccount.length() < 2) {
            throw new BusinessException(ErrorCode.PARAMS_ERROR, "用户账号过短");
        }
        if (userPassword.length() < 5 || checkPassword.length() < 5) {
            throw new BusinessException(ErrorCode.PARAMS_ERROR, "用户密码过短");
        }

        //账户不能包含特殊字符
        String validateRegExp = "^[A-Za-z0-9_\\-\\u4e00-\\u9fa5]+$";
        Matcher matcher = Pattern.compile(validateRegExp).matcher(userAccount);
        if (!matcher.matches()) {
            throw new BusinessException(ErrorCode.PARAMS_ERROR, "用户账号包含特殊字符");
        }

        //校验密码是否相同
        if (!userPassword.equals(checkPassword)) {
            throw new BusinessException(ErrorCode.PARAMS_ERROR, "两次输入的密码不一致");
        }

        //账户不能重复
        QueryWrapper<User> queryWrapper = new QueryWrapper<>();
        queryWrapper.eq("userAccount", userAccount);
        Long count = userMapper.selectCount(queryWrapper);
        if (count > 0) {
            throw new BusinessException(ErrorCode.PARAMS_ERROR, "用户账号重复");
        }
        /* 加密 */
        String encryptPassword = DigestUtils.md5DigestAsHex((SALT + userPassword).getBytes());

        /* 插入数据 */
        User user = new User();
        user.setUserAccount(userAccount);
        user.setUserPassword(encryptPassword);
        user.setUserRole(UserRoleEnum.USER.getValue()); // 设置默认角色为普通用户
        boolean saveResult = this.save(user);
        if (!saveResult) {
            throw new BusinessException(ErrorCode.SYSTEM_ERROR, "用户注册失败");
        }
        
        // 为新用户分配初始 AI 功能使用配额 100 次
        boolean quotaResult = userQuotaService.setUserQuota(user.getId(), 100);
        if (!quotaResult) {
            log.error("为用户分配初始配额失败");
        }
        
        return user.getId();
    }

    /**
     * 用户登录
     * @param userAccount 账号
     * @param userPassword 密码
     * @param request 请求
     * @return 脱敏后的用户信息
     */
    @Override
    public User userLogin(String userAccount, String userPassword, HttpServletRequest request) {
        /* 1. 校验 */
        if (StringUtils.isAnyBlank(userAccount,userPassword)) {
            return null;
        }
        if(userAccount.length() < 2){
            return null;
        }
        if(userPassword.length() < 5){
            return null;
        }

        //账户不能包含特殊字符
        String validPattern = "^[A-Za-z0-9_\\-\\u4e00-\\u9fa5]+$";
        Matcher matcher = Pattern.compile(validPattern).matcher(userAccount);
        if (!matcher.matches()) {
            return null;
        }

        /* 2.加密 */
        String encryptPassword = DigestUtils.md5DigestAsHex((SALT + userPassword).getBytes());
        //查询用户是否存在
        QueryWrapper<User> queryWrapper = new QueryWrapper<>();
        queryWrapper.eq("userAccount",userAccount);
        queryWrapper.eq("userPassword",encryptPassword);
        User user = userMapper.selectOne(queryWrapper);
        if (user == null) {
            log.error("user login failed,userAccount cannot match userPassword");
            return null;
        }
        /* 3.用户脱敏 */
        User safetyUser = getSafetyUser(user);

        /*4.记录用户的登录态 */
        request.getSession().setAttribute(USER_LOGIN_STATE,safetyUser);

        return safetyUser;
    }

    /**
     * 用户脱敏
     *
     * @param originUser 原始用户信息
     * @return 脱敏后的用户信息
     */
    @Override
    public User getSafetyUser(User originUser) {
        if (originUser == null) {
            return null;
        }
        User safetyUser = new User();
        safetyUser.setId(originUser.getId());
        safetyUser.setUserName(originUser.getUserName());
        safetyUser.setUserAccount(originUser.getUserAccount());
        safetyUser.setGender(originUser.getGender());
        safetyUser.setAvatarUrl(originUser.getAvatarUrl());
        safetyUser.setUserStatus(originUser.getUserStatus());
        safetyUser.setCreateTime(originUser.getCreateTime());
        safetyUser.setUpdateTime(originUser.getUpdateTime());
        safetyUser.setUserRole(originUser.getUserRole());
        return safetyUser;
    }

    /**
     * 用户注销
     * @param request 请求
     */
    @Override
    public int userLogout(HttpServletRequest request) {
        // 移除登录态
        request.getSession().removeAttribute(USER_LOGIN_STATE);
        return 1;
    }

    /**
     * 用户信息更新
     * @param user 用户信息
     */
    @Override
    @Transactional(rollbackFor = Exception.class)
    public boolean updateUser(User user) {
        if (user == null || user.getId() == null) {
            throw new BusinessException(ErrorCode.PARAMS_ERROR);
        }

        // 校验敏感字段（如不能改用户名、邮箱等）
        // 只允许改 avatarUrl, userName, gender
        User updateData = new User();
        updateData.setId(user.getId());
        updateData.setAvatarUrl(user.getAvatarUrl());
        updateData.setUserName(user.getUserName());
        updateData.setGender(user.getGender());

        // 使用原生 MyBatis，调用 mapper.update(updateData);
        return this.updateById(updateData);
    }

    /**
     * 获取当前登录用户
     * @param request 请求
     * @return 当前登录用户
     */
    @Override
    public User getLoginUser(HttpServletRequest request) {
        // 从请求中获取用户信息（由JWT拦截器设置）
        Object userObj = request.getAttribute("user");
        if (userObj != null) {
            User user = (User) userObj;
            if (isBan(user)) {
                throw new BusinessException(ErrorCode.ACCOUNT_BANNED, "账号已被封禁，请联系管理员");
            }
            return user;
        }
        
        // 兼容旧的session方式
        Object sessionUserObj = request.getSession().getAttribute(USER_LOGIN_STATE);
        User sessionUser = (User) sessionUserObj;
        if (sessionUser == null) {
            throw new BusinessException(ErrorCode.NOT_LOGIN, "用户未登录");
        }
        if (isBan(sessionUser)) {
            throw new BusinessException(ErrorCode.ACCOUNT_BANNED, "账号已被封禁，请联系管理员");
        }
        return sessionUser;
    }

    /**
     * 是否为管理员
     * @param request 请求
     * @return 是否为管理员
     */
    @Override
    public boolean isAdmin(HttpServletRequest request) {
        // 仅管理员可查询
        Object userObj = request.getSession().getAttribute(USER_LOGIN_STATE);
        User user = (User) userObj;
        return isAdmin(user);
    }

    @Override
    public boolean isAdmin(User user) {
        return user != null && UserRoleEnum.ADMIN.matches(user.getUserRole());
    }

    @Override
    public boolean isBan(User user) {
        return user != null && UserRoleEnum.BAN.matches(user.getUserRole());
    }


    /**
     * 获取脱敏的登录用户信息
     * @param user 用户信息
     * @return 脱敏的登录用户信息
     */
    @Override
    public LoginUserVO getLoginUserVO(User user) {
        if (user == null) {
            return null;
        }
        LoginUserVO loginUserVO = new LoginUserVO();
        BeanUtils.copyProperties(user, loginUserVO);
        // 生成JWT token
        String token = JwtUtil.generateToken(user);
        loginUserVO.setToken(token);
        return loginUserVO;
    }

    /**
     * 获取脱敏的用户信息
     * @param user 用户信息
     * @return 脱敏的用户信息
     */
    @Override
    public UserVO getUserVO(User user) {
        if (user == null) {
            return null;
        }
        UserVO userVO = new UserVO();
        BeanUtils.copyProperties(user, userVO);
        // 处理字段名映射：实体中的 avatarUrl 映射到 VO 中的 userAvatar
        userVO.setUserAvatar(user.getAvatarUrl());
        // 处理 userRole 类型转换
        userVO.setUserRole(user.getUserRole());
        return userVO;
    }


    /**
     * 获取脱敏的用户信息列表
     * @param userList 用户信息列表
     * @return 脱敏的用户信息列表
     */
    @Override
    public List<UserVO> getUserVO(List<User> userList) {
        if (CollectionUtils.isEmpty(userList)) {
            return new ArrayList<>();
        }
        return userList.stream().map(this::getUserVO).collect(Collectors.toList());
    }

    /**
     * 获取查询条件
     * @param userQueryRequest 用户查询条件
     * @return 查询条件
     */
    @Override
    public QueryWrapper<User> getQueryWrapper(UserQueryRequest userQueryRequest) {
        if (userQueryRequest == null) {
            throw new BusinessException(ErrorCode.PARAMS_ERROR, "请求参数为空");
        }
        Long id = userQueryRequest.getId();
        String userName = userQueryRequest.getUserName();
        String userRole = userQueryRequest.getUserRole();
        String sortField = userQueryRequest.getSortField();
        String sortOrder = userQueryRequest.getSortOrder();
        QueryWrapper<User> queryWrapper = new QueryWrapper<>();
        queryWrapper.eq(id != null, "id", id);
        queryWrapper.eq(StringUtils.isNotBlank(userRole), "userRole", userRole);
        queryWrapper.like(StringUtils.isNotBlank(userName), "userName", userName);
        
        // 修复：使用自定义方法验证排序字段，而不是 SqlUtils.validSortField
        if (StringUtils.isNotBlank(sortField)) {
            // 白名单验证排序字段，防止SQL注入
            Set<String> allowedSortFields = Set.of("id", "createTime", "userName", "userAccount");
            if (allowedSortFields.contains(sortField)) {
                boolean isAsc = Common.SORT_ORDER_ASC.equals(sortOrder);
                queryWrapper.orderBy(true, isAsc, sortField);
            }
        }

        return queryWrapper;
    }

    /**
     * 分页获取用户列表（仅管理员）
     * @param userQueryRequest 用户查询条件
     * @return 用户列表
     */
    @Override
    public Page<UserVO> listUserVOByPage(UserQueryRequest userQueryRequest) {
        long current = userQueryRequest.getCurrent();
        long size = userQueryRequest.getPageSize();
        Page<User> userPage = this.page(new Page<>(current, size),
                this.getQueryWrapper(userQueryRequest));
        Page<UserVO> userVOPage = new Page<>(current, size, userPage.getTotal());
        List<UserVO> userVO = this.getUserVO(userPage.getRecords());
        userVOPage.setRecords(userVO);
        return userVOPage;
    }
    
    /**
     * 更新用户密码
     * @param oldPassword 原密码
     * @param newPassword 新密码
     * @param confirmPassword 确认新密码
     * @param request 请求
     * @return 更新结果
     */
    @Override
    @Transactional(rollbackFor = Exception.class)
    public boolean updatePassword(String oldPassword, String newPassword, String confirmPassword, HttpServletRequest request) {
        // 1. 校验参数
        if (StringUtils.isAnyBlank(oldPassword, newPassword, confirmPassword)) {
            throw new BusinessException(ErrorCode.PARAMS_ERROR, "密码不能为空");
        }
        if (newPassword.length() < 5) {
            throw new BusinessException(ErrorCode.PARAMS_ERROR, "新密码长度不能少于5个字符");
        }
        if (!newPassword.equals(confirmPassword)) {
            throw new BusinessException(ErrorCode.PARAMS_ERROR, "两次输入的新密码不一致");
        }
        
        // 2. 获取当前登录用户
        User loginUser = this.getLoginUser(request);
        
        // 3. 验证原密码是否正确
        String encryptOldPassword = DigestUtils.md5DigestAsHex((SALT + oldPassword).getBytes());
        QueryWrapper<User> queryWrapper = new QueryWrapper<>();
        queryWrapper.eq("id", loginUser.getId());
        queryWrapper.eq("userPassword", encryptOldPassword);
        User user = this.getOne(queryWrapper);
        if (user == null) {
            throw new BusinessException(ErrorCode.PARAMS_ERROR, "原密码错误");
        }
        
        // 4. 加密新密码
        String encryptNewPassword = DigestUtils.md5DigestAsHex((SALT + newPassword).getBytes());
        
        // 5. 更新密码
        User updateUser = new User();
        updateUser.setId(loginUser.getId());
        updateUser.setUserPassword(encryptNewPassword);
        
        return this.updateById(updateUser);
    }
}
