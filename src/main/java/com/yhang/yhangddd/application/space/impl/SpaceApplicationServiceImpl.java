package com.yhang.yhangddd.application.space.impl;

import cn.hutool.core.collection.CollUtil;
import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.yhang.yhangddd.application.space.SpaceUserApplicationService;
import com.yhang.yhangddd.domain.space.entity.SpaceUser;
import com.yhang.yhangddd.domain.space.service.SpaceDomainService;
import com.yhang.yhangddd.domain.space.valueobj.SpaceRoleEnum;
import com.yhang.yhangddd.domain.space.valueobj.SpaceTypeEnum;
import com.yhang.yhangddd.insfrastruture.common.DeleteRequest;
import com.yhang.yhangddd.insfrastruture.exception.BusinessException;
import com.yhang.yhangddd.insfrastruture.exception.ErrorCode;
import com.yhang.yhangddd.insfrastruture.exception.ThrowUtils;
import com.yhang.yhangddd.interfaces.dto.space.SpaceEditRequest;
import com.yhang.yhangddd.interfaces.dto.space.SpaceUpdateRequest;
import com.yhang.yhangddd.interfaces.dto.space.SpaceAddRequest;
import com.yhang.yhangddd.interfaces.dto.space.SpaceQueryRequest;
import com.yhang.yhangddd.domain.space.entity.Space;
import com.yhang.yhangddd.domain.user.entity.User;
import com.yhang.yhangddd.interfaces.vo.SpaceVO;
import com.yhang.yhangddd.interfaces.vo.UserVO;
import com.yhang.yhangddd.application.space.SpaceApplicationService;
import com.yhang.yhangddd.application.user.service.UserApplicationService;
import com.yhang.yhangddd.sharding.sharding.auth.config.SpaceUserConfig;
import org.springframework.beans.BeanUtils;
import org.springframework.stereotype.Service;

import javax.annotation.Resource;
import javax.servlet.http.HttpServletRequest;
import java.util.*;
import java.util.stream.Collectors;
@Service
public class SpaceApplicationServiceImpl implements SpaceApplicationService {
    @Resource
    private UserApplicationService userApplicationService;
    @Resource
    private SpaceDomainService spaceDomainService;
    @Resource
    private SpaceUserConfig spaceUserConfig;
    @Resource
    private SpaceUserApplicationService spaceUserApplicationService;
    @Override
    public QueryWrapper<Space> getQueryWrapper(SpaceQueryRequest spaceQueryRequest) {
        return spaceDomainService.getQueryWrapper(spaceQueryRequest);
    }
    @Override
    public List<String> getPermissionList(Space space, User loginUser) {
        if (loginUser == null) {
            return new ArrayList<>();
        }
        // 管理员权限
        List<String> ADMIN_PERMISSIONS = spaceUserConfig.getPermissionsByRole(SpaceRoleEnum.ADMIN.getValue());
        // 公共图库
        if (space == null) {
            if (userApplicationService.isAdmin(loginUser)) {
                return ADMIN_PERMISSIONS;
            }
            return new ArrayList<>();
        }
        SpaceTypeEnum spaceTypeEnum = SpaceTypeEnum.getEnumByValue(space.getSpaceType());
        if (spaceTypeEnum == null) {
            return new ArrayList<>();
        }
        // 根据空间获取对应的权限
        switch (spaceTypeEnum) {
            case PRIVATE:
                // 私有空间，仅本人或管理员有所有权限
                if (space.getUserId().equals(loginUser.getId()) || userApplicationService.isAdmin(loginUser)) {
                    return ADMIN_PERMISSIONS;
                } else {
                    return new ArrayList<>();
                }
            case TEAM:
                // 团队空间，查询 SpaceUser 并获取角色和权限
                QueryWrapper<SpaceUser> queryWrapper=new QueryWrapper<>();
                queryWrapper.eq("spaceId",space.getId()).eq("userId",loginUser.getId());
                SpaceUser spaceUser = spaceUserApplicationService.getOne(queryWrapper);

                if (spaceUser == null) {
                    return new ArrayList<>();
                } else {
                    return spaceUserConfig.getPermissionsByRole(spaceUser.getSpaceRole());
                }
        }
        return new ArrayList<>();
    }
    @Override
    public SpaceVO getSpaceVO(Space space, HttpServletRequest request) {
        // 对象转封装类
        SpaceVO spaceVO = SpaceVO.objToVo(space);
        // 关联查询用户信息
        Long userId = space.getUserId();
        if (userId != null && userId > 0) {
            User user = userApplicationService.getUserById(userId);
            UserVO userVO = userApplicationService.getUserVO(user);
            spaceVO.setUser(userVO);
        }
        return spaceVO;
    }

    @Override
    public Page<SpaceVO> getSpaceVOPage(Page<Space> spacePage, HttpServletRequest request) {
        List<Space> spaceList = spacePage.getRecords();
        Page<SpaceVO> spaceVOPage = new Page<>(spacePage.getCurrent(), spacePage.getSize(),spacePage.getTotal());
        if (CollUtil.isEmpty(spaceList)) {
            return spaceVOPage;
        }
        // 对象列表 => 封装对象列表
        List<SpaceVO> spaceVOList = spaceList.stream()
                .map(SpaceVO::objToVo)
                .collect(Collectors.toList());
        // 1. 关联查询用户信息
        // 1,2,3,4
        Set<Long> userIdSet = spaceList.stream().map(Space::getUserId).collect(Collectors.toSet());
        // 1 => user1, 2 => user2
        Map<Long, List<User>> userIdUserListMap = userApplicationService.listByIds(userIdSet).stream()
                .collect(Collectors.groupingBy(User::getId));
        // 2. 填充信息
        spaceVOList.forEach(pictureVO -> {
            Long userId = pictureVO.getUserId();
            User user = null;
            if (userIdUserListMap.containsKey(userId)) {
                user = userIdUserListMap.get(userId).get(0);
            }
            pictureVO.setUser(userApplicationService.getUserVO(user));
        });
        spaceVOPage.setRecords(spaceVOList);
        return spaceVOPage;
    }

    @Override
    public long addSpace(SpaceAddRequest spaceAddRequest, User loginUser) {
        return spaceDomainService.addSpace(spaceAddRequest,loginUser);

    }

    @Override
    public Space getById(Long id) {
        return spaceDomainService.getById(id);
    }

    @Override
    public void deleteSpace(DeleteRequest deleteRequest
            , HttpServletRequest request) {
        User loginUser = userApplicationService.getLoginUser(request);
        Long id = deleteRequest.getId();
        // 判断是否存在
        Space oldSpace = spaceDomainService.getById(id);
        ThrowUtils.throwIf(oldSpace == null, ErrorCode.NOT_FOUND_ERROR);
        // 仅本人或者管理员可删除
        if (!oldSpace.getUserId().equals(loginUser.getId()) && !userApplicationService.isAdmin(loginUser)) {
            throw new BusinessException(ErrorCode.NO_AUTH_ERROR);
        }
        // 操作数据库
        boolean result = spaceDomainService.removeById(id);
        ThrowUtils.throwIf(!result, ErrorCode.OPERATION_ERROR);
    }

    @Override
    public SpaceVO getSpaceVOById(long id, HttpServletRequest request) {
        return null;
    }

    @Override
    public void editSpace(SpaceEditRequest spaceEditRequest, HttpServletRequest request) {
        // 在此处将实体类和 DTO 进行转换
        Space space = new Space();
        BeanUtils.copyProperties(spaceEditRequest, space);
        // 自动填充数据
        Space.fillSpaceByLevel(space);
        // 设置编辑时间
        space.setEditTime(new Date());
        // 数据校验
        Space.validSpace(space, false);
        User loginUser = userApplicationService.getLoginUser(request);
        // 判断是否存在
        long id = spaceEditRequest.getId();
        Space oldSpace = spaceDomainService.getById(id);
        ThrowUtils.throwIf(oldSpace == null, ErrorCode.NOT_FOUND_ERROR);
        // 仅本人或管理员可编辑
        if (!oldSpace.getUserId().equals(loginUser.getId()) && !userApplicationService.isAdmin(loginUser)) {
            throw new BusinessException(ErrorCode.NO_AUTH_ERROR);
        }
        // 操作数据库
        boolean result = spaceDomainService.updateById(space);
        ThrowUtils.throwIf(!result, ErrorCode.OPERATION_ERROR);
    }

    @Override
    public void updateSpace(SpaceUpdateRequest spaceUpdateRequest,
                              HttpServletRequest request) {
        // 将实体类和 DTO 进行转换
        Space space = new Space();
        BeanUtils.copyProperties(spaceUpdateRequest, space);
        // 自动填充数据
        Space.fillSpaceByLevel(space);
        // 数据校验
        Space.validSpace(space, false);
        // 判断是否存在
        long id = spaceUpdateRequest.getId();
        Space oldSpace = spaceDomainService.getById(id);
        ThrowUtils.throwIf(oldSpace == null, ErrorCode.NOT_FOUND_ERROR);
        // 操作数据库
        boolean result = spaceDomainService.updateById(space);
        ThrowUtils.throwIf(!result, ErrorCode.OPERATION_ERROR);
    }

    @Override
    public Page<Space> page(Page<Space> objectPage, QueryWrapper<Space> queryWrapper) {
        return spaceDomainService.page(objectPage,queryWrapper);
    }

    @Override
    public List<Space> list(QueryWrapper<Space> queryWrapper) {
        return spaceDomainService.list(queryWrapper);
    }

    @Override
    public List<Space> listByIds(Set<Long> spaceIdSet) {
        return spaceDomainService.listByIds(spaceIdSet);
    }

    @Override
    public Set<Long> getSpaceIds() {
        return spaceDomainService.getSpaceIds();
    }

}
