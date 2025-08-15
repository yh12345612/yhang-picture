package com.yhang.yhangddd.application.user.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.yhang.yhangddd.application.user.service.UserApplicationService;
import com.yhang.yhangddd.domain.user.service.UserDomainService;
import com.yhang.yhangddd.insfrastruture.exception.ErrorCode;
import com.yhang.yhangddd.insfrastruture.exception.ThrowUtils;
import com.yhang.yhangddd.interfaces.dto.user.UserQueryRequest;
import com.yhang.yhangddd.domain.user.entity.User;
import com.yhang.yhangddd.interfaces.vo.LoginUserVO;
import com.yhang.yhangddd.interfaces.vo.UserVO;

import org.springframework.stereotype.Service;

import javax.annotation.Resource;
import javax.servlet.http.HttpServletRequest;
import java.util.List;
import java.util.Set;


/**
* @author MI
* @description 针对表【user(用户)】的数据库操作Service实现
* @createDate 2025-08-05 09:16:07
*/
@Service
public class UserApplicationServiceImpl implements UserApplicationService {
    @Resource
    private UserDomainService userDomainService;
    @Override
    public long userRegister(String userAccount, String userPassword, String checkPassword) {
        User.validUserRegistry(userAccount,userPassword,checkPassword);
        return userDomainService.userRegister(userAccount,userPassword,checkPassword);

    }

    @Override
    public LoginUserVO userLogin(String userAccount, String userPassword, HttpServletRequest request) {
        User.validUserLogin(userAccount,userPassword);
        return userDomainService.userLogin(userAccount,userPassword,request);
    }

    @Override
    public LoginUserVO getLoginUserVO(User user) {
        return userDomainService.getLoginUserVO(user);
    }

    @Override
    public User getLoginUser(HttpServletRequest request) {
        return userDomainService.getLoginUser(request);
    }
    @Override
    public boolean userLogout(HttpServletRequest request) {
        return userDomainService.userLogout(request);
    }


    /**
     * 获得脱敏后的用户信息
     *
     * @param user
     * @return
     */
    @Override
    public UserVO getUserVO(User user) {
        return userDomainService.getUserVO(user);
    }

    /**
     * 获取脱敏后的用户列表
     *
     * @param userList
     * @return
     */
    @Override
    public List<UserVO> getUserVOList(List<User> userList) {
        return userDomainService.getUserVOList(userList);
    }
    @Override
    public QueryWrapper<User> getQueryWrapper(UserQueryRequest userQueryRequest) {
        return userDomainService.getQueryWrapper(userQueryRequest);
    }

    @Override
    public boolean isAdmin(User user) {
        return User.isAdmin(user);
    }

    /**
     * 创建用户
     */
    @Override
    public Long addUser(User user) {

        Long  userId=userDomainService.addUser(user);
        return userId;
    }

    /**
     * 根据 id 获取用户（仅管理员）
     */
    @Override
    public User getUserById(long id) {
        User user = userDomainService.getById(id);
        ThrowUtils.throwIf(user == null, ErrorCode.NOT_FOUND_ERROR);
        return user;
    }
    /**
     * 删除用户
     */
    @Override
    public Boolean deleteUser(Long userId) {
        boolean b = userDomainService.removeById(userId);
        return b;
    }

    /**
     * 更新用户
     */
    @Override
    public Boolean updateUser(User user) {
        boolean result = userDomainService.updateById(user);
        ThrowUtils.throwIf(!result, ErrorCode.OPERATION_ERROR);
        return true;
    }

    /**
     * 分页获取用户封装列表（仅管理员）
     *
     * @param userQueryRequest 查询请求参数
     */
    @Override
    public Page<UserVO> listUserVOByPage(UserQueryRequest userQueryRequest) {
        long current = userQueryRequest.getCurrent();
        long pageSize = userQueryRequest.getPageSize();
        Page<User> userPage = userDomainService.page(new Page<>(current, pageSize),
                userDomainService.getQueryWrapper(userQueryRequest));
        Page<UserVO> userVOPage = new Page<>(current, pageSize, userPage.getTotal());
        List<UserVO> userVOList = userDomainService.getUserVOList(userPage.getRecords());
        userVOPage.setRecords(userVOList);
        return userVOPage;
    }

    @Override
    public List<User> listByIds(Set<Long> userIdSet) {
        return userDomainService.getListByIds(userIdSet);
    }
}




