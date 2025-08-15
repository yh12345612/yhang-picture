package com.yhang.yhangddd.insfrastruture.aop;

import com.yhang.yhangddd.insfrastruture.annotation.AuthCheck;
import com.yhang.yhangddd.insfrastruture.exception.BusinessException;
import com.yhang.yhangddd.insfrastruture.exception.ErrorCode;
import com.yhang.yhangddd.domain.user.entity.User;
import com.yhang.yhangddd.domain.user.valueobject.UserRoleEnum;
import com.yhang.yhangddd.application.user.service.UserApplicationService;
import org.aspectj.lang.ProceedingJoinPoint;
import org.aspectj.lang.annotation.Around;
import org.aspectj.lang.annotation.Aspect;
import org.springframework.stereotype.Component;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;

import javax.annotation.Resource;
import javax.servlet.http.HttpServletRequest;

@Aspect
@Component
public class AuthInterceptor {
    @Resource
    private UserApplicationService userApplicationService;
    @Around("@annotation(authCheck)")
    public Object doInterceptor(ProceedingJoinPoint joinPoint, AuthCheck authCheck) throws Throwable {
        String mustRole = authCheck.mustRole();
        ServletRequestAttributes requestAttributes = (ServletRequestAttributes)RequestContextHolder.currentRequestAttributes();
        HttpServletRequest request = requestAttributes.getRequest();
        User loginUser = userApplicationService.getLoginUser(request);
        UserRoleEnum userRoleEnum = UserRoleEnum.getUserRoleEnum(mustRole);
        //没有权限就能执行
        if(userRoleEnum==null)
        {
            return joinPoint.proceed();
        }
        //必须有权限才能使用
        UserRoleEnum loginUserRoleEnum = UserRoleEnum.getUserRoleEnum(loginUser.getUserRole());
        if(loginUserRoleEnum==null)
        {
            throw new BusinessException(ErrorCode.NO_AUTH_ERROR);
        }
        // 要求必须有管理员权限，但用户没有管理员权限，拒绝
        if (UserRoleEnum.ADMIN.equals(userRoleEnum) && !UserRoleEnum.ADMIN.equals(loginUserRoleEnum)) {
            throw new BusinessException(ErrorCode.NO_AUTH_ERROR);
        }
        // 通过权限校验，放行
        return joinPoint.proceed();
    }
}
