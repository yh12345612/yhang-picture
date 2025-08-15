package com.yhang.yhangddd.insfrastruture.aop;

import cn.hutool.core.bean.BeanUtil;
import cn.hutool.core.util.ObjUtil;
import cn.hutool.core.util.ObjectUtil;
import cn.hutool.core.util.ReflectUtil;
import cn.hutool.extra.servlet.ServletUtil;
import cn.hutool.http.ContentType;
import cn.hutool.http.Header;
import cn.hutool.json.JSONUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.yhang.yhangddd.application.picture.PictureApplicationService;
import com.yhang.yhangddd.domain.user.constant.UserConstant;
import com.yhang.yhangddd.insfrastruture.annotation.SpacePermission;
import com.yhang.yhangddd.insfrastruture.exception.BusinessException;
import com.yhang.yhangddd.insfrastruture.exception.ErrorCode;
import com.yhang.yhangddd.sharding.sharding.auth.config.SpaceUserConfig;
import com.yhang.yhangddd.sharding.sharding.auth.model.SpaceUserAuthContext;
import com.yhang.yhangddd.sharding.sharding.auth.model.SpaceUserPermissionConstant;
import com.yhang.yhangddd.domain.picture.entity.Picture;
import com.yhang.yhangddd.domain.space.entity.Space;
import com.yhang.yhangddd.domain.space.entity.SpaceUser;
import com.yhang.yhangddd.domain.user.entity.User;
import com.yhang.yhangddd.domain.space.valueobj.SpaceRoleEnum;
import com.yhang.yhangddd.domain.space.valueobj.SpaceTypeEnum;
import com.yhang.yhangddd.application.space.SpaceApplicationService;
import com.yhang.yhangddd.application.space.SpaceUserApplicationService;
import com.yhang.yhangddd.application.user.service.UserApplicationService;
import org.aspectj.lang.ProceedingJoinPoint;
import org.aspectj.lang.annotation.Around;
import org.aspectj.lang.annotation.Aspect;
import org.springframework.stereotype.Component;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;

import javax.annotation.Resource;
import javax.servlet.http.HttpServletRequest;
import java.util.*;

@Aspect
@Component
public class SpaceInterceptor {
    @Resource
    private UserApplicationService userApplicationService;
    @Resource
    private PictureApplicationService pictureApplicationService;
    @Resource
    private SpaceApplicationService spaceApplicationService;
    @Resource
    private SpaceUserApplicationService spaceUserApplicationService;

    @Resource
    private SpaceUserConfig spaceUserConfig;
    @Around("@annotation(spacePermission)")
    public Object doInterceptor(ProceedingJoinPoint joinPoint, SpacePermission spacePermission) throws Throwable {
        String mustRole = spacePermission.mustRole();
        ServletRequestAttributes requestAttributes = (ServletRequestAttributes)RequestContextHolder.currentRequestAttributes();
        HttpServletRequest request = requestAttributes.getRequest();
        User loginUser = (User)request.getSession().getAttribute(UserConstant.USER_LOGIN_STATE);
        SpaceRoleEnum userRoleEnum = SpaceRoleEnum.getEnumByValue(mustRole);
        //没有权限就能执行
        if(userRoleEnum==null)
        {
            return joinPoint.proceed();
        }
        //必须有权限才能使用
        List<String> permissionList = getPermissionList(loginUser);
        if(permissionList==null)
        {
            throw new BusinessException(ErrorCode.NO_AUTH_ERROR);
        }
        if(permissionList.contains(userRoleEnum.getValue()))
            // 通过权限校验，放行
            return joinPoint.proceed();
        else
            throw new BusinessException(ErrorCode.NO_AUTH_ERROR);
    }

    private static SpaceUserAuthContext getAuthContext(HttpServletRequest request) {
        String contentType = request.getHeader(Header.CONTENT_TYPE.getValue());
        SpaceUserAuthContext spaceUserAuthContext=null;
        if(ContentType.JSON.getValue().equals(contentType))
        {
            String body= ServletUtil.getBody(request);
            spaceUserAuthContext=JSONUtil.toBean(body,SpaceUserAuthContext.class);
        }else {
            Map<String, String> headerMap = ServletUtil.getHeaderMap(request);
            spaceUserAuthContext=BeanUtil.toBean(headerMap,SpaceUserAuthContext.class);
        }
        String requestURI = request.getRequestURI();
        Long id=spaceUserAuthContext.getId();
        if(ObjUtil.isEmpty(id))
        {
            return spaceUserAuthContext;
        }
        if(requestURI.contains("picture"))
        {
            spaceUserAuthContext.setPictureId(id);
        } else if (requestURI.contains("space")) {
            spaceUserAuthContext.setSpaceId(id);
        } else if (requestURI.contains("spaceUser")) {
            spaceUserAuthContext.setSpaceUserId(id);
        }
        return spaceUserAuthContext;
    }

    private boolean isAllFieldsNull(Object object) {
        if (object == null) {
            return true; // 对象本身为空
        }
        // 获取所有字段并判断是否所有字段都为空
        return Arrays.stream(ReflectUtil.getFields(object.getClass()))
                // 获取字段值
                .map(field -> ReflectUtil.getFieldValue(object, field))
                // 检查是否所有字段都为空
                .allMatch(ObjectUtil::isEmpty);
    }
    public List<String> getPermissionList(User loginUser) {
        // 管理员权限，表示权限校验通过
        List<String> ADMIN_PERMISSIONS = spaceUserConfig.getPermissionsByRole(SpaceRoleEnum.ADMIN.getValue());
        ServletRequestAttributes requestAttributes = (ServletRequestAttributes)RequestContextHolder.currentRequestAttributes();
        HttpServletRequest request = requestAttributes.getRequest();
        // 获取上下文对象
        SpaceUserAuthContext authContext = getAuthContext(request);
        // 如果所有字段都为空，表示查询公共图库，可以通过
        if (isAllFieldsNull(authContext)) {
            return ADMIN_PERMISSIONS;
        }
        if (loginUser == null) {
            if(authContext.getSpaceId()!=null&&authContext.getSpaceId()==0L)
            {
                List<String> list=new ArrayList<>();
                list.add(SpaceUserPermissionConstant.PICTURE_VIEW);
                return list;
            }
            throw new BusinessException(ErrorCode.NO_AUTH_ERROR, "用户未登录");
        }
        Long userId = loginUser.getId();
        // 优先从上下文中获取 SpaceUser 对象
        SpaceUser spaceUser = authContext.getSpaceUser();
        if (spaceUser != null) {
            return spaceUserConfig.getPermissionsByRole(spaceUser.getSpaceRole());
        }
        // 如果有 spaceUserId，必然是团队空间，通过数据库查询 SpaceUser 对象
        Long spaceUserId = authContext.getSpaceUserId();
        if (spaceUserId != null) {
            spaceUser = spaceUserApplicationService.getById(spaceUserId);
            if (spaceUser == null) {
                throw new BusinessException(ErrorCode.NOT_FOUND_ERROR, "未找到空间用户信息");
            }
            // 取出当前登录用户对应的 spaceUser
            QueryWrapper<SpaceUser> queryWrapper=new QueryWrapper<>();
            queryWrapper.eq("spaceId", spaceUser.getSpaceId()).eq("userId",userId);
            SpaceUser loginSpaceUser = spaceUserApplicationService.getOne(queryWrapper);
            if (loginSpaceUser == null) {
                return new ArrayList<>();
            }
            // 这里会导致管理员在私有空间没有权限，可以再查一次库处理
            return spaceUserConfig.getPermissionsByRole(loginSpaceUser.getSpaceRole());
        }
        // 如果没有 spaceUserId，尝试通过 spaceId 或 pictureId 获取 Space 对象并处理
        Long spaceId = authContext.getSpaceId();
        if (spaceId == null) {
            // 如果没有 spaceId，通过 pictureId 获取 Picture 对象和 Space 对象
            Long pictureId = authContext.getPictureId();
            // 图片 id 也没有，则默认通过权限校验
            if (pictureId == null) {
                return ADMIN_PERMISSIONS;
            }
            QueryWrapper<Picture> queryWrapper=new QueryWrapper<>();
            queryWrapper.eq("id",pictureId).select("id","spaceId","userId");
            Picture picture=pictureApplicationService.getOne(queryWrapper);

            if (picture == null) {
                throw new BusinessException(ErrorCode.NOT_FOUND_ERROR, "未找到图片信息");
            }
            spaceId = picture.getSpaceId();
            // 公共图库，仅本人或管理员可操作
            if (spaceId == null) {
                if (picture.getUserId().equals(userId) || userApplicationService.isAdmin(loginUser)) {
                    return ADMIN_PERMISSIONS;
                } else {
                    // 不是自己的图片，仅可查看
                    return Collections.singletonList(SpaceUserPermissionConstant.PICTURE_VIEW);
                }
            }
        }
        // 获取 Space 对象
        Space space = spaceApplicationService.getById(spaceId);
        if (space == null) {
            throw new BusinessException(ErrorCode.NOT_FOUND_ERROR, "未找到空间信息");
        }
        // 根据 Space 类型判断权限
        if (space.getSpaceType() == SpaceTypeEnum.PRIVATE.getValue()) {
            // 私有空间，仅本人或管理员有权限
            if (space.getUserId().equals(userId) || userApplicationService.isAdmin(loginUser)) {
                return ADMIN_PERMISSIONS;
            } else {
                return new ArrayList<>();
            }
        } else {
            // 团队空间，查询 SpaceUser 并获取角色和权限
            QueryWrapper<SpaceUser> queryWrapper=new QueryWrapper<>();
            queryWrapper.eq("spaceId", spaceId).eq("userId",userId);
            spaceUser=spaceUserApplicationService.getOne(queryWrapper);
            if (spaceUser == null) {
                return new ArrayList<>();
            }
            return spaceUserConfig.getPermissionsByRole(spaceUser.getSpaceRole());
        }
    }

}
