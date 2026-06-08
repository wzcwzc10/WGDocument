package fun.wgfun.wgdocument.service;

import com.baomidou.mybatisplus.extension.service.IService;
import fun.wgfun.wgdocument.model.dto.document.DocumentQueryRequest;
import fun.wgfun.wgdocument.model.entity.Document;
import fun.wgfun.wgdocument.model.vo.DocumentVO;
import org.springframework.web.multipart.MultipartFile;

/**
* @author 86139
* @description 针对表【document(文档元数据表)】的数据库操作Service
* @createDate 2026-03-05 18:35:04
*/
public interface DocumentService extends IService<Document> {
    /**
     * 校验数据
     */
    void validDocument(Document document, boolean add);

    /**
     * 获取查询条件
     */
    com.baomidou.mybatisplus.core.conditions.query.QueryWrapper<Document> getQueryWrapper(DocumentQueryRequest documentQueryRequest);

    /**
     * 获取文档封装
     */
    DocumentVO getDocumentVO(Document document);

    /**
     * 获取文档封装列表
     */
    java.util.List<DocumentVO> getDocumentVO(java.util.List<Document> documentList);

    /**
     * 上传文件到对象存储
     * @param multipartFile 用户上传的文件
     * @param filename 存储的文件名
     * @return 文件在对象存储中的访问路径
     */
    String uploadFileToOss(MultipartFile multipartFile, String filename);
    
    /**
     * 重新解析文档
     * @param document 文档对象
     * @return 是否成功
     */
    boolean reparseDocument(Document document);
}
