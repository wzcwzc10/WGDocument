package fun.wgfun.wgdocument.service;

/**
 * OCR服务接口
 */
public interface OcrService {
    /**
     * 识别图片中的文字
     * @param imagePath 图片文件路径
     * @return 识别出的文字
     */
    String recognizeImage(String imagePath);
}