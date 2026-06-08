package fun.wgfun.wgdocument.controller;

import cn.hutool.core.io.FileUtil;
import cn.hutool.core.util.IdUtil;
import fun.wgfun.wgdocument.common.BaseResponse;
import fun.wgfun.wgdocument.common.DeleteRequest;
import fun.wgfun.wgdocument.common.ErrorCode;
import fun.wgfun.wgdocument.common.ResultUtils;
import fun.wgfun.wgdocument.constant.FileConstant;
import fun.wgfun.wgdocument.exception.BusinessException;
import fun.wgfun.wgdocument.exception.ThrowUtils;
import fun.wgfun.wgdocument.model.entity.Image;
import fun.wgfun.wgdocument.model.entity.User;
import fun.wgfun.wgdocument.service.ImageService;
import fun.wgfun.wgdocument.service.UserService;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.lang3.StringUtils;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import jakarta.annotation.Resource;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.awt.image.BufferedImage;
import java.io.IOException;
import java.io.InputStream;
import java.util.Arrays;
import java.util.HashMap;
import java.util.Map;

/**
 * 图片管理接口
 */
@RestController
@RequestMapping("/api/image")
@Slf4j
public class ImageController {

    @Resource
    private UserService userService;

    @Resource
    private ImageService imageService;

    /**
     * 上传图片
     */
    @PostMapping("/upload")
    public BaseResponse<Map<String, Object>> uploadImage(@RequestParam("file") MultipartFile file, HttpServletRequest request) {
        try {
            // 1. 验证文件
            if (file == null || file.isEmpty()) {
                throw new BusinessException(ErrorCode.PARAMS_ERROR, "请选择要上传的图片");
            }

            // 2. 获取文件名和扩展名
            String originalFilename = file.getOriginalFilename();
            ThrowUtils.throwIf(StringUtils.isBlank(originalFilename), ErrorCode.PARAMS_ERROR, "文件名不能为空");
            String suffix = FileUtil.extName(originalFilename).toLowerCase();

            // 3. 验证文件格式
            ThrowUtils.throwIf(!Arrays.asList(FileConstant.SUPPORTED_IMAGE_FORMATS).contains(suffix), 
                    ErrorCode.PARAMS_ERROR, "不支持的图片格式，支持的格式：" + StringUtils.join(FileConstant.SUPPORTED_IMAGE_FORMATS, ", "));

            // 4. 文件大小限制，例如 10MB
            long MAX_SIZE = 10 * 1024 * 1024L;
            if (file.getSize() > MAX_SIZE) {
                throw new BusinessException(ErrorCode.PARAMS_ERROR, "图片大小不能超过 10MB");
            }

            // 5. 获取当前登录用户
            User loginUser = userService.getLoginUser(request);

            // 6. 生成唯一文件名
            String uniqueId = IdUtil.fastSimpleUUID();
            String filename = uniqueId + "." + suffix;
            log.info("新图片文件名 (UUID): {}", filename);

            // 7. 获取图片宽高信息（在上传前读取，避免输入流被多次读取）
            int width = 0;
            int height = 0;
            try (InputStream inputStream = file.getInputStream()) {
                // 使用BufferedImage来获取宽高，更可靠
                java.awt.image.BufferedImage bufferedImage = javax.imageio.ImageIO.read(inputStream);
                if (bufferedImage != null) {
                    width = bufferedImage.getWidth();
                    height = bufferedImage.getHeight();
                    log.info("成功读取图片宽高：{}x{}", width, height);
                } else {
                    // 如果无法读取宽高，使用默认值，不影响上传
                    log.warn("无法读取图片宽高，将使用默认值");
                    width = 0;
                    height = 0;
                }
            } catch (IOException e) {
                log.warn("读取图片宽高失败：{}", e.getMessage());
                // 如果读取失败，使用默认值，不影响上传
                width = 0;
                height = 0;
            }

            // 8. 上传图片到对象存储
            log.info("开始上传图片到对象存储");
            String filepath = imageService.uploadFileToOss(file, filename);
            log.info("图片上传到对象存储成功，路径：{}", filepath);

            // 9. 保存图片信息到数据库
            Image image = new Image();
            image.setUserId(loginUser.getId());
            image.setFileName(originalFilename);
            image.setTitle(originalFilename);
            image.setFileSize(file.getSize());
            image.setFileType(suffix);
            image.setFilePath(filepath);
            image.setWidth(width);
            image.setHeight(height);
            image.setCompressStatus(FileConstant.COMPRESS_STATUS_UNCOMPRESSED);
            boolean saveResult = imageService.save(image);
            ThrowUtils.throwIf(!saveResult, ErrorCode.SYSTEM_ERROR, "保存图片信息失败");

            // 10. 异步压缩图片
            new Thread(() -> {
                try {
                    imageService.compressImage(image);
                } catch (Exception e) {
                    log.error("异步压缩图片失败，图片ID：{}", image.getId(), e);
                }
            }).start();

            // 11. 返回结果
            Map<String, Object> result = new HashMap<>();
            result.put("imageId", image.getId());
            result.put("fileName", originalFilename);
            result.put("fileSize", file.getSize());
            result.put("fileType", suffix);
            result.put("width", width);
            result.put("height", height);
            result.put("filePath", filepath);
            result.put("message", "图片上传成功，正在后台压缩处理");

            return ResultUtils.success(result);
        } catch (BusinessException e) {
            log.error("上传图片业务异常：{}", e.getMessage());
            throw e;
        } catch (Exception e) {
            log.error("上传图片失败，异常类型：{}", e.getClass().getName(), e);
            throw new BusinessException(ErrorCode.SYSTEM_ERROR, "上传图片失败：" + e.getMessage());
        }
    }

    /**
     * 获取图片详情
     */
    @GetMapping("/get")
    public BaseResponse<Image> getImage(@RequestParam Long imageId, HttpServletRequest request) {
        User loginUser = userService.getLoginUser(request);
        Image image = imageService.getImageById(imageId, loginUser.getId());
        return ResultUtils.success(image);
    }

    /**
     * 复制图片URL到剪贴板
     */
    @PostMapping("/copy")
    public BaseResponse<Map<String, Object>> copyImage(@RequestParam Long imageId, HttpServletRequest request) {
        User loginUser = userService.getLoginUser(request);
        boolean copyResult = imageService.copyImageToClipboard(imageId, loginUser.getId());
        
        // 获取图片信息用于返回URL
        Image image = imageService.getImageById(imageId, loginUser.getId());
        String referenceUrl = image.getReferenceUrl();
        if (StringUtils.isBlank(referenceUrl)) {
            referenceUrl = imageService.generateReferenceUrl(image);
        }
        
        Map<String, Object> result = new HashMap<>();
        result.put("success", copyResult);
        result.put("referenceUrl", referenceUrl);
        result.put("message", "图片URL已准备好，可直接复制使用");
        
        return ResultUtils.success(result);
    }

    /**
     * 压缩图片
     */
    @PostMapping("/compress")
    public BaseResponse<Image> compressImage(@RequestParam Long imageId, HttpServletRequest request) {
        User loginUser = userService.getLoginUser(request);
        Image image = imageService.getImageById(imageId, loginUser.getId());
        Image compressedImage = imageService.compressImage(image);
        return ResultUtils.success(compressedImage);
    }

    /**
     * 获取图片引用URL
     */
    @GetMapping("/reference-url")
    public BaseResponse<Map<String, String>> getReferenceUrl(@RequestParam Long imageId, HttpServletRequest request) {
        User loginUser = userService.getLoginUser(request);
        Image image = imageService.getImageById(imageId, loginUser.getId());
        
        String referenceUrl = image.getReferenceUrl();
        if (StringUtils.isBlank(referenceUrl)) {
            referenceUrl = imageService.generateReferenceUrl(image);
        }
        
        Map<String, String> result = new HashMap<>();
        result.put("referenceUrl", referenceUrl);
        return ResultUtils.success(result);
    }

    /**
     * 删除图片
     */
    @DeleteMapping("/delete")
    public BaseResponse<Boolean> deleteImage(@RequestBody DeleteRequest deleteRequest, HttpServletRequest request) {
        if (deleteRequest == null || deleteRequest.getId() <= 0) {
            throw new BusinessException(ErrorCode.PARAMS_ERROR);
        }
        User user = userService.getLoginUser(request);
        long id = deleteRequest.getId();
        
        // 判断是否存在
        Image image = imageService.getById(id);
        ThrowUtils.throwIf(image == null, ErrorCode.NULL_ERROR);
        
        // 仅本人或管理员可删除
        if (!image.getUserId().equals(user.getId()) && !userService.isAdmin(user)) {
            throw new BusinessException(ErrorCode.NO_AUTH);
        }
        
        boolean b = imageService.removeById(id);
        return ResultUtils.success(b);
    }
}
