package fun.wgfun.wgdocument.service.impl;

import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import fun.wgfun.wgdocument.common.ErrorCode;
import fun.wgfun.wgdocument.constant.FileConstant;
import fun.wgfun.wgdocument.exception.BusinessException;
import fun.wgfun.wgdocument.mapper.ImageMapper;
import fun.wgfun.wgdocument.model.entity.Image;
import fun.wgfun.wgdocument.service.ImageService;
import lombok.extern.slf4j.Slf4j;
import net.coobird.thumbnailator.Thumbnails;
import org.apache.commons.lang3.ObjectUtils;
import org.apache.commons.lang3.StringUtils;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import jakarta.annotation.Resource;
import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.net.URL;
import java.util.Arrays;

/**
 * 图片服务实现
 */
@Service
@Slf4j
public class ImageServiceImpl extends ServiceImpl<ImageMapper, Image> implements ImageService {

    // 注入 RustFS 客户端
    @Resource
    private fun.wgfun.wgdocument.Rustfs.RustfsS3 rustFsTemplate;

    @Override
    public String uploadFileToOss(MultipartFile file, String fileName) {
        try {
            // 1. 构造在 RustFS 中的存储路径
            String filePathInRustFS = FileConstant.IMAGE_STORAGE_PATH_PREFIX + fileName;
            
            // 记录详细日志用于调试
            log.info("准备上传图片到 RustFS，文件名：{}, 大小：{} bytes, 路径：{}", 
                    fileName, file.getSize(), filePathInRustFS);

            // 2. 执行上传
            String storedPath = rustFsTemplate.store(file.getInputStream(), filePathInRustFS);

            // 3. 返回存储路径
            log.info("图片上传到 RustFS 成功，存储路径：{}", storedPath);
            return storedPath;

        } catch (IOException e) {
            log.error("图片上传到 RustFS 失败，文件名：{}", fileName, e);
            throw new BusinessException(ErrorCode.SYSTEM_ERROR, "图片上传失败");
        } catch (Exception e) {
            log.error("图片上传到 RustFS 失败，文件名：{}", fileName, e);
            throw new BusinessException(ErrorCode.SYSTEM_ERROR, "图片上传失败");
        }
    }

    @Override
    public Image compressImage(Image image) {
        try {
            log.info("开始压缩图片，图片ID：{}", image.getId());
            
            // 更新压缩状态为压缩中
            image.setCompressStatus(FileConstant.COMPRESS_STATUS_COMPRESSING);
            this.updateById(image);

            // 1. 从RustFS获取原始图片
            String originalFilePath = image.getFilePath();
            InputStream inputStream = rustFsTemplate.get(originalFilePath);
            
            // 2. 使用Thumbnailator压缩图片
            ByteArrayOutputStream outputStream = new ByteArrayOutputStream();
            
            // 压缩配置：质量0.8，宽度自适应，高度自适应
            Thumbnails.of(inputStream)
                    .scale(1.0) // 保持原尺寸
                    .outputQuality(0.8) // 压缩质量
                    .toOutputStream(outputStream);
            
            // 3. 生成压缩后的文件名
            String originalFileName = image.getFileName();
            String suffix = StringUtils.substringAfterLast(originalFileName, ".");
            String compressFileName = "compress_" + System.currentTimeMillis() + "." + suffix;
            
            // 4. 上传压缩后的图片到RustFS
            String compressFilePathInRustFS = FileConstant.COMPRESS_IMAGE_STORAGE_PATH_PREFIX + compressFileName;
            String compressStoredPath = rustFsTemplate.store(new ByteArrayInputStream(outputStream.toByteArray()), compressFilePathInRustFS);
            
            // 5. 更新图片实体信息
            image.setCompressStatus(FileConstant.COMPRESS_STATUS_SUCCESS);
            image.setCompressFilePath(compressStoredPath);
            image.setCompressFileSize((long) outputStream.size());
            image.setCompressWidth(image.getWidth()); // 保持原宽度
            image.setCompressHeight(image.getHeight()); // 保持原高度
            
            // 6. 生成引用URL
            String referenceUrl = generateReferenceUrl(image);
            image.setReferenceUrl(referenceUrl);
            
            // 7. 保存更新
            this.updateById(image);
            
            log.info("图片压缩成功，图片ID：{}，压缩后路径：{}", image.getId(), compressStoredPath);
            return image;
            
        } catch (IOException e) {
            log.error("图片压缩失败，图片ID：{}", image.getId(), e);
            image.setCompressStatus(FileConstant.COMPRESS_STATUS_FAILED);
            image.setErrorMessage("压缩失败：" + e.getMessage());
            this.updateById(image);
            throw new BusinessException(ErrorCode.SYSTEM_ERROR, "图片压缩失败");
        } catch (Exception e) {
            log.error("图片压缩失败，图片ID：{}", image.getId(), e);
            image.setCompressStatus(FileConstant.COMPRESS_STATUS_FAILED);
            image.setErrorMessage("压缩失败：" + e.getMessage());
            this.updateById(image);
            throw new BusinessException(ErrorCode.SYSTEM_ERROR, "图片压缩失败");
        }
    }

    @Override
    public String generateReferenceUrl(Image image) {
        // 生成符合网站引用标准的URL链接
        String url = FileConstant.COS_HOST + image.getCompressFilePath();
        log.info("生成图片引用URL：{}，图片ID：{}", url, image.getId());
        return url;
    }

    @Override
    public Image getImageById(Long imageId, Long userId) {
        if (ObjectUtils.isEmpty(imageId)) {
            throw new BusinessException(ErrorCode.PARAMS_ERROR, "图片ID不能为空");
        }
        
        Image image = this.getById(imageId);
        if (image == null) {
            throw new BusinessException(ErrorCode.NULL_ERROR, "图片不存在");
        }
        
        // 验证权限，确保只有图片所有者可以访问
        if (!image.getUserId().equals(userId)) {
            throw new BusinessException(ErrorCode.NO_AUTH, "无权访问该图片");
        }
        
        return image;
    }

    @Override
    public boolean copyImageToClipboard(Long imageId, Long userId) {
        try {
            // 1. 获取图片信息
            Image image = this.getImageById(imageId, userId);
            
            // 2. 生成引用URL
            String referenceUrl = image.getReferenceUrl();
            if (StringUtils.isBlank(referenceUrl)) {
                referenceUrl = generateReferenceUrl(image);
            }
            
            // 3. 复制到剪贴板
            // 注意：在服务器端无法直接操作客户端剪贴板
            // 这里返回URL，由前端处理复制操作
            log.info("图片URL已准备好复制，图片ID：{}，URL：{}", imageId, referenceUrl);
            
            return true;
        } catch (Exception e) {
            log.error("复制图片到剪贴板失败，图片ID：{}", imageId, e);
            throw new BusinessException(ErrorCode.SYSTEM_ERROR, "复制图片失败");
        }
    }
}
