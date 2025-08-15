package com.yhang.yhangddd.application.space;

import com.baomidou.mybatisplus.core.conditions.Wrapper;
import com.baomidou.mybatisplus.extension.service.IService;
import com.yhang.yhangddd.interfaces.dto.spaceuser.SpaceUserAddRequest;
import com.yhang.yhangddd.interfaces.dto.spaceuser.SpaceUserQueryRequest;
import com.yhang.yhangddd.domain.space.entity.SpaceUser;
import com.yhang.yhangddd.interfaces.vo.SpaceUserVO;

import javax.servlet.http.HttpServletRequest;
import java.util.List;

/**
* @author MI
* @description 针对表【space_user(空间用户关联)】的数据库操作Service
* @createDate 2025-08-07 21:02:33
*/
public interface SpaceUserApplicationService{

    long addSpaceUser(SpaceUserAddRequest spaceUserAddRequest);

    Wrapper<SpaceUser> getQueryWrapper(SpaceUserQueryRequest spaceUserQueryRequest);

    SpaceUserVO getSpaceUserVO(SpaceUser spaceUser, HttpServletRequest request);

    void validSpaceUser(SpaceUser spaceUser, boolean b);
    List<SpaceUserVO> getSpaceUserVOList(List<SpaceUser> spaceUserList);

    boolean save(SpaceUser spaceUser);

    SpaceUser getById(long id);

    boolean removeById(long id);

    SpaceUser getOne(Wrapper<SpaceUser> queryWrapper);

    List<SpaceUser> list(Wrapper<SpaceUser> queryWrapper);

    boolean updateById(SpaceUser spaceUser);
}
