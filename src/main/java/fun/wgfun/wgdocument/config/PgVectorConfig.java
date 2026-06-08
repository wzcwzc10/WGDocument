package fun.wgfun.wgdocument.config;

import com.zaxxer.hikari.HikariConfig;
import com.zaxxer.hikari.HikariDataSource;
import lombok.extern.slf4j.Slf4j;
import org.springframework.ai.embedding.EmbeddingModel;
import org.springframework.ai.vectorstore.pgvector.PgVectorStore;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.jdbc.core.JdbcTemplate;

import javax.sql.DataSource;

/**
 * 配置专门用于 AI 向量存储的 PostgreSQL 数据源和 VectorStore
 * 实现 MySQL (业务) 与 PostgreSQL (向量) 的双数据源隔离
 */
@Configuration
@Slf4j
public class PgVectorConfig {

    @Value("${pgvector.datasource.url}")
    private String pgUrl;

    @Value("${pgvector.datasource.username}")
    private String pgUsername;

    @Value("${pgvector.datasource.password}")
    private String pgPassword;

    @Value("${pgvector.datasource.driver-class-name}")
    private String pgDriverClassName;

    /**
     * 创建独立的 PGVector DataSource
     * Bean 名称必须与 @Qualifier 中使用的名称一致
     */
    @Bean("pgVectorDataSource")
    public DataSource pgVectorDataSource() {
        log.info("正在初始化 PGVector 专用数据源: {}", pgUrl);

        HikariConfig config = new HikariConfig();
        config.setJdbcUrl(pgUrl);
        config.setUsername(pgUsername);
        config.setPassword(pgPassword);
        config.setDriverClassName(pgDriverClassName);

        // 向量检索通常涉及大量计算，连接池大小可根据实际情况调整
        config.setMaximumPoolSize(10);
        config.setMinimumIdle(2);
        config.setConnectionTimeout(30000);
        config.setIdleTimeout(600000);
        config.setMaxLifetime(1800000);

        // 针对 PG 的性能优化配置 (可选)
        config.addDataSourceProperty("cachePrepStmts", "true");
        config.addDataSourceProperty("prepStmtCacheSize", "250");
        config.addDataSourceProperty("prepStmtCacheSqlLimit", "2048");

        return new HikariDataSource(config);
    }

    /**
     * 创建专门用于 PGVector 的 JdbcTemplate Bean
     */
    @Bean("pgVectorJdbcTemplate")
    public JdbcTemplate pgVectorJdbcTemplate(
            @org.springframework.beans.factory.annotation.Qualifier("pgVectorDataSource") DataSource pgVectorDataSource) {
        return new JdbcTemplate(pgVectorDataSource);
    }
    
    /**
     * 创建 PgVectorStore Bean
     * 显式注入上面定义的 pgVectorDataSource
     */
    @Bean("pgVectorStore")
    public PgVectorStore pgVectorStore(
            @org.springframework.beans.factory.annotation.Qualifier("pgVectorDataSource") DataSource pgVectorDataSource,
            EmbeddingModel embeddingModel) {

        log.info("正在初始化 PgVectorStore，使用 EmbeddingModel: {}", embeddingModel.getClass().getSimpleName());

        JdbcTemplate jdbcTemplate = new JdbcTemplate(pgVectorDataSource);

        // 配置表名、索引策略等
        // 显式启用初始化模式，确保表和索引被自动创建
        return PgVectorStore.builder(jdbcTemplate, embeddingModel)
                .initializeSchema(true)
                .build();
    }
}