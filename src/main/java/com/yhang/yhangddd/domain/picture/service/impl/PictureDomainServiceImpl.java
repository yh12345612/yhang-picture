package com.yhang.yhangddd.domain.picture.service.impl;


import cn.hutool.core.bean.BeanUtil;
import cn.hutool.core.collection.CollUtil;
import cn.hutool.core.util.ObjUtil;
import cn.hutool.core.util.StrUtil;
import cn.hutool.json.JSONUtil;
import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.UpdateWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.yhang.yhangddd.domain.picture.repository.PictureRepository;
import com.yhang.yhangddd.domain.space.service.SpaceDomainService;
import com.yhang.yhangddd.insfrastruture.api.aliyunai.AliYunAiApi;
import com.yhang.yhangddd.insfrastruture.api.aliyunai.CreateOutPaintingTaskRequest;
import com.yhang.yhangddd.insfrastruture.api.aliyunai.CreateOutPaintingTaskResponse;
import com.yhang.yhangddd.insfrastruture.common.DeleteRequest;
import com.yhang.yhangddd.insfrastruture.exception.BusinessException;
import com.yhang.yhangddd.insfrastruture.exception.ErrorCode;
import com.yhang.yhangddd.insfrastruture.exception.ThrowUtils;
import com.yhang.yhangddd.interfaces.dto.picture.*;
import com.yhang.yhangddd.insfrastruture.manager.ColorManager;
import com.yhang.yhangddd.insfrastruture.manager.upload.FilePictureLoad;
import com.yhang.yhangddd.insfrastruture.manager.upload.PictureUploadTemplate;
import com.yhang.yhangddd.insfrastruture.manager.upload.URLPictureLoad;
import com.yhang.yhangddd.interfaces.dto.file.UploadPictureResult;
import com.yhang.yhangddd.domain.picture.entity.Picture;
import com.yhang.yhangddd.domain.space.entity.Space;
import com.yhang.yhangddd.domain.user.entity.User;
import com.yhang.yhangddd.domain.picture.valueobject.PictureReviewStatusEnum;
import com.yhang.yhangddd.interfaces.vo.PictureVO;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.BeanUtils;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.jsoup.Jsoup;
import org.jsoup.nodes.Document;
import org.jsoup.nodes.Element;
import org.jsoup.select.Elements;

import javax.annotation.Resource;
import java.awt.*;
import java.io.IOException;
import java.util.*;
import java.util.List;
import java.util.stream.Collectors;


/**
* @author MI
* @description 针对表【user(用户)】的数据库操作Service实现
* @createDate 2025-08-05 09:16:07
*/
@Service
@Slf4j
public class PictureDomainServiceImpl
    implements PictureDomainService {
    String UPLOAD_DIR="D:\\BaiduNetdiskDownload\\云图库\\image\\";
    @Resource
    private SpaceDomainService spaceDomainService;
    @Resource
    private FilePictureLoad filePictureLoad;

    @Resource
    private URLPictureLoad urlPictureLoad;

    @Resource
    private AliYunAiApi aliYunAiApi;

    @Resource
    private PictureRepository repository;
    @Override
    public void doPictureReview(PictureReviewRequest pictureReviewRequest, User loginUser) {
        //校验参数
        ThrowUtils.throwIf(pictureReviewRequest==null,ErrorCode.PARAMS_ERROR);
        Long id=pictureReviewRequest.getId();
        Integer status = pictureReviewRequest.getReviewStatus();
        PictureReviewStatusEnum reviewEnumStatus = PictureReviewStatusEnum.getEnumByValue(status);

        if(id==null||reviewEnumStatus==null||PictureReviewStatusEnum.REVIEWING.equals(reviewEnumStatus))
        {
            throw new BusinessException(ErrorCode.PARAMS_ERROR);
        }
        //判断图片存在
        Picture oldPicture = repository.getById(id);
        ThrowUtils.throwIf(oldPicture==null,ErrorCode.PARAMS_ERROR);
        ThrowUtils.throwIf(oldPicture.getReviewStatus().equals(status),ErrorCode.PARAMS_ERROR,"重复审核");
        Picture picture=new Picture();
        BeanUtil.copyProperties(pictureReviewRequest,picture);
        picture.setReviewTime(new Date());
        picture.setReviewStatus(status);
        repository.updateById(picture);
        //判断校验是否通过
    }

    @Override
    @Transactional
    public PictureVO uploadPicture(Object inputSource, PictureUploadRequest pictureUploadRequest, User loginUser) {
        ThrowUtils.throwIf(loginUser==null,ErrorCode.NO_AUTH_ERROR,"用户未登录");
        ThrowUtils.throwIf(inputSource==null,ErrorCode.PARAMS_ERROR,"输入信息为空");

        Long spaceId = pictureUploadRequest.getSpaceId();
        if(spaceId!=null)
        {
            Space space = spaceDomainService.getById(spaceId);
            ThrowUtils.throwIf(space==null,ErrorCode.NOT_FOUND_ERROR,"空间数据不存在");
            if(space.getTotalCount()>=space.getMaxCount())throw new BusinessException(ErrorCode.NO_AUTH_ERROR);
            if(space.getTotalSize()>=space.getMaxSize())throw new BusinessException(ErrorCode.NO_AUTH_ERROR);
        }

        Long picId = null;
        if (pictureUploadRequest != null) {
            picId = pictureUploadRequest.getId();
        }
        Picture oldPicture =null;
        if(picId!=null)
        {
            oldPicture = repository.getById(picId);
            ThrowUtils.throwIf(oldPicture==null,ErrorCode.NOT_FOUND_ERROR,"图片不存在");
//            if (!oldPicture.getUserId().equals(loginUser.getId())&&loginUser.getUserRole().equals("admin"))
//            {
//                throw new BusinessException(ErrorCode.NO_AUTH_ERROR);
//            }
            if(spaceId==null)
            {
                if(oldPicture.getSpaceId()!=null)
                    spaceId=oldPicture.getSpaceId();
            }
            else {
                if(!spaceId.equals(oldPicture.getSpaceId()))
                {
                    throw new BusinessException(ErrorCode.NO_AUTH_ERROR);
                }
            }
        }
        String uploadPathPrefix =null;
        if(spaceId==null)
        uploadPathPrefix = String.format("%spublic\\%s\\",UPLOAD_DIR, loginUser.getId());
        else uploadPathPrefix = String.format("%sspace\\%s\\",UPLOAD_DIR, spaceId);
        PictureUploadTemplate pictureUploadTemplate=filePictureLoad;
        if(inputSource instanceof String) pictureUploadTemplate=urlPictureLoad;
        UploadPictureResult uploadPictureResult = pictureUploadTemplate.uploadPicture(inputSource, uploadPathPrefix);
        // 构造要入库的图片信息
        Picture picture = new Picture();
        picture.setUrl(uploadPictureResult.getUrl());
        picture.setThumbnailUrl(uploadPictureResult.getThumbnailUrl());
        picture.setName(uploadPictureResult.getPicName());
        picture.setPicSize(uploadPictureResult.getPicSize());
        picture.setPicWidth(uploadPictureResult.getPicWidth());
        picture.setPicHeight(uploadPictureResult.getPicHeight());
        picture.setPicScale(uploadPictureResult.getPicScale());
        picture.setPicFormat(uploadPictureResult.getPicFormat());
        picture.setUserId(loginUser.getId());
        // 补充空间 id，默认为 0
        if (spaceId == null) {
            picture.setSpaceId(0L);
        }
        else
            picture.setSpaceId(spaceId);
        picture.setPicColor(uploadPictureResult.getPicColor());

        fillReviewParam(picture,loginUser);
        String imageSuffix = picture.getUrl().split("image")[1];
        picture.setUrl("http:\\\\localhost:8123\\api\\images"+imageSuffix);
        String imageThumbSuffix = picture.getThumbnailUrl().split("image")[1];
        picture.setThumbnailUrl("http:\\\\localhost:8123\\api\\images"+imageThumbSuffix);
        if (picId != null) {
            // 如果是更新，需要补充 id 和编辑时间
            picture.setId(picId);
            picture.setSpaceId(null);
            picture.setEditTime(new Date());
        }
        boolean result = repository.saveOrUpdate(picture);
        ThrowUtils.throwIf(!result, ErrorCode.OPERATION_ERROR, "图片上传失败，数据库操作失败");
        boolean update=false;
        if(picture.getSpaceId()==null||picture.getSpaceId()==0L)
            return PictureVO.objToVo(picture);
        if(picId!=null)
        {
            update = spaceDomainService.updateQuery(spaceId, picture.getPicSize(), oldPicture.getPicSize());
            ThrowUtils.throwIf(!update, ErrorCode.OPERATION_ERROR, "额度更新失败");
        }
        else{
            update = spaceDomainService.updateQuery(spaceId,picture.getPicSize(),1L);
            ThrowUtils.throwIf(!update, ErrorCode.OPERATION_ERROR, "额度更新失败");
        }

        return PictureVO.objToVo(picture);
    }

    @Override
    public QueryWrapper<Picture> getQueryWrapper(PictureQueryRequest pictureQueryRequest) {
        QueryWrapper<Picture> queryWrapper = new QueryWrapper<>();
        if (pictureQueryRequest == null) {
            return queryWrapper;
        }
        // 从对象中取值
        Long id = pictureQueryRequest.getId();
        String name = pictureQueryRequest.getName();
        String introduction = pictureQueryRequest.getIntroduction();
        String category = pictureQueryRequest.getCategory();
        List<String> tags = pictureQueryRequest.getTags();
        Long picSize = pictureQueryRequest.getPicSize();
        Integer picWidth = pictureQueryRequest.getPicWidth();
        Integer picHeight = pictureQueryRequest.getPicHeight();
        Double picScale = pictureQueryRequest.getPicScale();
        String picFormat = pictureQueryRequest.getPicFormat();
        String searchText = pictureQueryRequest.getSearchText();
        Long userId = pictureQueryRequest.getUserId();
        Integer reviewStatus = pictureQueryRequest.getReviewStatus();
        String reviewMessage = pictureQueryRequest.getReviewMessage();
        Long reviewerId = pictureQueryRequest.getReviewerId();
        Long spaceId = pictureQueryRequest.getSpaceId();
        String sortField = pictureQueryRequest.getSortField();
        String sortOrder = pictureQueryRequest.getSortOrder();
        // 从多字段中搜索
        if (StrUtil.isNotBlank(searchText)) {
            // 需要拼接查询条件
            // and (name like "%xxx%" or introduction like "%xxx%")
            queryWrapper.and(
                    qw -> qw.like("name", searchText)
                            .or()
                            .like("introduction", searchText)
            );
        }
        queryWrapper.eq(ObjUtil.isNotEmpty(id), "id", id);
        queryWrapper.eq(ObjUtil.isNotEmpty(userId), "userId", userId);
        queryWrapper.eq(ObjUtil.isNotEmpty(spaceId), "spaceId", spaceId);
        queryWrapper.like(StrUtil.isNotBlank(name), "name", name);
        queryWrapper.like(StrUtil.isNotBlank(introduction), "introduction", introduction);
        queryWrapper.like(StrUtil.isNotBlank(picFormat), "picFormat", picFormat);
        queryWrapper.like(StrUtil.isNotBlank(reviewMessage), "reviewMessage", reviewMessage);
        queryWrapper.eq(StrUtil.isNotBlank(category), "category", category);
        queryWrapper.eq(ObjUtil.isNotEmpty(picWidth), "picWidth", picWidth);
        queryWrapper.eq(ObjUtil.isNotEmpty(picHeight), "picHeight", picHeight);
        queryWrapper.eq(ObjUtil.isNotEmpty(picSize), "picSize", picSize);
        queryWrapper.eq(ObjUtil.isNotEmpty(picScale), "picScale", picScale);
        queryWrapper.eq(ObjUtil.isNotEmpty(reviewStatus), "reviewStatus", reviewStatus);
        queryWrapper.eq(ObjUtil.isNotEmpty(reviewerId), "reviewerId", reviewerId);
        Date startEditTime = pictureQueryRequest.getStartEditTime();
        Date endEditTime = pictureQueryRequest.getEndEditTime();
        queryWrapper.ge(ObjUtil.isNotEmpty(startEditTime), "editTime", startEditTime);
        queryWrapper.lt(ObjUtil.isNotEmpty(endEditTime), "editTime", endEditTime);

        // JSON 数组查询
        if (CollUtil.isNotEmpty(tags)) {
            /* and (tag like "%\"Java\"%" and like "%\"Python\"%") */
            for (String tag : tags) {
                queryWrapper.like("tags", "\"" + tag + "\"");
            }
        }
        // 排序
        queryWrapper.orderBy(StrUtil.isNotEmpty(sortField), sortOrder.equals("ascend"), sortField);
        return queryWrapper;
    }
    @Override
    public void fillReviewParam(Picture picture, User loginUser)
    {
        if(loginUser.getUserRole().equals("admin"))
        {
            picture.setReviewStatus(PictureReviewStatusEnum.PASS.getValue());
            picture.setReviewerId(loginUser.getId());
            picture.setReviewTime(new Date());
            picture.setReviewMessage("管理员自动过审");
        }
        else {
            picture.setReviewStatus(PictureReviewStatusEnum.REVIEWING.getValue());
        }
    }

    @Override
    public Integer uploadPictureByBatch(PictureUploadByBatchRequest pictureUploadByBatchRequest, User loginUser) {
        // 校验参数
        String searchText = pictureUploadByBatchRequest.getSearchText();
        Integer count = pictureUploadByBatchRequest.getCount();
        ThrowUtils.throwIf(count > 30, ErrorCode.PARAMS_ERROR, "最多 30 条");
        // 名称前缀默认等于搜索关键词
        String namePrefix = pictureUploadByBatchRequest.getNamePrefix();
        if (StrUtil.isBlank(namePrefix)) {
            namePrefix = searchText;
        }
        // 抓取内容
        String fetchUrl = String.format("https://cn.bing.com/images/async?q=%s&mmasync=1", searchText);
        Document document;
        try {
            document = Jsoup.connect(fetchUrl).get();
        } catch (IOException e) {
            log.error("获取页面失败", e);
            throw new BusinessException(ErrorCode.OPERATION_ERROR, "获取页面失败");
        }
        // 解析内容
        Element div = document.getElementsByClass("dgControl").first();
        if (ObjUtil.isEmpty(div)) {
            throw new BusinessException(ErrorCode.OPERATION_ERROR, "获取元素失败");
        }
        Elements imgElementList = div.select("img.mimg");
        // 遍历元素，依次处理上传图片
        int uploadCount = 0;
        for (Element imgElement : imgElementList) {
            String fileUrl = imgElement.attr("src");
            if (StrUtil.isBlank(fileUrl)) {
                log.info("当前链接为空，已跳过：{}", fileUrl);
                continue;
            }
            // 处理图片的地址，防止转义或者和对象存储冲突的问题
            // codefather.cn?yupi=dog，应该只保留 codefather.cn
            int questionMarkIndex = fileUrl.indexOf("?");
            if (questionMarkIndex > -1) {
                fileUrl = fileUrl.substring(0, questionMarkIndex);
            }
            // 上传图片
            PictureUploadRequest pictureUploadRequest = new PictureUploadRequest();
            pictureUploadRequest.setFileUrl(fileUrl);
            pictureUploadRequest.setPicName(namePrefix + (uploadCount + 1));
            try {
                PictureVO pictureVO = this.uploadPicture(fileUrl, pictureUploadRequest, loginUser);
                log.info("图片上传成功，id = {}", pictureVO.getId());
                uploadCount++;
            } catch (Exception e) {
                log.error("图片上传失败", e);
                continue;
            }
            if (uploadCount >= count) {
                break;
            }
        }
        return uploadCount;
    }

    @Override
    public void checkAuthPicture(User loginUser, Picture picture) {
        if(picture.getSpaceId()==null)
        {
            if(!loginUser.getId().equals(picture.getUserId())&&!User.isAdmin(loginUser))
            {
                throw new BusinessException(ErrorCode.NO_AUTH_ERROR);
            }
        }
        else {
            if(!loginUser.getId().equals(picture.getUserId()))
            {
                throw new BusinessException(ErrorCode.NO_AUTH_ERROR);
            }
        }
    }

    @Override
    public List<PictureVO> searchPictureByColor(Long spaceId, String picColor, User loginUser) {
        ThrowUtils.throwIf(spaceId==null||StrUtil.isBlank(picColor),ErrorCode.FORBIDDEN_ERROR);
        ThrowUtils.throwIf(loginUser==null,ErrorCode.NOT_LOGIN_ERROR);
        Space space= spaceDomainService.getById(spaceId);
        ThrowUtils.throwIf(space==null,ErrorCode.NOT_FOUND_ERROR);
        if (!space.getUserId().equals(loginUser.getId()))
        {
            throw new BusinessException(ErrorCode.NO_AUTH_ERROR);
        }
        List<Picture> pictureList = repository.lambdaQuery().eq(Picture::getSpaceId, spaceId).isNotNull(Picture::getPicColor).list();
        if(CollUtil.isEmpty(pictureList))
        {
            throw new BusinessException(ErrorCode.NOT_FOUND_ERROR);
        }
        Color color = Color.decode(picColor);
        List<Picture> pictureList1 = pictureList.stream().sorted(Comparator.comparingDouble(picture -> {
            String picColor1 = picture.getPicColor();
            if (StrUtil.isBlank(picColor1)) {
                return Double.MAX_VALUE;
            }
            String[] colorStr1 = picColor1.split(",");
            Color color1 = new Color(Integer.parseInt(colorStr1[0]), Integer.parseInt(colorStr1[1]), Integer.parseInt(colorStr1[2]));
            return -ColorManager.calculateSimilarity(color, color1);
        })).limit(12).collect(Collectors.toList());
        return pictureList1.stream().map(PictureVO::objToVo).collect(Collectors.toList());
    }

    @Override
    public void editPictureByBatch(PictureEditByBatchRequest pictureEditByBatchRequest, User loginUser) {
        List<Long> pictureIdList = pictureEditByBatchRequest.getPictureIdList();
        ThrowUtils.throwIf(CollUtil.isEmpty(pictureIdList),ErrorCode.PARAMS_ERROR);
        Long spaceId = pictureEditByBatchRequest.getSpaceId();
        ThrowUtils.throwIf(spaceId==null,ErrorCode.PARAMS_ERROR);
        String category = pictureEditByBatchRequest.getCategory();
        List<String> tags = pictureEditByBatchRequest.getTags();
        Space space = spaceDomainService.getById(spaceId);
        ThrowUtils.throwIf(space==null,ErrorCode.PARAMS_ERROR);
        if(!loginUser.getId().equals(space.getUserId())) throw new BusinessException(ErrorCode.PARAMS_ERROR);
        List<Picture> pictureList = repository.lambdaQuery().select(Picture::getId,Picture::getSpaceId).eq(Picture::getSpaceId, spaceId).in(Picture::getId, pictureIdList).list();
        if(pictureList.isEmpty())
        {
            throw new BusinessException(ErrorCode.NOT_FOUND_ERROR);
        }
        pictureList.forEach(picture -> {
            if(StrUtil.isNotBlank(category))
            {
                picture.setCategory(category);
            }
            if(CollUtil.isNotEmpty(tags))
            {
                picture.setTags(JSONUtil.toJsonStr(tags));
            }
        });
        // 批量重命名
        String nameRule = pictureEditByBatchRequest.getNameRule();
        fillPictureWithNameRule(pictureList, nameRule);

        boolean b = repository.updateBatchById(pictureList);
        ThrowUtils.throwIf(!b,ErrorCode.OPERATION_ERROR);
    }

    @Override
    public CreateOutPaintingTaskResponse createPictureOutPaintingTask(CreatePictureOutPaintingTaskRequest createPictureOutPaintingTaskRequest, User loginUser) {
        Long pictureId = createPictureOutPaintingTaskRequest.getPictureId();
        ThrowUtils.throwIf(pictureId==null,ErrorCode.NOT_FOUND_ERROR);
        Picture picture = repository.getById(pictureId);
        ThrowUtils.throwIf(picture==null,ErrorCode.NOT_FOUND_ERROR);
        CreateOutPaintingTaskRequest createOutPaintingTaskRequest=new CreateOutPaintingTaskRequest();
        CreateOutPaintingTaskRequest.Input input=new CreateOutPaintingTaskRequest.Input();
        input.setImageUrl(picture.getNetUrl());
        System.out.println(input.getImageUrl());
        createOutPaintingTaskRequest.setInput(input);
        createOutPaintingTaskRequest.setParameters(createPictureOutPaintingTaskRequest.getParameters());
        System.out.println("createOutPaintingTaskRequest="+createOutPaintingTaskRequest);
        CreateOutPaintingTaskResponse outPaintingTask = aliYunAiApi.createOutPaintingTask(createOutPaintingTaskRequest);
        System.out.println(outPaintingTask);
        return outPaintingTask;
    }

    @Override
    public Picture getById(Long id) {
        return repository.getById(id);
    }

    @Override
    public void remove(DeleteRequest deleteRequest,User loginUser) {
        Long id = deleteRequest.getId();
        // 判断是否存在
        Picture oldPicture = getById(id);
        ThrowUtils.throwIf(oldPicture == null, ErrorCode.NOT_FOUND_ERROR);
        // 仅本人或者管理员可删除
//        pictureApplicationService.checkAuthPicture(loginUser,oldPicture);
        // 操作数据库
// 构造 QueryWrapper
        QueryWrapper<Picture> queryWrapper = new QueryWrapper<>();
        queryWrapper.eq("id", id)         // 指定主键 ID
                .eq("spaceId",oldPicture.getSpaceId()); // 附加 spaceId 条件

// 执行删除
        boolean result = repository.remove(queryWrapper);

        ThrowUtils.throwIf(!result, ErrorCode.OPERATION_ERROR);
        boolean update = spaceDomainService.updateQuery(oldPicture.getSpaceId(), oldPicture.getPicSize(), -1L);
        ThrowUtils.throwIf(!update, ErrorCode.OPERATION_ERROR, "额度更新失败");
    }

    @Override
    public void update(PictureUpdateRequest pictureUpdateRequest,User loginUser) {
        // 将实体类和 DTO 进行转换
        Picture picture = new Picture();
        BeanUtils.copyProperties(pictureUpdateRequest, picture);
        // 注意将 list 转为 string
        picture.setTags(JSONUtil.toJsonStr(pictureUpdateRequest.getTags()));
        // 数据校验
        Picture.validPicture(picture);
        // 判断是否存在
        long id = pictureUpdateRequest.getId();
        Picture oldPicture = repository.getById(id);
        ThrowUtils.throwIf(oldPicture == null, ErrorCode.NOT_FOUND_ERROR);

        fillReviewParam(picture,loginUser);

        UpdateWrapper<Picture> updateWrapper = new UpdateWrapper<>();
        updateWrapper.eq("id", picture.getId()) // 指定主键条件，批量更新则使用 in 传递多条
                .eq("spaceId", oldPicture.getSpaceId());      // 补充条件 spaceId=xxx

// 执行更新
        boolean result = repository.update(picture, updateWrapper);

        ThrowUtils.throwIf(!result, ErrorCode.OPERATION_ERROR);
    }

    @Override
    public Page<Picture> page(Page<Picture> objectPage, QueryWrapper<Picture> queryWrapper) {
        return repository.page(objectPage,queryWrapper);
    }

    @Override
    public boolean updateById(Picture picture) {
        return repository.updateById(picture);
    }

    @Override
    public List<Object> getListObjs(QueryWrapper<Picture> queryWrapper) {
        return repository.getBaseMapper().selectObjs(queryWrapper);
    }

    @Override
    public List<Map<String, Object>> getSelectMaps(QueryWrapper<Picture> queryWrapper) {
        return repository.getBaseMapper().selectMaps(queryWrapper);
    }

    @Override
    public Picture getOne(QueryWrapper<Picture> queryWrapper) {
        return repository.getOne(queryWrapper);
    }


    private void fillPictureWithNameRule(List<Picture> pictureList, String nameRule) {
        if(CollUtil.isEmpty(pictureList)||StrUtil.isEmpty(nameRule))
        {
            return;
        }
        int count=1;
        try
        {
            for(Picture picture:pictureList)
            {
                picture.setName(nameRule.replaceAll("\\{序号}",String.valueOf(count++)));
            }
        }catch (Exception e)
        {
            throw new BusinessException(ErrorCode.PARAMS_ERROR);
        }
    }
}




