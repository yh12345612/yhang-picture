package com.yhang.yhangddd.insfrastruture.manager;

import cn.hutool.core.date.DateUtil;
import cn.hutool.core.io.FileUtil;
import cn.hutool.core.util.NumberUtil;
import cn.hutool.core.util.RandomUtil;
import cn.hutool.core.util.StrUtil;
import cn.hutool.http.HttpResponse;
import cn.hutool.http.HttpStatus;
import cn.hutool.http.HttpUtil;
import cn.hutool.http.Method;
import com.yhang.yhangddd.insfrastruture.exception.BusinessException;
import com.yhang.yhangddd.insfrastruture.exception.ErrorCode;
import com.yhang.yhangddd.insfrastruture.exception.ThrowUtils;
import com.yhang.yhangddd.interfaces.dto.file.UploadPictureResult;
import net.coobird.thumbnailator.Thumbnails;
import org.springframework.util.StringUtils;
import org.springframework.web.multipart.MultipartFile;

import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.io.File;
import java.io.IOException;
import java.io.InputStream;

import java.net.MalformedURLException;
import java.net.URL;
import java.util.*;
//@Component
public class FileManager {
    public UploadPictureResult uploadPicture(MultipartFile file,
                                           String UPLOAD_DIR) {
        validPicture(file);

        try {
            // 创建上传目录（如果不存在）
            File uploadDir = new File(UPLOAD_DIR);
            if (!uploadDir.exists()) {
                uploadDir.mkdirs();
            }
            // 获取文件名并生成新的唯一文件名
            String originalFilename = StringUtils.cleanPath(Objects.requireNonNull(file.getOriginalFilename()));
            String fileExtension = originalFilename.substring(originalFilename.lastIndexOf("."));
            //文件名称:日期+随机数+原始文件名
            String newFilename =String.format("%s_%s%s", DateUtil.formatDate(new Date()), RandomUtil.randomString(6),fileExtension);

            // 保存原始文件
//            Path destination = Paths.get(UPLOAD_DIR + newFilename);
//            file.transferTo(destination);
            UploadPictureResult uploadPictureResult=new UploadPictureResult();
            // 生成缩略图
            try (InputStream inputStream = file.getInputStream()) {
                BufferedImage bufferedImage = Thumbnails.of(inputStream)
                        .size(800, 600)
                        .outputQuality(0.8)
                        .asBufferedImage();// 返回 BufferedImage 对象
                // 2. 保存缩略图到文件
                File thumbnailFile = new File(UPLOAD_DIR + newFilename);
                ImageIO.write(bufferedImage, FileUtil.getSuffix(file.getOriginalFilename()), thumbnailFile);

                double picScale= NumberUtil.round((double) bufferedImage.getWidth()/bufferedImage.getHeight(),2).doubleValue();
                uploadPictureResult.setPicWidth(bufferedImage.getWidth());
                uploadPictureResult.setPicHeight(bufferedImage.getHeight());
                uploadPictureResult.setPicScale(picScale);
                uploadPictureResult.setPicSize(thumbnailFile.length());
                uploadPictureResult.setUrl(UPLOAD_DIR + newFilename);
                uploadPictureResult.setPicName(newFilename);
                uploadPictureResult.setPicFormat(FileUtil.getSuffix(file.getOriginalFilename()));
            }

            return uploadPictureResult;
        } catch (IOException e) {
            e.printStackTrace();
            return null;
        }
    }
    public UploadPictureResult downPicture(String pictureUrl,
                                             String UPLOAD_DIR) {
        validPictureUrl(pictureUrl);
        UploadPictureResult uploadPictureResult=new UploadPictureResult();
        try {
            // 创建上传目录（如果不存在）
            File uploadDir = new File(UPLOAD_DIR);
            if (!uploadDir.exists()) {
                uploadDir.mkdirs();
            }
            // 获取文件名并生成新的唯一文件名
            String fileExtension = pictureUrl.substring(pictureUrl.lastIndexOf("."));
            //文件名称:日期+随机数+原始文件名
            String newFilename = String.format("%s_%s%s", DateUtil.formatDate(new Date()), RandomUtil.randomString(6), fileExtension);
            File file = new File(UPLOAD_DIR + newFilename);
            if (!file.exists() || file.length() == 0) {
                throw new IOException("下载的文件为空或不存在");
            }
            HttpUtil.downloadFile(pictureUrl, file);
            BufferedImage bufferedImage = ImageIO.read(file);
            if (bufferedImage == null) {
                throw new IOException("无法解析图片文件，可能格式不支持或已损坏");
            }
            double picScale = NumberUtil.round((double) bufferedImage.getWidth() / bufferedImage.getHeight(), 2).doubleValue();
            uploadPictureResult.setPicWidth(bufferedImage.getWidth());
            uploadPictureResult.setPicHeight(bufferedImage.getHeight());
            uploadPictureResult.setPicScale(picScale);
            uploadPictureResult.setPicSize(file.length());
            uploadPictureResult.setUrl(UPLOAD_DIR + newFilename);
            uploadPictureResult.setPicName(newFilename);
            uploadPictureResult.setPicFormat(FileUtil.getSuffix(file.getName()));
            } catch (IOException e) {
                e.printStackTrace();
                return null;
            }
        return uploadPictureResult;
        }


    private void validPicture(MultipartFile file) {
        ThrowUtils.throwIf(file==null, ErrorCode.PARAMS_ERROR);
        long fileSize=file.getSize();
        ThrowUtils.throwIf(fileSize>2*1024*1024,ErrorCode.FORBIDDEN_ERROR);
        String fileSuffix= FileUtil.getSuffix(file.getOriginalFilename());
        final List<String> allow_suffix= Arrays.asList("jpg","jpeg","png","webp");
        ThrowUtils.throwIf(!allow_suffix.contains(fileSuffix),ErrorCode.PARAMS_ERROR);
    }
    private void validPictureUrl(String fileUrl) {

        ThrowUtils.throwIf(StrUtil.isBlank(fileUrl), ErrorCode.PARAMS_ERROR, "文件地址不能为空");

        try {
                // 1. 验证 URL 格式
                new URL(fileUrl); // 验证是否是合法的 URL
            } catch (MalformedURLException e) {
                throw new BusinessException(ErrorCode.PARAMS_ERROR, "文件地址格式不正确");
            }

            // 2. 校验 URL 协议
            ThrowUtils.throwIf(!(fileUrl.startsWith("http://") || fileUrl.startsWith("https://")),
                    ErrorCode.PARAMS_ERROR, "仅支持 HTTP 或 HTTPS 协议的文件地址");

            // 3. 发送 HEAD 请求以验证文件是否存在
            HttpResponse response = null;
            try {
                response = HttpUtil.createRequest(Method.HEAD, fileUrl).execute();
                // 未正常返回，无需执行其他判断
                if (response.getStatus() != HttpStatus.HTTP_OK) {
                    return;
                }
                // 4. 校验文件类型
                String contentType = response.header("Content-Type");
                if (StrUtil.isNotBlank(contentType)) {
                    // 允许的图片类型
                    final List<String> ALLOW_CONTENT_TYPES = Arrays.asList("image/jpeg", "image/jpg", "image/png", "image/webp");
                    ThrowUtils.throwIf(!ALLOW_CONTENT_TYPES.contains(contentType.toLowerCase()),
                            ErrorCode.PARAMS_ERROR, "文件类型错误");
                }
                // 5. 校验文件大小
                String contentLengthStr = response.header("Content-Length");
                if (StrUtil.isNotBlank(contentLengthStr)) {
                    try {
                        long contentLength = Long.parseLong(contentLengthStr);
                        final long TWO_MB = 2 * 1024 * 1024L; // 限制文件大小为 2MB
                        ThrowUtils.throwIf(contentLength > TWO_MB, ErrorCode.PARAMS_ERROR, "文件大小不能超过 2M");
                    } catch (NumberFormatException e) {
                        throw new BusinessException(ErrorCode.PARAMS_ERROR, "文件大小格式错误");
                    }
                }
            } finally {
                if (response != null) {
                    response.close();
                }
            }
    }
}
