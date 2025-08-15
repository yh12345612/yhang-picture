package com.yhang.yhangddd.sharding.sharding.websocket.distrupt;

import cn.hutool.json.JSONUtil;
import com.lmax.disruptor.WorkHandler;
import com.yhang.yhangddd.sharding.sharding.websocket.model.PictureEditRequestMessage;
import com.yhang.yhangddd.sharding.sharding.websocket.model.PictureEditResponseMessage;
import com.yhang.yhangddd.sharding.sharding.websocket.PictureEditHandler;
import com.yhang.yhangddd.domain.user.entity.User;
import com.yhang.yhangddd.domain.picture.valueobject.PictureEditMessageTypeEnum;
import com.yhang.yhangddd.application.user.service.UserApplicationService;
import org.springframework.stereotype.Component;
import org.springframework.web.socket.TextMessage;
import org.springframework.web.socket.WebSocketSession;
import javax.annotation.Resource;
@Component
public class PictureEditEventWorkHandler implements WorkHandler<PictureEditEvent> {
    @Resource

    private PictureEditHandler pictureEditHandler;
    @Resource
    private UserApplicationService userApplicationService;
    @Override
    public void onEvent(PictureEditEvent pictureEditEvent) throws Exception {
        Long pictureId = pictureEditEvent.getPictureId();
        User user = pictureEditEvent.getUser();
        WebSocketSession session = pictureEditEvent.getSession();
        PictureEditRequestMessage pictureEditRequestMessage = pictureEditEvent.getPictureEditRequestMessage();
        String type = pictureEditRequestMessage.getType();
        PictureEditMessageTypeEnum pictureEditMessageTypeEnum = PictureEditMessageTypeEnum.getEnumByValue(type);
        // 调用对应的消息处理方法
        switch (pictureEditMessageTypeEnum) {
            case ENTER_EDIT:
                pictureEditHandler.handleEnterEditMessage(pictureEditRequestMessage, session, user, pictureId);
                break;
            case EDIT_ACTION:
                pictureEditHandler.handleEditActionMessage(pictureEditRequestMessage, session, user, pictureId);
                break;
            case EXIT_EDIT:
                pictureEditHandler.handleExitEditMessage(pictureEditRequestMessage, session, user, pictureId);
                break;
            default:
                PictureEditResponseMessage pictureEditResponseMessage = new PictureEditResponseMessage();
                pictureEditResponseMessage.setType(PictureEditMessageTypeEnum.ERROR.getValue());
                pictureEditResponseMessage.setMessage("消息类型错误");
                pictureEditResponseMessage.setUser(userApplicationService.getUserVO(user));
                session.sendMessage(new TextMessage(JSONUtil.toJsonStr(pictureEditResponseMessage)));
        }
    }
}
