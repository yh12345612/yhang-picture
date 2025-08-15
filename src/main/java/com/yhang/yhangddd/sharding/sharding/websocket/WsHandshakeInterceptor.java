package com.yhang.yhangddd.sharding.sharding.websocket;

import cn.hutool.core.util.StrUtil;

import com.yhang.yhangddd.application.picture.PictureApplicationService;
import com.yhang.yhangddd.domain.picture.entity.Picture;
import com.yhang.yhangddd.domain.space.entity.Space;
import com.yhang.yhangddd.domain.user.entity.User;
import com.yhang.yhangddd.application.space.SpaceApplicationService;
import com.yhang.yhangddd.application.user.service.UserApplicationService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.server.ServerHttpRequest;
import org.springframework.http.server.ServerHttpResponse;
import org.springframework.http.server.ServletServerHttpRequest;
import org.springframework.stereotype.Component;
import org.springframework.web.socket.WebSocketHandler;
import org.springframework.web.socket.server.HandshakeInterceptor;

import javax.annotation.Resource;
import javax.servlet.http.HttpServletRequest;
import java.util.Map;
@Slf4j
@Component
public class WsHandshakeInterceptor implements HandshakeInterceptor {
    @Resource
    private UserApplicationService userApplicationService;
    @Resource
    private PictureApplicationService pictureApplicationService;
    @Resource
    private SpaceApplicationService spaceApplicationService;
    @Override
    public boolean beforeHandshake(ServerHttpRequest request, ServerHttpResponse response, WebSocketHandler wsHandler, Map<String, Object> attributes) throws Exception {
        ServletServerHttpRequest servletRequest = (ServletServerHttpRequest) request;
        HttpServletRequest servletRequest1 = servletRequest.getServletRequest();
        String pictureId = servletRequest1.getParameter("pictureId");
        if(StrUtil.isEmpty(pictureId))
        {
            log.error("图片不存在");
            return false;
        }
        User loginUser = userApplicationService.getLoginUser(servletRequest1);
        if(loginUser==null)
        {
            log.error("用户不存在");
            return false;
        }
        Picture picture = pictureApplicationService.getById(Long.valueOf(pictureId));
        if(picture==null)
        {
            log.error("图片不存在");
            return false;
        }
        Long spaceId = picture.getSpaceId();
        if(spaceId==null)
        {
            log.error("空间不存在");
            return false;
        }

        if(spaceId==0)
        {
            return userApplicationService.isAdmin(loginUser);
        }
        Space space = spaceApplicationService.getById(spaceId);
        if(space==null)
        {
            log.error("空间不存在");
            return false;
        }
        attributes.put("user",loginUser);
        attributes.put("pictureId",Long.valueOf(pictureId));
        attributes.put("userId",loginUser.getId());
        return true;
    }

    @Override
    public void afterHandshake(ServerHttpRequest request, ServerHttpResponse response, WebSocketHandler wsHandler, Exception exception) {

    }
}
