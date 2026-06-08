package fun.wgfun.wgdocument.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import fun.wgfun.wgdocument.Rustfs.RustfsS3;
import fun.wgfun.wgdocument.mapper.DocumentMapper;
import fun.wgfun.wgdocument.model.entity.Document;
import fun.wgfun.wgdocument.service.DocumentParseService;
import fun.wgfun.wgdocument.service.OcrService;
import fun.wgfun.wgdocument.service.VectorStoreService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.lang3.StringUtils;
import org.apache.pdfbox.Loader;
import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.text.PDFTextStripper;
import org.apache.poi.extractor.ExtractorFactory;
import org.apache.poi.extractor.POITextExtractor;
import org.apache.poi.hwpf.HWPFDocument;
import org.apache.poi.hwpf.extractor.WordExtractor;
import org.apache.poi.xwpf.usermodel.XWPFDocument;
import org.apache.poi.xwpf.extractor.XWPFWordExtractor;
import org.springframework.stereotype.Service;

import java.io.*;
import java.nio.charset.StandardCharsets;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/**
 * 文档解析服务实现
 */
@Service
@Slf4j
@RequiredArgsConstructor
public class DocumentParseServiceImpl implements DocumentParseService {

    // 推荐使用构造器注入，使对象不可变且更易测试
    private final DocumentMapper documentMapper;
    private final RustfsS3 rustFsTemplate; // 假设这个类也改造为final并由构造器注入
    private final VectorStoreService vectorStoreService;
    private final OcrService ocrService;

    // 定义一个常量集合，存放支持的文件类型
    private static final Set<String> SUPPORTED_FILE_TYPES = Set.of("pdf", "doc", "docx", "txt", "png", "jpg", "jpeg", 
        "md", "markdown", "xls", "xlsx", "ppt", "pptx", "csv");

    @Override
    @org.springframework.scheduling.annotation.Async("documentParseExecutor")
    public void parseDocument(Document document) {
        Long documentId = document.getId();
        String filePath = document.getFilePath();
        String fileType = document.getFileType().toLowerCase();

        log.info("开始解析文档，ID: {}, 文件路径: {}, 类型: {}", documentId, filePath, fileType);

        // 1. 验证文件类型
        if (!SUPPORTED_FILE_TYPES.contains(fileType)) {
            log.warn("不支持的文件类型: {}, 文档ID: {}", fileType, documentId);
            updateDocumentStatus(documentId, Document.PARSE_STATUS_FAILED, "不支持的文件类型");
            return;
        }

        // 2. 更新文档状态为解析中
        updateDocumentStatus(documentId, Document.PARSE_STATUS_PARSING, null);

        // 3. 初始化资源引用
        InputStream fileInputStream = null;
        try {
            // 从RustFS获取文件流
            fileInputStream = rustFsTemplate.load(filePath);
            if (fileInputStream == null) {
                log.error("无法从RustFS加载文件，文档ID: {}, 路径: {}", documentId, filePath);
                updateDocumentStatus(documentId, Document.PARSE_STATUS_FAILED, "无法加载文件");
                return;
            }

            // 3. 根据文件类型选择解析器
            String extractedContent = null;
            switch (fileType) {
                case "pdf" -> extractedContent = extractTextFromPdf(fileInputStream);
                case "doc", "docx" -> extractedContent = extractTextFromDoc(fileInputStream);
                case "txt" -> extractedContent = extractTextFromTxt(fileInputStream);
                case "md", "markdown" -> extractedContent = extractTextFromMarkdown(fileInputStream);
                case "xls", "xlsx" -> extractedContent = extractTextFromExcel(fileInputStream);
                case "ppt", "pptx" -> extractedContent = extractTextFromPPT(fileInputStream);
                case "csv" -> extractedContent = extractTextFromCsv(fileInputStream);
                case "png", "jpg", "jpeg" -> extractedContent = extractTextFromImage(fileInputStream, fileType);
            }

            // 检查提取的内容是否有效
            boolean isValidContent = false;
            if (extractedContent != null) {
                // 清理空白字符
                String trimmedContent = extractedContent.trim();
                // 对于PDF文件，即使只有少量文本也认为有效
                // 对于DOCX文件，即使提取的内容较少，也认为有效
                if (trimmedContent.length() > 0 || "docx".equals(fileType) || "doc".equals(fileType)) {
                    isValidContent = true;
                }
                // 对于图片等特殊文件类型，可能需要不同的判断逻辑
            }
            
            if (!isValidContent) {
                log.warn("解析出的内容为空或仅包含空白字符，文档ID: {}", documentId);
                // 对于PDF文件，即使内容为空也标记为成功，避免反复解析
                // 集成OCR处理图片PDF
                updateDocumentStatus(documentId, Document.PARSE_STATUS_SUCCESS, "文档解析完成，内容为空");
                return;
            }

            // 4. 更新数据库记录
            Document updateDocument = new Document();
            updateDocument.setId(documentId);
            updateDocument.setContent(extractedContent);
            updateDocument.setParseStatus(Document.PARSE_STATUS_SUCCESS);
            updateDocument.setWordCount(extractedContent.length());
            updateDocument.setSummary(generateSummary(extractedContent));
            updateDocument.setTags(extractTags(extractedContent));

            int updateResult = documentMapper.updateById(updateDocument);
            if (updateResult == 0) {
                log.error("更新数据库失败，文档ID: {}，可能已被其他进程更新。", documentId);
                updateDocumentStatus(documentId, Document.PARSE_STATUS_FAILED, "更新数据库失败");
            } else {
                log.info("文档解析成功，ID: {}", documentId);
                
                // 解析成功后，将文档添加到向量存储
                try {
                    // 重新查询最新的文档信息，确保包含完整内容
                    Document latestDocument = documentMapper.selectById(documentId);
                    boolean vectorStoreResult = vectorStoreService.addDocumentToVectorStore(latestDocument);
                    if (vectorStoreResult) {
                        log.info("文档向量索引创建成功，ID: {}", documentId);
                    } else {
                        log.warn("文档向量索引创建失败，ID: {}", documentId);
                    }
                } catch (Exception e) {
                    log.error("创建文档向量索引异常，ID: {}", documentId, e);
                    // 向量索引创建失败不影响文档解析状态
                }
            }

        } catch (Exception e) {
            log.error("解析文档时发生异常，ID: {}", documentId, e);
            updateDocumentStatus(documentId, Document.PARSE_STATUS_FAILED, e.getMessage());
        } finally {
            // 5. 在finally块中确保流被关闭，防止资源泄露
            closeQuietly(fileInputStream);
        }
    }

    @Override
    public void batchParseDocuments(List<Document> documents) {
        log.info("开始批量解析文档，共 {} 个文档", documents.size());
        int successCount = 0;
        int failCount = 0;
        
        for (Document document : documents) {
            try {
                parseDocument(document);
                successCount++;
            } catch (Throwable t) {
                failCount++;
                log.error("批量解析文档失败，ID: {}, 文件名：{}, 错误信息：{}", 
                         document.getId(), document.getFileName(), t.getMessage(), t);
            }
        }
        log.info("批量解析文档完成，总数：{}, 成功：{}, 失败：{}", 
                documents.size(), successCount, failCount);
    }

    @Override
    public void triggerBatchParse() {
        log.info("批量解析任务开始...");
        // 查询所有等待解析的文档，只查询未删除的文档
        QueryWrapper<Document> queryWrapper = new QueryWrapper<>();
        queryWrapper.eq("parseStatus", Document.PARSE_STATUS_WAITING);
        queryWrapper.eq("isDelete", 0);
        List<Document> pendingDocuments = documentMapper.selectList(queryWrapper);
        log.info("找到 {} 个等待解析的文档", pendingDocuments.size());
        batchParseDocuments(pendingDocuments);
    }

    /**
     * 从 PDF 文件流中提取文本
     * 优化点：使用直接加载方式，确保S3ObjectInputStream能被正确处理
     */
    private String extractTextFromPdf(InputStream inputStream) throws Exception {
        // 首先将输入流转换为字节数组，确保能正确处理S3ObjectInputStream
        byte[] pdfBytes;
        try (inputStream;
             java.io.ByteArrayOutputStream baos = new java.io.ByteArrayOutputStream()) {
            
            // 读取输入流到字节数组
            byte[] buffer = new byte[8192];
            int bytesRead;
            while ((bytesRead = inputStream.read(buffer)) != -1) {
                baos.write(buffer, 0, bytesRead);
            }
            pdfBytes = baos.toByteArray();
            
            log.info("PDF文件读取成功，字节数: {}", pdfBytes.length);
        }
        
        // 从字节数组加载PDF
        try (PDDocument pdfDocument = Loader.loadPDF(pdfBytes)) {
            
            log.info("PDF文档加载成功，页数: {}", pdfDocument.getNumberOfPages());
            
            // 使用更全面的PDF文本提取配置
            PDFTextStripper pdfStripper = new PDFTextStripper();
            pdfStripper.setSortByPosition(true); // 按位置排序文本
            pdfStripper.setStartPage(1);
            pdfStripper.setEndPage(pdfDocument.getNumberOfPages());
            
            String extractedText = pdfStripper.getText(pdfDocument);
            
            log.info("PDF文本提取完成，提取文本长度: {}", extractedText != null ? extractedText.length() : 0);
            
            // 处理提取的文本
            if (extractedText == null) {
                log.warn("提取的文本为空");
                return "";
            }
            
            // 清理空白字符
            String trimmedText = extractedText.trim();
            
            // 打印前100个字符（如果有）用于调试
            if (trimmedText.length() > 0) {
                int previewLength = Math.min(100, trimmedText.length());
                log.info("提取的文本前{}个字符: {}", previewLength, trimmedText.substring(0, previewLength));
            } else {
                log.warn("提取的文本为空（仅包含空白字符）");
            }
            
            return trimmedText;
        }
    }

    /**
     * 从 DOC/DOCX 文件流中提取文本
     */
    private String extractTextFromDoc(InputStream inputStream) throws Exception {
        // 确保输入流支持标记和重置
        InputStream bufferedInputStream = new BufferedInputStream(inputStream);
        bufferedInputStream.mark(0); // 标记流的起始位置
        
        try (POITextExtractor extractor = ExtractorFactory.createExtractor(bufferedInputStream)) {
            String text = extractor.getText();
            log.info("使用 ExtractorFactory 解析成功，提取文本长度: {}", text != null ? text.length() : 0);
            return text;
        } catch (Exception e) {
            log.warn("使用 ExtractorFactory 失败，尝试手动检测格式", e);
            
            // 重置流到起始位置
            bufferedInputStream.reset();
            
            // 读取文件前8个字节判断格式
            byte[] magic = new byte[8];
            int bytesRead = bufferedInputStream.read(magic);
            log.info("读取文件魔数: {}, 字节数: {}", bytesToHex(magic), bytesRead);
            
            // 再次重置流到起始位置
            bufferedInputStream.reset();
            
            if (bytesRead >= 4 && isOldWordFormat(magic)) {
                log.info("检测到旧版 Word 格式 (.doc)，使用 HWPFDocument 解析");
                try (HWPFDocument doc = new HWPFDocument(bufferedInputStream);
                     WordExtractor extractor = new WordExtractor(doc)) {
                    String text = extractor.getText();
                    log.info("使用 HWPFDocument 解析成功，提取文本长度: {}", text != null ? text.length() : 0);
                    return text;
                }
            } else {
                log.info("检测到新版 Word 格式 (.docx)，使用 XWPFDocument 解析");
                try (XWPFDocument doc = new XWPFDocument(bufferedInputStream);
                     XWPFWordExtractor extractor = new XWPFWordExtractor(doc)) {
                    String text = extractor.getText();
                    log.info("使用 XWPFDocument 解析成功，提取文本长度: {}", text != null ? text.length() : 0);
                    return text;
                } catch (Exception ex) {
                    log.warn("使用 XWPFWordExtractor 失败，尝试直接读取 XWPFDocument 内容", ex);
                    
                    // 第三次重置流到起始位置
                    bufferedInputStream.reset();
                    
                    // 尝试直接使用 XWPFDocument 读取内容
                    try (XWPFDocument doc = new XWPFDocument(bufferedInputStream)) {
                        StringBuilder textBuilder = new StringBuilder();
                        
                        // 提取所有段落文本，包括空白段落
                        doc.getParagraphs().forEach(paragraph -> {
                            String paragraphText = paragraph.getText();
                            textBuilder.append(paragraphText).append("\n");
                        });
                        
                        // 提取所有表格文本
                        doc.getTables().forEach(table -> {
                            table.getRows().forEach(row -> {
                                row.getTableCells().forEach(cell -> {
                                    cell.getParagraphs().forEach(paragraph -> {
                                        String cellText = paragraph.getText();
                                        textBuilder.append(cellText).append("\t");
                                    });
                                    textBuilder.append("\n");
                                });
                            });
                        });
                        
                        // 提取所有标题和正文元素
                        doc.getBodyElements().forEach(bodyElement -> {
                            if (bodyElement instanceof org.apache.poi.xwpf.usermodel.XWPFParagraph) {
                                org.apache.poi.xwpf.usermodel.XWPFParagraph paragraph = (org.apache.poi.xwpf.usermodel.XWPFParagraph) bodyElement;
                                textBuilder.append(paragraph.getText()).append("\n");
                            } else if (bodyElement instanceof org.apache.poi.xwpf.usermodel.XWPFSDT) {
                                // 处理内容控件（可能包含文本框）
                                org.apache.poi.xwpf.usermodel.XWPFSDT sdt = (org.apache.poi.xwpf.usermodel.XWPFSDT) bodyElement;
                                // 使用 getContent() 方法获取内容控件的文本
                                if (sdt.getContent() != null) {
                                    String contentText = sdt.getContent().getText();
                                    if (StringUtils.isNotBlank(contentText)) {
                                        textBuilder.append(contentText).append("\n");
                                    }
                                }
                            }
                        });
                        
                        // 提取所有文本框内容
                        try {
                            // 遍历所有段落，查找包含的文本
                            for (org.apache.poi.xwpf.usermodel.XWPFParagraph paragraph : doc.getParagraphs()) {
                                for (org.apache.poi.xwpf.usermodel.XWPFRun run : paragraph.getRuns()) {
                                    // 直接获取文本内容，包括可能的文本框内容
                                    String runText = run.getText(0);
                                    if (StringUtils.isNotBlank(runText)) {
                                        textBuilder.append(runText).append("\n");
                                    }
                                    
                                    // 尝试获取其他位置的文本
                                    for (int i = 1; i < 5; i++) {
                                        String additionalText = run.getText(i);
                                        if (StringUtils.isNotBlank(additionalText)) {
                                            textBuilder.append(additionalText).append("\n");
                                        } else {
                                            break;
                                        }
                                    }
                                }
                            }
                            
                            // 额外处理：遍历文档中的所有图片信息（如果有）
                            doc.getAllPictures().forEach(pic -> {
                                log.debug("发现图片: {}", pic.getFileName());
                            });
                        } catch (Exception innerEx) {
                            log.warn("提取文本框内容时发生异常", innerEx);
                        }
                        
                        String text = textBuilder.toString();
                        log.info("直接使用 XWPFDocument 解析成功，提取文本长度: {}", text.length());
                        return text;
                    } catch (Exception finalEx) {
                        log.warn("所有解析方法都失败，返回空字符串", finalEx);
                        return "";
                    }
                }
            }
        }
    }
    
    /**
     * 将字节数组转换为十六进制字符串，用于调试
     */
    private String bytesToHex(byte[] bytes) {
        StringBuilder sb = new StringBuilder();
        for (byte b : bytes) {
            sb.append(String.format("%02X ", b));
        }
        return sb.toString().trim();
    }

    /**
     * 从文本文件中提取文本
     */
    private String extractTextFromTxt(InputStream inputStream) throws IOException {
        try (BufferedReader reader = new BufferedReader(new InputStreamReader(inputStream, StandardCharsets.UTF_8))) {
            StringBuilder content = new StringBuilder();
            String line;
            while ((line = reader.readLine()) != null) {
                content.append(line).append("\n");
            }
            return content.toString();
        }
    }

    /**
     * 从图片中提取文本（OCR功能）
     */
    private String extractTextFromImage(InputStream inputStream, String fileType) throws IOException {
        log.info("开始处理图片，文件类型: {}", fileType);
        
        // 先尝试使用OCR服务进行识别
        try {
            // 创建临时文件
            File tempFile = File.createTempFile("ocr_", "." + fileType);
            tempFile.deleteOnExit(); // 程序退出时删除临时文件
            
            // 将输入流保存到临时文件
            try (FileOutputStream fos = new FileOutputStream(tempFile)) {
                byte[] buffer = new byte[8192];
                int bytesRead;
                while ((bytesRead = inputStream.read(buffer)) != -1) {
                    fos.write(buffer, 0, bytesRead);
                }
                log.info("临时文件创建成功: {}", tempFile.getAbsolutePath());
            }
            
            // 调用OCR服务进行识别
            String ocrResult = ocrService.recognizeImage(tempFile.getAbsolutePath());
            
            // 删除临时文件
            if (tempFile.exists()) {
                tempFile.delete();
                log.info("临时文件已删除: {}", tempFile.getAbsolutePath());
            }
            
            // 处理识别结果
            if (ocrResult.startsWith("[ERROR]")) {
                log.error("OCR识别失败: {}", ocrResult);
                return "[图片内容，OCR识别失败: " + ocrResult.substring(8) + "]";
            }
            
            log.info("OCR识别成功，提取文本长度: {}", ocrResult.length());
            return ocrResult;
        } catch (Exception e) {
            log.error("处理图片时发生异常: {}", e.getMessage(), e);
            // 当OCR服务失败时，返回一个默认的结果，确保文档解析能正常完成
            return "[图片内容，OCR识别服务暂不可用]";
        }
    }
    
    /**
     * 从Markdown文件中提取文本
     */
    private String extractTextFromMarkdown(InputStream inputStream) throws IOException {
        // Markdown直接提取文本，后续可以考虑移除格式标记
        try (BufferedReader reader = new BufferedReader(new InputStreamReader(inputStream, StandardCharsets.UTF_8))) {
            StringBuilder content = new StringBuilder();
            String line;
            while ((line = reader.readLine()) != null) {
                content.append(line).append("\n");
            }
            return content.toString();
        }
    }
    
    /**
     * 从Excel文件中提取文本
     */
    private String extractTextFromExcel(InputStream inputStream) throws Exception {
        try (POITextExtractor extractor = ExtractorFactory.createExtractor(inputStream)) {
            return extractor.getText();
        }
    }
    
    /**
     * 从PowerPoint文件中提取文本
     */
    private String extractTextFromPPT(InputStream inputStream) throws Exception {
        try (POITextExtractor extractor = ExtractorFactory.createExtractor(inputStream)) {
            return extractor.getText();
        }
    }
    
    /**
     * 从CSV文件中提取文本
     */
    private String extractTextFromCsv(InputStream inputStream) throws IOException {
        try (BufferedReader reader = new BufferedReader(new InputStreamReader(inputStream, StandardCharsets.UTF_8))) {
            StringBuilder content = new StringBuilder();
            String line;
            while ((line = reader.readLine()) != null) {
                content.append(line).append("\n");
            }
            return content.toString();
        }
    }

    /**
     * 检测是否为旧版Word格式 (.doc)
     */
    private boolean isOldWordFormat(byte[] magic) {
        // 旧版Word文档的魔数是 "ÐÏà¡±"
        return magic.length >= 4 && magic[0] == (byte) 0xD0 && magic[1] == (byte) 0xCF && 
               magic[2] == (byte) 0x11 && magic[3] == (byte) 0xE0;
    }

    /**
     * 生成文档摘要
     */
    private String generateSummary(String content) {
        if (StringUtils.isBlank(content)) {
            return "";
        }
        // 简单实现：取前200个字符作为摘要
        int summaryLength = Math.min(200, content.length());
        return content.substring(0, summaryLength) + "...";
    }

    /**
     * 提取文档标签
     */
    private String extractTags(String content) {
        if (StringUtils.isBlank(content)) {
            return "";
        }
        // 简单实现：提取常见关键词（示例）
        Set<String> tags = new HashSet<>();
        // 这里可以添加更复杂的关键词提取逻辑
        if (content.contains("合同")) {
            tags.add("合同");
        }
        if (content.contains("技术")) {
            tags.add("技术");
        }
        if (content.contains("文档")) {
            tags.add("文档");
        }
        if (content.contains("管理")) {
            tags.add("管理");
        }
        return String.join(",", tags);
    }

    /**
     * 更新文档解析状态
     */
    private void updateDocumentStatus(Long documentId, Integer status, String errorMessage) {
        Document updateDocument = new Document();
        updateDocument.setId(documentId);
        updateDocument.setParseStatus(status);
        if (StringUtils.isNotBlank(errorMessage)) {
            updateDocument.setErrorMessage(errorMessage);
        }
        documentMapper.updateById(updateDocument);
    }

    /**
     * 安静关闭流，忽略异常
     */
    private void closeQuietly(InputStream inputStream) {
        if (inputStream != null) {
            try {
                inputStream.close();
            } catch (IOException e) {
                log.warn("关闭流时发生异常", e);
            }
        }
    }
}