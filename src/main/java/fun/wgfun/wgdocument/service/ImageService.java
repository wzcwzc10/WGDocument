package fun.wgfun.wgdocument.service;

import com.baomidou.mybatisplus.extension.service.IService;
import fun.wgfun.wgdocument.model.entity.Image;
import org.springframework.web.multipart.MultipartFile;

/**
 * 图片服务接口
 */
public interface ImageService extends IService<Image> {

    /**
     * 上传图片到对象存储
     * @param file 图片文件
     * @param fileName 文件名
     * @return 存储路径
     */
    String uploadFileToOss(MultipartFile file, String fileName);

    /**
     * 压缩图片
     * @param image 图片实体
     * @return 压缩后的图片实体
     */
    Image compressImage(Image image);

    /**
     * 生成图片引用URL
     * @param image 图片实体
     * @return 引用URL
     */
    String generateReferenceUrl(Image image);

    /**
     * 获取图片信息
     * @param imageId 图片ID
     * @param userId 用户ID
     * @return 图片实体
     */
    Image getImageById(Long imageId, Long userId);

    /**
     * 复制图片到剪贴板
     * @param imageId 图片ID
     * @param userId 用户ID
     * @return 复制结果
     */
    boolean copyImageToClipboard(Long imageId, Long userId);
}
