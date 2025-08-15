package com.yhang.yhangddd.domain.space.service.impl;

import cn.hutool.core.util.ObjUtil;
import cn.hutool.core.util.StrUtil;
import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.yhang.yhangddd.application.user.service.UserApplicationService;
import com.yhang.yhangddd.domain.space.entity.Space;
import com.yhang.yhangddd.domain.space.repository.SpaceRepository;
import com.yhang.yhangddd.domain.space.service.SpaceDomainService;
import com.yhang.yhangddd.domain.space.valueobj.SpaceLevelEnum;
import com.yhang.yhangddd.domain.space.valueobj.SpaceRoleEnum;
import com.yhang.yhangddd.domain.space.valueobj.SpaceTypeEnum;
import com.yhang.yhangddd.domain.user.entity.User;
import com.yhang.yhangddd.insfrastruture.exception.BusinessException;
import com.yhang.yhangddd.insfrastruture.exception.ErrorCode;
import com.yhang.yhangddd.insfrastruture.exception.ThrowUtils;
import com.yhang.yhangddd.interfaces.dto.space.SpaceAddRequest;
import com.yhang.yhangddd.interfaces.dto.space.SpaceQueryRequest;
import com.yhang.yhangddd.sharding.sharding.DynamicShardingManager;
import com.yhang.yhangddd.domain.space.entity.SpaceUser;
import com.yhang.yhangddd.application.space.SpaceUserApplicationService;
import org.springframework.beans.BeanUtils;
import org.springframework.context.annotation.Lazy;
import org.springframework.stereotype.Service;
import org.springframework.transaction.support.TransactionTemplate;

import javax.annotation.Resource;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

@Service
public class SpaceDomainServiceImpl implements SpaceDomainService {
    @Resource
    private UserApplicationService userApplicationService;
    @Resource
    private TransactionTemplate transactionTemplate;
    @Resource

    private SpaceUserApplicationService spaceUserApplicationService;
    @Resource
    private SpaceRepository repository;
    @Resource
    @Lazy
    private DynamicShardingManager dynamicShardingManager;
    @Override
    public QueryWrapper<Space> getQueryWrapper(SpaceQueryRequest spaceQueryRequest) {
        QueryWrapper<Space> queryWrapper = new QueryWrapper<>();
        if (spaceQueryRequest == null) {
            return queryWrapper;
        }
        // 从对象中取值
        Long id = spaceQueryRequest.getId();
        Long userId = spaceQueryRequest.getUserId();
        String spaceName = spaceQueryRequest.getSpaceName();
        Integer spaceLevel = spaceQueryRequest.getSpaceLevel();
        String sortField = spaceQueryRequest.getSortField();
        String sortOrder = spaceQueryRequest.getSortOrder();
        // 拼接查询条件
        queryWrapper.eq(ObjUtil.isNotEmpty(id), "id", id);
        queryWrapper.eq(ObjUtil.isNotEmpty(userId), "userId", userId);
        queryWrapper.like(StrUtil.isNotBlank(spaceName), "spaceName", spaceName);
        queryWrapper.eq(ObjUtil.isNotEmpty(spaceLevel), "spaceLevel", spaceLevel);
        Integer spaceType = spaceQueryRequest.getSpaceType();
        queryWrapper.eq(ObjUtil.isNotEmpty(spaceType), "spaceType", spaceType);

        // 排序
        queryWrapper.orderBy(StrUtil.isNotEmpty(sortField), sortOrder.equals("ascend"), sortField);
        return queryWrapper;
    }



    @Override
    public long addSpace(SpaceAddRequest spaceAddRequest, User loginUser) {
        // 1. 填充参数默认值
        // 转换实体类和 DTO
        Space space = new Space();
        BeanUtils.copyProperties(spaceAddRequest, space);
        if (StrUtil.isBlank(space.getSpaceName())) {
            space.setSpaceName("默认空间");
        }
        if (space.getSpaceLevel() == null) {
            space.setSpaceLevel(SpaceLevelEnum.COMMON.getValue());
        }
        if(space.getSpaceType()==null)
        {
            space.setSpaceType(SpaceTypeEnum.PRIVATE.getValue());
        }
        Space.fillSpaceByLevel(space);
        // 2. 校验参数
        Space.validSpace(space,true);
        Long userId = loginUser.getId();
        space.setUserId(userId);
        if(SpaceLevelEnum.COMMON.getValue()!=space.getSpaceLevel()&&!userApplicationService.isAdmin(loginUser))
        {
            throw new BusinessException(ErrorCode.NO_AUTH_ERROR, "无权限创建指定级别的空间");
        }
        String lock = String.valueOf(userId).intern();
        synchronized (lock)
        {
            Long execute = transactionTemplate.execute(status -> {
                boolean exists = repository.lambdaQuery().eq(Space::getUserId, userId).
                        eq(Space::getSpaceType,spaceAddRequest.getSpaceType()).
                        exists();
                ThrowUtils.throwIf(exists, ErrorCode.OPERATION_ERROR, "一个用户只能有一个私有空间或团队空间");
                boolean save = repository.save(space);
                ThrowUtils.throwIf(!save, ErrorCode.OPERATION_ERROR, "数据库保存失败");
                if(SpaceTypeEnum.TEAM.getValue()==space.getSpaceType())
                {
                    SpaceUser spaceUser=new SpaceUser();
                    spaceUser.setSpaceId(space.getId());
                    spaceUser.setUserId(loginUser.getId());
                    spaceUser.setSpaceRole(SpaceRoleEnum.ADMIN.getValue());
                    boolean save1 = spaceUserApplicationService.save(spaceUser);
                    ThrowUtils.throwIf(!save1, ErrorCode.OPERATION_ERROR, "数据库保存失败");
                }
                // 创建分表
                dynamicShardingManager.createSpacePictureTable(space);
                return space.getId();
            });
            return execute;
        }

    }

    @Override
    public Space getById(Long id) {
        return repository.getById(id);
    }

    @Override
    public boolean removeById(Long id) {
        return repository.removeById(id);
    }

    @Override
    public boolean updateById(Space space) {
        return repository.updateById(space);
    }

    @Override
    public boolean updateQuery(Long spaceId,Long picSize,Long bool) {
        boolean b=false;
        if(bool==1L||bool==-1L)
        {
            b=repository.lambdaUpdate().eq(Space::getId, spaceId).
                    setSql("totalSize=totalSize+" +picSize)
                    .setSql("totalCount=totalCount+"+bool).update();
        }
        else {
            b=repository.lambdaUpdate().eq(Space::getId, spaceId).
                    setSql(String.format("totalSize=totalSize+%s-%s",picSize,bool)).update();
        }
        return b;
    }

    @Override
    public List<Space> list(QueryWrapper<Space> queryWrapper) {
        return repository.list(queryWrapper);
    }

    @Override
    public List<Space> listByIds(Set<Long> spaceIdSet) {
        return repository.listByIds(spaceIdSet);
    }

    @Override
    public Set<Long> getSpaceIds() {
        return repository.lambdaQuery()
                .eq(Space::getSpaceType, SpaceTypeEnum.TEAM.getValue())
                .list()
                .stream()
                .map(Space::getId)
                .collect(Collectors.toSet());
    }

    @Override
    public Page<Space> page(Page<Space> objectPage, QueryWrapper<Space> queryWrapper) {
        return repository.page(objectPage,queryWrapper);
    }

}
