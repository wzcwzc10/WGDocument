# WGDocument - 智能文档分析与管理系统

基于 Spring 生态的智能文档分析与管理系统，提供文档上传、解析、问答、搜索等功能。

## 前端
前端：WGDFrontend
管理前端：WGDManagement

## 技术栈

- **框架**: Spring Boot 3.5.11
- **数据库**: MySQL 8.0+ (业务数据) + PostgreSQL 16+ (向量数据)
- **ORM**: MyBatis Plus 3.5.15
- **AI 能力**: Spring AI 1.1.2
- **向量存储**: PGVector
- **文档解析**: Apache POI, PDFBox, JSoup
- **API 文档**: SpringDoc OpenAPI 2.8.16

## 环境要求

- JDK 21+
- Maven 3.8+
- MySQL 8.0+
- PostgreSQL 16+ (需安装 pgvector 扩展)

## 快速开始
### 1. 配置数据库

#### MySQL 数据库配置

创建 MySQL 数据库：

```sql
CREATE DATABASE IF NOT EXISTS mydocument DEFAULT CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;
```

#### PostgreSQL 数据库配置（向量存储）

创建 PostgreSQL 数据库并安装 pgvector 扩展：

```sql
CREATE DATABASE wgd;
\c wgd;
CREATE EXTENSION vector;
```

### 2. 配置文件

编辑 `src/main/resources/application.yaml`，配置以下内容：

#### 数据库连接配置

```yaml
spring:
  datasource:
    url: jdbc:mysql://localhost:3306/mydocument?useUnicode=true&characterEncoding=utf8&useSSL=false&serverTimezone=Asia/Shanghai&allowPublicKeyRetrieval=true
    username: TODO: 填写你的 MySQL 用户名
    password: TODO: 填写你的 MySQL 密码

pgvector:
  datasource:
    url: jdbc:postgresql://localhost:5432/wgd
    username: TODO: 填写你的 PostgreSQL 用户名
    password: TODO: 填写你的 PostgreSQL 密码
```

#### AI 服务配置

```yaml
spring:
  ai:
    dashscope:
      api-key: TODO: 填写你的阿里云 DashScope API Key
      chat:
        options:
          model: qwen-plus
          timeout: 30000
          temperature: 0.7
          max-tokens: 1024
```

#### 文件存储配置
使用RustFS
```yaml
rustfs:
  endpoint: TODO: 填写 RustFS 服务地址
  access-key: TODO: 填写 RustFS Access Key
  secret-key: TODO: 填写 RustFS Secret Key
  bucket-name: TODO: 填写存储桶名称
```

### 3. 运行项目

#### 开发环境运行

```bash
mvn spring-boot:run
```

#### 打包构建

```bash
mvn clean package
```

#### 运行打包后的 Jar

```bash
java -jar target/WGDocument-0.0.1.jar
```

## 配置项说明

### 数据库配置

| 配置项                            | 说明                 | 默认值                                    |
| :----------------------------- | :----------------- | :------------------------------------- |
| `spring.datasource.url`        | MySQL 数据库连接地址      | jdbc:mysql://localhost:3306/mydocument |
| `spring.datasource.username`   | MySQL 用户名          | TODO                                   |
| `spring.datasource.password`   | MySQL 密码           | TODO                                   |
| `pgvector.datasource.url`      | PostgreSQL 数据库连接地址 | jdbc:postgresql://localhost:5432/wgd   |
| `pgvector.datasource.username` | PostgreSQL 用户名     | TODO                                   |
| `pgvector.datasource.password` | PostgreSQL 密码      | TODO                                   |

### AI 配置

| 配置项                                            | 说明                    | 默认值       |
| :--------------------------------------------- | :-------------------- | :-------- |
| `spring.ai.dashscope.api-key`                  | 阿里云 DashScope API Key | TODO      |
| `spring.ai.dashscope.chat.options.model`       | 模型名称                  | qwen-plus |
| `spring.ai.dashscope.chat.options.temperature` | 温度参数                  | 0.7       |
| `spring.ai.dashscope.chat.options.max-tokens`  | 最大 Token 数            | 1024      |

### 服务配置

| 配置项                                         | 说明           | 默认值   |
| :------------------------------------------ | :----------- | :---- |
| `server.port`                               | 服务端口         | 8080  |
| `server.servlet.session.timeout`            | Session 超时时间 | 1800s |
| `spring.servlet.multipart.max-file-size`    | 单个文件最大上传大小   | 300MB |
| `spring.servlet.multipart.max-request-size` | 请求最大大小       | 300MB |

### 日志配置

| 配置项                                           | 说明      | 默认值                 |
| :-------------------------------------------- | :------ | :------------------ |
| `logging.level.root`                          | 根日志级别   | INFO                |
| `logging.level.fun.wgfun.wgdocument`          | 应用日志级别  | INFO                |
| `logging.file.name`                           | 日志文件路径  | logs/wgdocument.log |
| `logging.logback.rollingpolicy.max-file-size` | 单文件最大大小 | 10MB                |
| `logging.logback.rollingpolicy.max-history`   | 保留天数    | 7                   |

## 项目结构

```
src/main/java/fun/wgfun/wgdocument/
├── WgDocumentApplication.java    # 启动类
├── annotation/                   # 自定义注解
├── aspect/                       # AOP 切面
├── common/                       # 通用工具类和响应封装
├── config/                       # 配置类
├── constant/                     # 常量定义
├── controller/                   # REST API 控制层
├── datasource/                   # 数据源管理
├── exception/                    # 异常处理
├── interceptor/                  # 拦截器
├── job/                          # 定时任务
├── manager/                      # 业务管理器
├── mapper/                       # MyBatis Mapper
├── model/                        # 数据模型
│   ├── dto/                      # 数据传输对象
│   ├── entity/                   # 数据库实体
│   ├── enums/                    # 枚举类型
│   └── vo/                       # 视图对象
├── service/                      # 业务逻辑层
│   └── impl/                     # 业务实现
└── util/                         # 工具类

src/main/resources/
├── mapper/                       # MyBatis XML 映射文件
└── application.yaml              # 应用配置
```

## API 文档

启动服务后，访问以下地址查看 API 文档：

- Swagger UI: <http://localhost:8080/swagger-ui.html>
- OpenAPI JSON: <http://localhost:8080/v3/api-docs>

## 核心功能

- 用户管理（注册、登录、权限）
- 文档上传与解析
- 文档问答（基于 AI）
- 向量搜索
- 知识库管理
- 数据统计与分析
- 通知管理
- 用户签到与配额管理
