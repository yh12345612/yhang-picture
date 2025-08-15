package com.yhang.yhangddd.application.picture;

import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.yhang.yhangddd.domain.picture.entity.Picture;
import com.yhang.yhangddd.domain.user.entity.User;
import com.yhang.yhangddd.insfrastruture.api.aliyunai.CreateOutPaintingTaskResponse;
import com.yhang.yhangddd.insfrastruture.common.DeleteRequest;
import com.yhang.yhangddd.interfaces.dto.picture.*;
import com.yhang.yhangddd.interfaces.vo.PictureVO;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.RequestBody;

import javax.servlet.http.HttpServletRequest;
import java.util.List;
import java.util.Map;

public interface PictureApplicationService {

    void validPicture(Picture picture);
    void doPictureReview(PictureReviewRequest pictureReviewRequest, User loginUser);

    @Transactional
    PictureVO uploadPicture(Object inputSource, PictureUploadRequest pictureUploadRequest, User loginUser);

    PictureVO getPictureVO(Picture picture, HttpServletRequest request);

    Page<PictureVO> getPictureVOPage(Page<Picture> picturePage, HttpServletRequest request);

    QueryWrapper<Picture> getQueryWrapper(PictureQueryRequest pictureQueryRequest);

    void fillReviewParam(Picture picture, User loginUser);

    Integer uploadPictureByBatch(PictureUploadByBatchRequest pictureUploadByBatchRequest, User loginUser);

    void checkAuthPicture(User loginUser, Picture picture);

    List<PictureVO> searchPictureByColor(Long spaceId, String picColor, User loginUser);

    void editPictureByBatch(PictureEditByBatchRequest pictureEditByBatchRequest, User loginUser);

    CreateOutPaintingTaskResponse createPictureOutPaintingTask(CreatePictureOutPaintingTaskRequest createPictureOutPaintingTaskRequest, User loginUser);

    Picture getById(Long id);

    void deletePicture(DeleteRequest deleteRequest
            , HttpServletRequest request);

    void update(PictureUpdateRequest pictureUpdateRequest, User loginUser);

    Page<Picture> page(Page<Picture> objectPage, QueryWrapper<Picture> queryWrapper);

    boolean updateById(Picture picture);

    PictureVO getPictureVoById(long id, HttpServletRequest request, User loginUser);

    Page<PictureVO> pageVO(PictureQueryRequest pictureQueryRequest,
                           HttpServletRequest request);

    void editPicture(PictureEditRequest pictureEditRequest, HttpServletRequest request);

    List<Object> getListObjs(QueryWrapper<Picture> queryWrapper);

    List<Map<String, Object>> getSelectMaps(QueryWrapper<Picture> queryWrapper);

    Picture getOne(QueryWrapper<Picture> queryWrapper);
}
