package fun.wgfun.wgdocument.Rustfs;

import org.springframework.stereotype.Component;
import software.amazon.awssdk.auth.credentials.AwsBasicCredentials;
import software.amazon.awssdk.auth.credentials.StaticCredentialsProvider;
import software.amazon.awssdk.core.sync.RequestBody;
import software.amazon.awssdk.regions.Region;
import software.amazon.awssdk.services.s3.S3Client;
import software.amazon.awssdk.services.s3.model.*;

import jakarta.annotation.PostConstruct;
import jakarta.annotation.PreDestroy;
import java.io.InputStream;
import java.net.URI;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * RustfsS3
 *
 * @author wgfun
 * @date 2023/09/05
 */
@Component
public class RustfsS3 {

    private static final Logger log = LoggerFactory.getLogger(RustfsS3.class);
    private S3Client s3Client;
    private static final String BUCKET = "my-bucket";

    @PostConstruct
    public void init() {
        try {
            this.s3Client = S3Client.builder()
                    .endpointOverride(URI.create("http://127.0.0.1:9000"))
                    .region(Region.US_EAST_1)
                    .credentialsProvider(
                            StaticCredentialsProvider.create(
                                    AwsBasicCredentials.create("rustfsadmin", "rustfsadmin")
                            )
                    )
                    .forcePathStyle(true)
                    .build();
            
            ensureBucketExists();
        } catch (Exception e) {
            // 如果连接失败，记录日志并继续运行，不要导致整个应用崩溃
            System.err.println("Failed to connect to S3 service: " + e.getMessage());
            this.s3Client = null;
        }
    }

    private void ensureBucketExists() {
        try {
            s3Client.headBucket(HeadBucketRequest.builder().bucket(BUCKET).build());
        } catch (NoSuchBucketException e) {
            s3Client.createBucket(CreateBucketRequest.builder().bucket(BUCKET).build());
        }
    }

    public String store(InputStream inputStream, String key) throws Exception {
        if (s3Client == null) {
            throw new RuntimeException("S3 client not initialized, cannot store file");
        }
        
        if (inputStream == null || key == null || key.isEmpty()) {
            throw new IllegalArgumentException("输入流和文件路径不能为空");
        }
        
        byte[] fileBytes = inputStream.readAllBytes();
        
        if (fileBytes.length == 0) {
            throw new IllegalArgumentException("文件内容不能为空");
        }
        
        // 确保 key 不以 "/" 开头
        String normalizedKey = key.startsWith("/") ? key.substring(1) : key;
        
        PutObjectRequest putRequest = PutObjectRequest.builder()
                .bucket(BUCKET)
                .key(normalizedKey)
                .contentLength((long) fileBytes.length)
                .contentType("application/octet-stream")
                .build();
        
        try {
            s3Client.putObject(putRequest, RequestBody.fromBytes(fileBytes));
            // 验证文件是否上传成功
            HeadObjectRequest headRequest = HeadObjectRequest.builder()
                    .bucket(BUCKET)
                    .key(normalizedKey)
                    .build();
            s3Client.headObject(headRequest);
            log.info("文件上传成功并验证存在：{}", normalizedKey);
        } catch (Exception e) {
            log.error("文件上传失败：{}", e.getMessage());
            throw e;
        }
        
        return normalizedKey;
    }

    public InputStream get(String key) throws Exception {
        if (s3Client == null) {
            throw new RuntimeException("S3 client not initialized, cannot get file");
        }
        
        String actualBucket = BUCKET;
        String actualKey = key;
        
        // 确保key不以"/"开头
        if (actualKey.startsWith("/")) {
            actualKey = actualKey.substring(1);
        }
        
        try {
            GetObjectRequest getRequest = GetObjectRequest.builder()
                    .bucket(actualBucket)
                    .key(actualKey)
                    .build();
            log.info("尝试获取文件：bucket={}, key={}", actualBucket, actualKey);
            return s3Client.getObject(getRequest);
        } catch (NoSuchBucketException e) {
            log.error("指定的bucket不存在：bucket={}, key={}", actualBucket, actualKey);
            throw new RuntimeException("指定的bucket不存在: " + actualBucket, e);
        } catch (Exception e) {
            log.error("获取文件失败：bucket={}, key={}, error={}", actualBucket, actualKey, e.getMessage());
            throw e;
        }
    }

    /**
     * 从 RustFS 加载文件（与 get 方法相同，为了语义化）
     * @param key 文件在 RustFS 中的路径（格式：bucket/key）
     * @return 文件的输入流
     * @throws Exception 如果文件不存在或读取失败
     */
    public InputStream load(String key) throws Exception {
        return get(key);
    }

    public boolean delete(String key) {
        if (s3Client == null) {
            System.err.println("S3 client not initialized, cannot delete file");
            return false;
        }
        
        try {
            s3Client.deleteObject(DeleteObjectRequest.builder()
                    .bucket(BUCKET)
                    .key(key)
                    .build());
            return true;
        } catch (Exception e) {
            return false;
        }
    }

    @PreDestroy
    public void destroy() {
        if (s3Client != null) {
            s3Client.close();
        }
    }
}