package fun.wgfun.wgdocument.service.impl;

import fun.wgfun.wgdocument.service.OcrService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

/**
 * OCR服务实现
 */
@Service
@Slf4j
public class OcrServiceImpl implements OcrService {

    @Override
    public String recognizeImage(String imagePath) {
        log.info("调用OCR识别服务，图片路径: {}", imagePath);
        return "[图片内容，OCR功能暂未实现]";
    }
}