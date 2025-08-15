package com.yhang.yhangddd.application.user.service;

import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.IService;
import com.yhang.yhangddd.insfrastruture.common.BaseResponse;
import com.yhang.yhangddd.interfaces.dto.user.UserQueryRequest;
import com.yhang.yhangddd.domain.user.entity.User;
import com.yhang.yhangddd.interfaces.vo.LoginUserVO;
import com.yhang.yhangddd.interfaces.vo.UserVO;

import javax.servlet.http.HttpServletRequest;
import java.util.Arrays;
import java.util.List;
import java.util.Set;

/**
* @author MI
* @description 针对表【user(用户)】的数据库操作Service
* @createDate 2025-08-05 09:16:07
*/
public interface UserApplicationService{
    long userRegister(String userAccount,String password,String checkPassword);
    LoginUserVO userLogin(String userAccount, String userPassword, HttpServletRequest request);
    LoginUserVO getLoginUserVO(User user);
    User getLoginUser(HttpServletRequest request);
    boolean userLogout(HttpServletRequest request);
    UserVO getUserVO(User user);
    List<UserVO> getUserVOList(List<User> userList);
    QueryWrapper<User> getQueryWrapper(UserQueryRequest userQueryRequest);
    boolean isAdmin(User user);

    Long addUser(User user);

    User getUserById(long id);

    Boolean deleteUser(Long userId);

    Boolean updateUser(User user);

    Page<UserVO> listUserVOByPage(UserQueryRequest userQueryRequest);

    List<User> listByIds(Set<Long> userIdSet);
}
