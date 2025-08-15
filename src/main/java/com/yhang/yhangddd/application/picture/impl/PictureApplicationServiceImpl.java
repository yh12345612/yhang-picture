package com.yhang.yhangddd.application.picture.impl;


import cn.hutool.core.collection.CollUtil;
import cn.hutool.json.JSONUtil;
import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.yhang.yhangddd.application.picture.PictureApplicationService;
import com.yhang.yhangddd.application.user.service.UserApplicationService;
import com.yhang.yhangddd.domain.picture.entity.Picture;
import com.yhang.yhangddd.domain.picture.service.impl.PictureDomainService;
import com.yhang.yhangddd.domain.picture.valueobject.PictureReviewStatusEnum;
import com.yhang.yhangddd.domain.user.entity.User;
import com.yhang.yhangddd.insfrastruture.api.aliyunai.CreateOutPaintingTaskResponse;
import com.yhang.yhangddd.insfrastruture.common.DeleteRequest;
import com.yhang.yhangddd.insfrastruture.exception.BusinessException;
import com.yhang.yhangddd.insfrastruture.exception.ErrorCode;
import com.yhang.yhangddd.insfrastruture.exception.ThrowUtils;
import com.yhang.yhangddd.interfaces.dto.picture.*;
import com.yhang.yhangddd.interfaces.vo.UserVO;
import com.yhang.yhangddd.interfaces.vo.PictureVO;
import com.yhang.yhangddd.sharding.sharding.auth.config.SpaceUserConfig;
import com.yhang.yhangddd.domain.space.entity.Space;
import com.yhang.yhangddd.domain.space.entity.SpaceUser;
import com.yhang.yhangddd.domain.space.valueobj.SpaceRoleEnum;
import com.yhang.yhangddd.domain.space.valueobj.SpaceTypeEnum;
import com.yhang.yhangddd.application.space.SpaceApplicationService;
import com.yhang.yhangddd.application.space.SpaceUserApplicationService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.BeanUtils;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import javax.annotation.Resource;
import javax.servlet.http.HttpServletRequest;
import java.util.List;
import java.util.*;
import java.util.stream.Collectors;


/**
* @author MI
* @description 针对表【user(用户)】的数据库操作Service实现
* @createDate 2025-08-05 09:16:07
*/
@Service
@Slf4j
public class PictureApplicationServiceImpl
    implements PictureApplicationService {


    @Resource
    private PictureDomainService pictureDomainService;

    @Resource
    private UserApplicationService userApplicationService;
    @Resource
    private SpaceApplicationService spaceApplicationService;
    @Resource
    private SpaceUserConfig spaceUserConfig;

    @Resource
    private SpaceUserApplicationService spaceUserApplicationService;
    @Override
    public void validPicture(Picture picture) {
        ThrowUtils.throwIf(picture==null,ErrorCode.NOT_FOUND_ERROR);
        Picture.validPicture(picture);
    }

    @Override
    public void doPictureReview(PictureReviewRequest pictureReviewRequest, User loginUser) {
        pictureDomainService.doPictureReview(pictureReviewRequest,loginUser);
    }

    @Override
    @Transactional
    public PictureVO uploadPicture(Object inputSource, PictureUploadRequest pictureUploadRequest, User loginUser) {
        return pictureDomainService.uploadPicture(inputSource,pictureUploadRequest,loginUser);
    }
    @Override
    public PictureVO getPictureVO(Picture picture, HttpServletRequest request) {
        // 对象转封装类
        // 对象转封装类
        PictureVO pictureVO = PictureVO.objToVo(picture);
        // 关联查询用户信息
        Long userId = picture.getUserId();
        if (userId != null && userId > 0) {
            User user = userApplicationService.getUserById(userId);
            UserVO userVO = userApplicationService.getUserVO(user);
            pictureVO.setUser(userVO);
        }
        List<String> list=new ArrayList<>();
        list.add("picture:edit");
        list.add("picture:view");
        pictureVO.setPermissionList(list);
        return pictureVO;
    }
    @Override
    public Page<PictureVO> getPictureVOPage(Page<Picture> picturePage, HttpServletRequest request) {
        List<Picture> pictureList = picturePage.getRecords();
        Page<PictureVO> pictureVOPage = new Page<>(picturePage.getCurrent(), picturePage.getSize(), picturePage.getTotal());
        if (CollUtil.isEmpty(pictureList)) {
            return pictureVOPage;
        }
        // 对象列表 => 封装对象列表
        List<PictureVO> pictureVOList = pictureList.stream()
                .map(PictureVO::objToVo)
                .collect(Collectors.toList());
        // 1. 关联查询用户信息
        // 1,2,3,4
        Set<Long> userIdSet = pictureList.stream().map(Picture::getUserId).collect(Collectors.toSet());
        // 1 => user1, 2 => user2
        Map<Long, List<User>> userIdUserListMap = userApplicationService.listByIds(userIdSet).stream()
                .collect(Collectors.groupingBy(User::getId));
        // 2. 填充信息
        pictureVOList.forEach(pictureVO -> {
            Long userId = pictureVO.getUserId();
            User user = null;
            if (userIdUserListMap.containsKey(userId)) {
                user = userIdUserListMap.get(userId).get(0);
            }
            pictureVO.setUser(userApplicationService.getUserVO(user));
        });
        pictureVOPage.setRecords(pictureVOList);
        return pictureVOPage;
    }
    @Override
    public QueryWrapper<Picture> getQueryWrapper(PictureQueryRequest pictureQueryRequest) {
        return pictureDomainService.getQueryWrapper(pictureQueryRequest);
    }
    @Override
    public void fillReviewParam(Picture picture, User loginUser)
    {
        pictureDomainService.fillReviewParam(picture,loginUser);
    }

    @Override
    public Integer uploadPictureByBatch(PictureUploadByBatchRequest pictureUploadByBatchRequest, User loginUser) {
       return pictureDomainService.uploadPictureByBatch(pictureUploadByBatchRequest,loginUser);
    }

    @Override
    public void checkAuthPicture(User loginUser, Picture picture) {
        pictureDomainService.checkAuthPicture(loginUser,picture);
    }

    @Override
    public List<PictureVO> searchPictureByColor(Long spaceId, String picColor, User loginUser) {
        return pictureDomainService.searchPictureByColor(spaceId,picColor,loginUser);
    }

    @Override
    public void editPictureByBatch(PictureEditByBatchRequest pictureEditByBatchRequest, User loginUser) {
        pictureDomainService.editPictureByBatch(pictureEditByBatchRequest,loginUser);
    }

    @Override
    public CreateOutPaintingTaskResponse createPictureOutPaintingTask(CreatePictureOutPaintingTaskRequest createPictureOutPaintingTaskRequest, User loginUser) {
        return pictureDomainService.createPictureOutPaintingTask(createPictureOutPaintingTaskRequest,loginUser);
    }

    @Override
    public Picture getById(Long id) {
        return pictureDomainService.getById(id);
    }

    @Override
    public void deletePicture(DeleteRequest deleteRequest
            , HttpServletRequest request) {
        if (deleteRequest == null || deleteRequest.getId() <= 0) {
            throw new BusinessException(ErrorCode.PARAMS_ERROR);
        }
        User loginUser = userApplicationService.getLoginUser(request);
        pictureDomainService.remove(deleteRequest,loginUser);
    }

    @Override
    public void update(PictureUpdateRequest pictureUpdateRequest,User loginUser) {
        pictureDomainService.update(pictureUpdateRequest,loginUser);
    }

    @Override
    public Page<Picture> page(Page<Picture> objectPage, QueryWrapper<Picture> queryWrapper) {
        return pictureDomainService.page(objectPage,queryWrapper);
    }

    @Override
    public Page<PictureVO> pageVO(PictureQueryRequest pictureQueryRequest,
                                HttpServletRequest request) {
        long current = pictureQueryRequest.getCurrent();
        long size = pictureQueryRequest.getPageSize();
        // 限制爬虫
//        ThrowUtils.throwIf(size > 20, ErrorCode.PARAMS_ERROR);
        //只有审核通过的字段才能给用户使用
        pictureQueryRequest.setReviewStatus(PictureReviewStatusEnum.PASS.getValue());
        Long spaceId = pictureQueryRequest.getSpaceId();
        System.out.println(spaceId);
        if(spaceId==null)
        {
            pictureQueryRequest.setSpaceId(0L);
            pictureQueryRequest.setReviewStatus(PictureReviewStatusEnum.PASS.getValue());
            pictureQueryRequest.setNullSpaceId(true);
        }
        // 查询数据库
        Page<Picture> picturePage = pictureDomainService.page(new Page<>(current, size),
                pictureDomainService.getQueryWrapper(pictureQueryRequest));
        return getPictureVOPage(picturePage,request);
    }

    @Override
    public void editPicture(PictureEditRequest pictureEditRequest, HttpServletRequest request) {
        // 在此处将实体类和 DTO 进行转换
        Picture picture = new Picture();
        BeanUtils.copyProperties(pictureEditRequest, picture);
        // 注意将 list 转为 string
        picture.setTags(JSONUtil.toJsonStr(pictureEditRequest.getTags()));
        // 设置编辑时间
        picture.setEditTime(new Date());
        // 数据校验
        Picture.validPicture(picture);
        User loginUser = userApplicationService.getLoginUser(request);
        // 判断是否存在
        long id = pictureEditRequest.getId();
        Picture oldPicture = pictureDomainService.getById(id);
        ThrowUtils.throwIf(oldPicture == null, ErrorCode.NOT_FOUND_ERROR);

//        pictureApplicationService.checkAuthPicture(loginUser,oldPicture);
        pictureDomainService.fillReviewParam(picture,loginUser);
        // 操作数据库
        boolean result = pictureDomainService.updateById(picture);
        ThrowUtils.throwIf(!result, ErrorCode.OPERATION_ERROR);
    }

    @Override
    public List<Object> getListObjs(QueryWrapper<Picture> queryWrapper) {
        return pictureDomainService.getListObjs(queryWrapper);
    }

    @Override
    public List<Map<String, Object>> getSelectMaps(QueryWrapper<Picture> queryWrapper) {
        return pictureDomainService.getSelectMaps(queryWrapper);
    }

    @Override
    public Picture getOne(QueryWrapper<Picture> queryWrapper) {
        return pictureDomainService.getOne(queryWrapper);
    }

    @Override
    public boolean updateById(Picture picture) {
        return pictureDomainService.updateById(picture);
    }

    @Override
    public PictureVO getPictureVoById(long id, HttpServletRequest request,User loginUser) {
        ThrowUtils.throwIf(id <= 0, ErrorCode.PARAMS_ERROR);
        // 查询数据库
        Picture picture = pictureDomainService.getById(id);
        ThrowUtils.throwIf(picture == null, ErrorCode.NOT_FOUND_ERROR);
        Long spaceId = picture.getSpaceId();
        Space space=null;
        if(spaceId!=0)
        {
            space= spaceApplicationService.getById(spaceId);
            ThrowUtils.throwIf(space == null, ErrorCode.NOT_FOUND_ERROR);
        }
        List<String> permissionList = getPermissionList(space, loginUser);
        PictureVO pictureVO = getPictureVO(picture, request);
        pictureVO.setPermissionList(permissionList);
        return pictureVO;
        // 获取封装类
    }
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
                QueryWrapper<SpaceUser> spaceQueryWrapper=new QueryWrapper<>();
                spaceQueryWrapper.eq("spaceId",space.getId()).eq("userId",loginUser.getId());
                SpaceUser spaceUser=spaceUserApplicationService.getOne(spaceQueryWrapper);
                if (spaceUser == null) {
                    return new ArrayList<>();
                } else {
                    return spaceUserConfig.getPermissionsByRole(spaceUser.getSpaceRole());
                }
        }
        return new ArrayList<>();
    }
}




