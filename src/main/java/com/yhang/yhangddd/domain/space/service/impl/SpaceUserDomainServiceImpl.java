package com.yhang.yhangddd.domain.space.service.impl;

import cn.hutool.core.collection.CollUtil;
import cn.hutool.core.util.ObjUtil;
import cn.hutool.core.util.ObjectUtil;
import com.baomidou.mybatisplus.core.conditions.Wrapper;
import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.yhang.yhangddd.application.space.SpaceApplicationService;
import com.yhang.yhangddd.application.space.SpaceUserApplicationService;
import com.yhang.yhangddd.application.user.service.UserApplicationService;
import com.yhang.yhangddd.domain.space.entity.Space;
import com.yhang.yhangddd.domain.space.entity.SpaceUser;
import com.yhang.yhangddd.domain.space.repository.SpaceUserResitory;
import com.yhang.yhangddd.domain.space.service.SpaceDomainService;
import com.yhang.yhangddd.domain.space.service.SpaceUserDomainService;
import com.yhang.yhangddd.domain.space.valueobj.SpaceRoleEnum;
import com.yhang.yhangddd.domain.user.entity.User;
import com.yhang.yhangddd.insfrastruture.exception.BusinessException;
import com.yhang.yhangddd.insfrastruture.exception.ErrorCode;
import com.yhang.yhangddd.insfrastruture.exception.ThrowUtils;
import com.yhang.yhangddd.insfrastruture.mapper.SpaceUserMapper;
import com.yhang.yhangddd.interfaces.dto.spaceuser.SpaceUserAddRequest;
import com.yhang.yhangddd.interfaces.dto.spaceuser.SpaceUserQueryRequest;
import com.yhang.yhangddd.interfaces.vo.SpaceUserVO;
import com.yhang.yhangddd.interfaces.vo.SpaceVO;
import com.yhang.yhangddd.interfaces.vo.UserVO;
import org.springframework.beans.BeanUtils;
import org.springframework.context.annotation.Lazy;
import org.springframework.stereotype.Service;

import javax.annotation.Resource;
import javax.servlet.http.HttpServletRequest;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

/**
* @author MI
* @description 针对表【space_user(空间用户关联)】的数据库操作Service实现
* @createDate 2025-08-07 21:02:33
*/
@Service
public class SpaceUserDomainServiceImpl
    implements SpaceUserDomainService {
    @Resource
    private SpaceUserResitory spaceUserResitory;

    @Override
    public QueryWrapper<SpaceUser> getQueryWrapper(SpaceUserQueryRequest spaceUserQueryRequest) {
        QueryWrapper<SpaceUser> queryWrapper = new QueryWrapper<>();
        if (spaceUserQueryRequest == null) {
            return queryWrapper;
        }
        // 从对象中取值
        Long id = spaceUserQueryRequest.getId();
        Long spaceId = spaceUserQueryRequest.getSpaceId();
        Long userId = spaceUserQueryRequest.getUserId();
        String spaceRole = spaceUserQueryRequest.getSpaceRole();
        queryWrapper.eq(ObjUtil.isNotEmpty(id), "id", id);
        queryWrapper.eq(ObjUtil.isNotEmpty(spaceId), "spaceId", spaceId);
        queryWrapper.eq(ObjUtil.isNotEmpty(userId), "userId", userId);
        queryWrapper.eq(ObjUtil.isNotEmpty(spaceRole), "spaceRole", spaceRole);
        return queryWrapper;
    }

    @Override
    public boolean save(SpaceUser spaceUser) {
        return spaceUserResitory.save(spaceUser);
    }

    @Override
    public SpaceUser getById(long id) {
        return spaceUserResitory.getById(id);
    }

    @Override
    public boolean removeId(long id) {
        return spaceUserResitory.removeById(id);
    }

    @Override
    public SpaceUser getOne(Wrapper<SpaceUser> queryWrapper) {
        return spaceUserResitory.getOne(queryWrapper);
    }

    @Override
    public List<SpaceUser> list(Wrapper<SpaceUser> queryWrapper) {
        return spaceUserResitory.list(queryWrapper);
    }

    @Override
    public boolean updateById(SpaceUser spaceUser) {
        return spaceUserResitory.updateById(spaceUser);
    }

}




