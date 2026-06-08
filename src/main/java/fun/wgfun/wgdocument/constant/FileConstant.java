package fun.wgfun.wgdocument.constant;

/**
 * 文件常量
 */
public interface FileConstant {

    /**
     * RustFS 文档存储路径前缀
     */
    String DOCUMENT_STORAGE_PATH_PREFIX = "/documents/";

    /**
     * RustFS 图片存储路径前缀
     */
    String IMAGE_STORAGE_PATH_PREFIX = "/images/";

    /**
     * RustFS 压缩图片存储路径前缀
     */
    String COMPRESS_IMAGE_STORAGE_PATH_PREFIX = "/images/compress/";

    /**
     * 访问地址 (需要替换为你的实际地址)
     */
    String COS_HOST = "http://192.168.1.24:9000";

    /**
     * 支持的图片格式
     */
    String[] SUPPORTED_IMAGE_FORMATS = {"jpg", "jpeg", "png", "gif", "webp", "bmp", "tiff"};

    /**
     * 压缩状态常量
     */
    int COMPRESS_STATUS_UNCOMPRESSED = 0;
    int COMPRESS_STATUS_COMPRESSING = 1;
    int COMPRESS_STATUS_SUCCESS = 2;
    int COMPRESS_STATUS_FAILED = 3;
}