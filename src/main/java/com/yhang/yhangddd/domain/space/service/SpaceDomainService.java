package com.yhang.yhangddd.domain.space.service;


import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.yhang.yhangddd.domain.space.entity.Space;
import com.yhang.yhangddd.domain.space.entity.SpaceUser;
import com.yhang.yhangddd.domain.user.entity.User;
import com.yhang.yhangddd.interfaces.dto.space.SpaceAddRequest;
import com.yhang.yhangddd.interfaces.dto.space.SpaceQueryRequest;

import java.util.List;
import java.util.Set;

public interface SpaceDomainService{
    QueryWrapper<Space> getQueryWrapper(SpaceQueryRequest SpaceQueryRequest);

    long addSpace(SpaceAddRequest spaceAddRequest, User loginUser);

    Space getById(Long id);

    boolean removeById(Long id);

    boolean updateById(Space space);
    boolean updateQuery(Long spaceId,Long picSize,Long bool);

    List<Space> list(QueryWrapper<Space> queryWrapper);

    List<Space> listByIds(Set<Long> spaceIdSet);

    Set<Long> getSpaceIds();

    Page<Space> page(Page<Space> objectPage, QueryWrapper<Space> queryWrapper);
}
