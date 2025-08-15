package com.yhang.yhangddd.application.space;


import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.IService;
import com.yhang.yhangddd.domain.space.entity.SpaceUser;
import com.yhang.yhangddd.insfrastruture.common.DeleteRequest;
import com.yhang.yhangddd.interfaces.dto.space.SpaceAddRequest;
import com.yhang.yhangddd.interfaces.dto.space.SpaceEditRequest;
import com.yhang.yhangddd.interfaces.dto.space.SpaceQueryRequest;
import com.yhang.yhangddd.domain.space.entity.Space;
import com.yhang.yhangddd.domain.user.entity.User;
import com.yhang.yhangddd.interfaces.dto.space.SpaceUpdateRequest;
import com.yhang.yhangddd.interfaces.vo.SpaceVO;
import org.springframework.web.bind.annotation.RequestBody;

import javax.servlet.http.HttpServletRequest;
import java.util.Arrays;
import java.util.List;
import java.util.Set;

public interface SpaceApplicationService{
    QueryWrapper<Space> getQueryWrapper(SpaceQueryRequest SpaceQueryRequest);

    List<String> getPermissionList(Space space, User loginUser);

    SpaceVO getSpaceVO(Space Space, HttpServletRequest request);
    Page<SpaceVO> getSpaceVOPage(Page<Space> SpacePage, HttpServletRequest request);


    long addSpace(SpaceAddRequest spaceAddRequest, User loginUser);

    Space getById(Long id);

    void updateSpace(SpaceUpdateRequest spaceUpdateRequest,
                     HttpServletRequest request);
    void deleteSpace(@RequestBody DeleteRequest deleteRequest
            , HttpServletRequest request);
    SpaceVO getSpaceVOById(long id, HttpServletRequest request);
    void editSpace(SpaceEditRequest spaceEditRequest, HttpServletRequest request);
    Page<Space> page(Page<Space> objectPage, QueryWrapper<Space> queryWrapper);

    List<Space> list(QueryWrapper<Space> queryWrapper);

    List<Space> listByIds(Set<Long> spaceIdSet);

    Set<Long> getSpaceIds();
}
