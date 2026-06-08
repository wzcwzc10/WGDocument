package fun.wgfun.wgdocument.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import fun.wgfun.wgdocument.common.ErrorCode;
import fun.wgfun.wgdocument.constant.FileConstant;
import fun.wgfun.wgdocument.exception.BusinessException;
import fun.wgfun.wgdocument.exception.ThrowUtils;
import fun.wgfun.wgdocument.mapper.DocumentMapper;
import fun.wgfun.wgdocument.model.dto.document.DocumentQueryRequest;
import fun.wgfun.wgdocument.model.entity.Document;
import fun.wgfun.wgdocument.model.vo.DocumentVO;
import fun.wgfun.wgdocument.service.DocumentCategoryService;
import fun.wgfun.wgdocument.service.DocumentParseService;
import fun.wgfun.wgdocument.service.DocumentService;
import fun.wgfun.wgdocument.service.UserService;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.lang3.ObjectUtils;
import org.apache.commons.lang3.StringUtils;
import org.springframework.beans.BeanUtils;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import jakarta.annotation.Resource;
import java.io.IOException;
import java.util.ArrayList;
import java.util.List;
import java.util.stream.Collectors;

/**
 * 文档服务实现
 */
@Service
@Slf4j
public class DocumentServiceImpl extends ServiceImpl<DocumentMapper, Document> implements DocumentService {

    @Resource
    private UserService userService;

    @Resource
    private DocumentCategoryService documentCategoryService;

    // 注入 RustFS 客户端
    @Resource
    private fun.wgfun.wgdocument.Rustfs.RustfsS3 rustFsTemplate;
    
    // 注入文档解析服务
    @Resource
    private DocumentParseService documentParseService;

    // 从常量类获取存储路径前缀
    private final String storagePathPrefix = FileConstant.DOCUMENT_STORAGE_PATH_PREFIX; // 例如 "/documents/"

    @Override
    public void validDocument(Document document, boolean add) {
        if (document == null) {
            throw new BusinessException(ErrorCode.PARAMS_ERROR);
        }
        String fileName = document.getFileName();
        // 创建时，参数不能为空
        if (add) {
            ThrowUtils.throwIf(StringUtils.isBlank(fileName), ErrorCode.PARAMS_ERROR);
        }
        // 有参数则校验
        if (StringUtils.isNotBlank(fileName) && fileName.length() > 100) {
            throw new BusinessException(ErrorCode.PARAMS_ERROR, "文件名过长");
        }
    }

    /**
     * 获取查询条件
     */
    @Override
    public QueryWrapper<Document> getQueryWrapper(DocumentQueryRequest documentQueryRequest) {
        QueryWrapper<Document> queryWrapper = new QueryWrapper<>();
        if (documentQueryRequest == null) {
            return queryWrapper;
        }
        Long id = documentQueryRequest.getId();
        String fileName = documentQueryRequest.getFileName();
        String fileType = documentQueryRequest.getFileType();
        Integer parseStatus = documentQueryRequest.getParseStatus();
        Long userId = documentQueryRequest.getUserId();
        Long categoryId = documentQueryRequest.getCategoryId();

        queryWrapper.eq(ObjectUtils.isNotEmpty(id), "id", id);
        queryWrapper.eq(ObjectUtils.isNotEmpty(userId), "userId", userId);
        // 对于categoryId，只要不为null就应该添加筛选条件，包括0
        if (categoryId != null) {
            queryWrapper.eq("category_id", categoryId);
        }
        queryWrapper.like(StringUtils.isNotBlank(fileName), "fileName", fileName);
        // 处理图片类型的特殊筛选
        if (StringUtils.isNotBlank(fileType)) {
            if ("image".equals(fileType)) {
                // 图片类型包含多种格式
                queryWrapper.in("fileType", "png", "jpg", "jpeg", "gif", "webp", "bmp", "tiff");
            } else {
                queryWrapper.eq("fileType", fileType);
            }
        }
        queryWrapper.eq(parseStatus != null, "parseStatus", parseStatus);
        queryWrapper.eq("isDelete", 0); // 显式添加未删除条件，确保只查询未删除的文档
        queryWrapper.orderByDesc("createTime"); // 默认按创建时间倒序
        return queryWrapper;
    }

    @Override
    public DocumentVO getDocumentVO(Document document) {
        if (document == null) {
            return null;
        }
        DocumentVO documentVO = new DocumentVO();
        BeanUtils.copyProperties(document, documentVO);
        if (document.getCategoryId() != null) {
            String categoryName = documentCategoryService.getCategoryNameById(document.getCategoryId());
            documentVO.setCategoryName(categoryName);
        }
        return documentVO;
    }

    @Override
    public List<DocumentVO> getDocumentVO(List<Document> documentList) {
        if (documentList == null || documentList.isEmpty()) {
            return new ArrayList<>();
        }
        return documentList.stream().map(this::getDocumentVO).collect(Collectors.toList());
    }

    @Override
    public String uploadFileToOss(MultipartFile multipartFile, String filename) {
        try {
            // 1. 构造在 RustFS 中的存储路径
            // 最终路径形如：/documents/user123/uuid.pdf
            String filePathInRustFS = storagePathPrefix + filename;
            
            // 记录详细日志用于调试
            log.info("准备上传文件到 RustFS，文件名：{}, 大小：{} bytes, 路径：{}", 
                    filename, multipartFile.getSize(), filePathInRustFS);

            // 2. 执行上传
            // 将 MultipartFile 转换为 InputStream 并上传到 RustFS
            String storedPath = rustFsTemplate.store(multipartFile.getInputStream(), filePathInRustFS);

            // 3. 构造文件访问 URL 并返回
            // 这里的 URL 需要根据你的 RustFS 配置和网关来确定如何访问
            // 例如：http://your-gateway.com/fs/read?path=...
            // 这里暂时返回存储路径，具体 URL 由前端或后续服务处理
            log.info("文件上传到 RustFS 成功，存储路径：{}", storedPath);
            return storedPath;

        } catch (IOException e) {
            log.error("文件上传到 RustFS 失败，文件名：{}", filename, e);
            throw new BusinessException(ErrorCode.SYSTEM_ERROR, "文件上传失败");
        } catch (Exception e) {
            log.error("文件上传到 RustFS 失败，文件名：{}", filename, e);
            throw new BusinessException(ErrorCode.SYSTEM_ERROR, "文件上传失败");
        }
    }

    @Override
    public boolean reparseDocument(Document document) {
        try {
            log.info("开始重新解析文档，文档ID: {}, 文件名: {}", document.getId(), document.getFileName());
            
            // 调用文档解析服务重新解析文档
            documentParseService.parseDocument(document);
            
            log.info("文档重新解析触发成功，文档ID: {}", document.getId());
            return true;
        } catch (Exception e) {
            log.error("文档重新解析失败，文档ID: {}", document.getId(), e);
            return false;
        }
    }
}