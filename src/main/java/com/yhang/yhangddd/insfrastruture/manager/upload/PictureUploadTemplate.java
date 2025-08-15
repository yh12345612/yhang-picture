package com.yhang.yhangddd.insfrastruture.manager.upload;

import cn.hutool.core.date.DateUtil;
import cn.hutool.core.io.FileUtil;
import cn.hutool.core.util.NumberUtil;
import cn.hutool.core.util.RandomUtil;
import com.yhang.yhangddd.insfrastruture.exception.BusinessException;
import com.yhang.yhangddd.insfrastruture.exception.ErrorCode;
import com.yhang.yhangddd.insfrastruture.manager.KMeansDominantColor;
import com.yhang.yhangddd.interfaces.dto.file.UploadPictureResult;

import javax.imageio.ImageIO;
import java.awt.*;
import java.awt.image.BufferedImage;
import java.io.File;
import java.io.IOException;
import java.util.Date;

public abstract class PictureUploadTemplate {
    public final UploadPictureResult uploadPicture(Object inputSource,String prefixPath)
    {
        validPicture(inputSource);
        String uuid= RandomUtil.randomNumbers(6);
        String originName=getOriginFileName(inputSource);
        String uploadName=String.format("%s_%s.%s", DateUtil.formatDate(new Date()),uuid, "webp");
        String uploadFile=String.format("/%s%s",prefixPath,uploadName);
        UploadPictureResult uploadPictureResult=new UploadPictureResult();
        File file = new File(uploadFile);
        File thumbnailFile=new File(String.format("/%sthumb_%s",prefixPath,uploadName));
        // 1. 确保输出目录存在
        File parentDir = file.getParentFile();
        if (parentDir != null && !parentDir.exists()) {
            boolean created = parentDir.mkdirs();
            if (!created) {
                throw new BusinessException(ErrorCode.NO_AUTH_ERROR,"无法创建目录: " + parentDir.getAbsolutePath());
            }
        }
        BufferedImage bufferedImage=getBufferedImage(inputSource,file);

        try {
            boolean write = ImageIO.write(bufferedImage, "webp", thumbnailFile);

            System.out.println(write);
        } catch (IOException e) {
            throw new RuntimeException(e);
        }
        Color dominantColorQuantized = KMeansDominantColor.getDominantColorKMeans(bufferedImage,5);

        int r = dominantColorQuantized.getRed();
        int g = dominantColorQuantized.getGreen();
        int b = dominantColorQuantized.getBlue();
        System.out.println("dominantColorQuantized="+dominantColorQuantized);
        double picScale= NumberUtil.round((double) bufferedImage.getWidth()/bufferedImage.getHeight(),2).doubleValue();
        uploadPictureResult.setPicWidth(bufferedImage.getWidth());
        uploadPictureResult.setPicHeight(bufferedImage.getHeight());
        uploadPictureResult.setPicScale(picScale);
        uploadPictureResult.setPicSize(thumbnailFile.length());
        uploadPictureResult.setPicColor(r+","+g+","+b);
        uploadPictureResult.setUrl(uploadFile);
        uploadPictureResult.setThumbnailUrl(String.format("/%s/thumb_%s",prefixPath,uploadName));
        uploadPictureResult.setPicName(uploadName);
        uploadPictureResult.setPicFormat(FileUtil.getSuffix(originName));
        return uploadPictureResult;
    }

    protected abstract BufferedImage getBufferedImage(Object inputSource, File thumbnailFile);

    protected abstract String getOriginFileName(Object inputSource);

    protected abstract void validPicture(Object inputSource) ;
    

}
