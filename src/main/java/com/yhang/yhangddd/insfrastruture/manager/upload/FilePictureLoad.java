package com.yhang.yhangddd.insfrastruture.manager.upload;

import cn.hutool.core.io.FileUtil;
import com.yhang.yhangddd.insfrastruture.exception.ErrorCode;
import com.yhang.yhangddd.insfrastruture.exception.ThrowUtils;
import net.coobird.thumbnailator.Thumbnails;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import java.awt.image.BufferedImage;
import java.io.File;
import java.io.IOException;
import java.io.InputStream;
import java.util.Arrays;
import java.util.List;
@Service
public class FilePictureLoad extends PictureUploadTemplate{
    @Override
    protected BufferedImage getBufferedImage(Object inputSource, File thumbnailFile) {
        MultipartFile file = (MultipartFile) inputSource;

        try (InputStream inputStream = file.getInputStream()){
            BufferedImage bufferedImage = Thumbnails.of(inputStream)
                    .scale(0.5)
                    .outputQuality(0.8)
                    .asBufferedImage();// 返回 BufferedImage 对象

            file.transferTo(thumbnailFile);
            return bufferedImage;
        } catch (IOException e) {
            throw new RuntimeException(e);
        }
    }

    @Override
    protected String getOriginFileName(Object inputSource) {
        MultipartFile file = (MultipartFile) inputSource;
        return file.getOriginalFilename();
    }

    @Override
    protected void validPicture(Object inputSource) {
        MultipartFile file = (MultipartFile) inputSource;
        ThrowUtils.throwIf(file==null, ErrorCode.PARAMS_ERROR);
        long fileSize=file.getSize();
        ThrowUtils.throwIf(fileSize>2*1024*1024,ErrorCode.FORBIDDEN_ERROR);
        String fileSuffix= FileUtil.getSuffix(file.getOriginalFilename());
        final List<String> allow_suffix= Arrays.asList("jpg","jpeg","png","webp");
        ThrowUtils.throwIf(!allow_suffix.contains(fileSuffix),ErrorCode.PARAMS_ERROR);
    }
}
