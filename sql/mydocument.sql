SET NAMES utf8mb4;
SET FOREIGN_KEY_CHECKS = 0;

-- ----------------------------
-- 1. 用户表
-- ----------------------------
DROP TABLE IF EXISTS `user`;
CREATE TABLE `user` (
                        `id` bigint NOT NULL AUTO_INCREMENT                 COMMENT 'id',
                        `userName` varchar(256)                             NULL COMMENT '用户昵称',
                        `userAccount` varchar(256)                          NULL COMMENT '账号',
                        `avatarUrl` varchar(1024)                           NULL COMMENT '用户头像',
                        `gender` tinyint                                    NULL COMMENT '性别',
                        `userPassword` varchar(512)                         NOT NULL COMMENT '密码',
                        `userStatus` int DEFAULT '0'                        NULL COMMENT '状态 0-正常',
                        `createTime` datetime DEFAULT CURRENT_TIMESTAMP     NULL COMMENT '创建时间',
                        `updateTime` datetime DEFAULT CURRENT_TIMESTAMP     NULL ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
                        `isDelete` tinyint  DEFAULT '0'                     NOT NULL COMMENT '是否删除',
                        `userRole` tinyint DEFAULT '1'                      NULL COMMENT '用户角色 0-管理员 1-普通用户 2-VIP 3-被封禁',
                        UNIQUE KEY `uk_user_account` (`userAccount`),
                        PRIMARY KEY (`id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='用户表';

-- ----------------------------
-- 2. 文档元数据表
-- 存储上传文件的原始信息、解析状态和AI摘要
-- ----------------------------
DROP TABLE IF EXISTS `document`;
CREATE TABLE `document` (
                            `id` bigint NOT NULL AUTO_INCREMENT                 COMMENT 'id',
                            `userId` bigint                                     NOT NULL COMMENT '上传用户ID',
                            `categoryId` bigint                                NULL COMMENT '文档分类ID',
                            `fileName` varchar(256)                             NOT NULL COMMENT '原始文件名',
                            `title` varchar(256)                                NOT NULL COMMENT '文档标题',
                            `filePath` varchar(1024)                            NOT NULL COMMENT '文件存储路径 (OSS/本地)',
                            `fileSize` bigint                                   NOT NULL COMMENT '文件大小 (字节)',
                            `fileType` varchar(64)                              NOT NULL COMMENT '文件类型 (pdf, docx, txt, md)',
                            `parseStatus` tinyint DEFAULT '0'                   NOT NULL COMMENT '解析状态 0-上传中 1-解析中 2-完成 3-失败',
                            `wordCount` int DEFAULT '0'                         NULL COMMENT '文档总字数',
                            `content` longtext                                  NULL COMMENT '文档内容',
                            `summary` text                                      NULL COMMENT 'AI生成的文档摘要',
                            `tags` varchar(512)                                 NULL COMMENT '自动提取的标签 (逗号分隔)',
                            `errorMessage` varchar(1024)                        NULL COMMENT '解析失败时的错误信息',
                            `createTime` datetime DEFAULT CURRENT_TIMESTAMP     NULL COMMENT '创建时间',
                            `updateTime` datetime DEFAULT CURRENT_TIMESTAMP     NULL ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
                            `isDelete` tinyint DEFAULT '0'                      NOT NULL COMMENT '是否删除',
                            PRIMARY KEY (`id`),
                            KEY `idx_user_id` (`userId`),
                            KEY `idx_parseStatus` (`parseStatus`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='文档元数据表';

-- ----------------------------
-- 3. AI 对话记录表
-- 存储用户与AI关于文档的问答历史
-- ----------------------------
DROP TABLE IF EXISTS `chat_record`;
CREATE TABLE `chat_record` (
                               `id` bigint NOT NULL AUTO_INCREMENT                 COMMENT 'id',
                               `userId` bigint                                     NOT NULL COMMENT '用户ID',
                               `documentId` bigint                                 NULL COMMENT '关联文档ID (若为通用聊天则为NULL)',
                               `sessionId` varchar(64)                             NULL COMMENT '会话ID (用于多轮对话上下文)',
                               `question` text                                     NOT NULL COMMENT '用户提问',
                               `answer` text                                       NULL COMMENT 'AI回答',
                               `sourceChunks` text                                 NULL COMMENT '参考的文档片段ID列表 (JSON格式)',
                               `modelType` varchar(64) DEFAULT 'default'           NULL COMMENT '使用的模型类型',
                               `tokenUsage` int DEFAULT '0'                        NULL COMMENT '消耗Token数',
                               `createTime` datetime DEFAULT CURRENT_TIMESTAMP     NULL COMMENT '创建时间',
                               `updateTime` datetime DEFAULT CURRENT_TIMESTAMP     NULL ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
                               `isDelete` tinyint DEFAULT '0'                      NOT NULL COMMENT '是否删除',
                               PRIMARY KEY (`id`),
                               KEY `idx_userId` (`userId`),
                               KEY `idx_documentId` (`documentId`),
                               KEY `idx_sessionId` (`sessionId`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='AI对话记录表';

-- ----------------------------
-- 4. 关键信息提取结果表
-- 存储从文档中结构化提取的特定字段 (如合同金额、日期等)
-- ----------------------------
DROP TABLE IF EXISTS `extracted_info`;
CREATE TABLE `extracted_info` (
                                  `id` bigint NOT NULL AUTO_INCREMENT                 COMMENT 'id',
                                  `documentId` bigint                                 NOT NULL COMMENT '关联文档ID',
                                  `userId` bigint                                     NOT NULL COMMENT '用户ID',
                                  `fieldName` varchar(128)                            NOT NULL COMMENT '提取字段名 (如: contractAmount)',
                                  `fieldValue` text                                   NOT NULL COMMENT '提取的值',
                                  `confidence` decimal(5,2) DEFAULT '0.00'            NULL COMMENT 'AI置信度 (0-100)',
                                  `originalText` text                                 NULL COMMENT '原文片段',
                                  `createTime` datetime DEFAULT CURRENT_TIMESTAMP     NULL COMMENT '创建时间',
                                  `updateTime` datetime DEFAULT CURRENT_TIMESTAMP     NULL ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
                                  `isDelete` tinyint DEFAULT '0'                      NOT NULL COMMENT '是否删除',
                                  PRIMARY KEY (`id`),
                                  KEY `idx_documentId` (`documentId`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='关键信息提取结果表';

-- ----------------------------
-- 5. 用户接口配额表
-- 控制不同角色用户的AI调用次数限制
-- ----------------------------
DROP TABLE IF EXISTS `user_quota`;
CREATE TABLE `user_quota` (
                              `id` bigint NOT NULL AUTO_INCREMENT                 COMMENT 'id',
                              `userId` bigint                                     NOT NULL COMMENT '用户ID',
                              `totalQuota` int DEFAULT '0'                        NOT NULL COMMENT '总配额次数',
                              `usedQuota` int DEFAULT '0'                         NOT NULL COMMENT '已使用次数',
                              `remainingQuota` int DEFAULT '0'                    NOT NULL COMMENT '剩余可用次数',
                              `resetTime` datetime                                NULL COMMENT '配额重置时间',
                              `createTime` datetime DEFAULT CURRENT_TIMESTAMP     NULL COMMENT '创建时间',
                              `updateTime` datetime DEFAULT CURRENT_TIMESTAMP     NULL ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
                              `isDelete` tinyint DEFAULT '0'                      NOT NULL COMMENT '是否删除',
                              UNIQUE KEY `uk_userId` (`userId`),
                              PRIMARY KEY (`id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='用户接口配额表';

-- ----------------------------
-- 6. 系统公告表
-- 发布系统通知或更新日志
-- ----------------------------
DROP TABLE IF EXISTS `notice`;
CREATE TABLE `notice` (
                          `id` bigint NOT NULL AUTO_INCREMENT                 COMMENT 'id',
                          `title` varchar(256)                                NOT NULL COMMENT '公告标题',
                          `content` text                                      NOT NULL COMMENT '公告内容',
                          `publisherId` bigint                                NOT NULL COMMENT '发布者ID (管理员)',
                          `status` tinyint DEFAULT '1'                        NOT NULL COMMENT '状态 0-下架 1-上架',
                          `priority` int DEFAULT '0'                          NULL COMMENT '优先级 (数字越大越靠前)',
                          `createTime` datetime DEFAULT CURRENT_TIMESTAMP     NULL COMMENT '创建时间',
                          `updateTime` datetime DEFAULT CURRENT_TIMESTAMP     NULL ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
                          `isDelete` tinyint DEFAULT '0'                      NOT NULL COMMENT '是否删除',
                          PRIMARY KEY (`id`),
                          KEY `idx_status` (`status`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='系统公告表';

-- ----------------------------
-- 7. 文档分类表
-- 存储用户创建的文档分类
-- ----------------------------
DROP TABLE IF EXISTS `document_category`;
CREATE TABLE `document_category` (
                                      `id` bigint NOT NULL AUTO_INCREMENT                 COMMENT '主键',
                                      `categoryName` varchar(256)                         NOT NULL COMMENT '分类名称',
                                      `parentId` bigint DEFAULT '0'                       NOT NULL COMMENT '父分类ID (0表示根分类)',
                                      `description` varchar(512)                           NULL COMMENT '分类描述',
                                      `userId` bigint                                     NOT NULL COMMENT '创建用户ID',
                                      `sortOrder` int DEFAULT '0'                         NOT NULL COMMENT '分类顺序',
                                      `createTime` datetime DEFAULT CURRENT_TIMESTAMP     NULL COMMENT '创建时间',
                                      `updateTime` datetime DEFAULT CURRENT_TIMESTAMP     NULL ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
                                      `isDelete` tinyint DEFAULT '0'                      NOT NULL COMMENT '是否删除',
                                      PRIMARY KEY (`id`),
                                      KEY `idx_userId` (`userId`),
                                      KEY `idx_parentId` (`parentId`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='文档分类表';

-- ----------------------------
-- 8. 知识库表
-- 存储知识库的基本信息
-- ----------------------------
DROP TABLE IF EXISTS `knowledge_base`;
CREATE TABLE `knowledge_base` (
    `id` bigint NOT NULL AUTO_INCREMENT                 COMMENT 'id',
    `name` varchar(256)                                 NOT NULL COMMENT '知识库名称',
    `description` varchar(1024)                          NULL COMMENT '知识库描述',
    `userId` bigint                                     NOT NULL COMMENT '创建用户ID',
    `status` tinyint DEFAULT '0'                        NOT NULL COMMENT '知识库状态：0-正常，1-停用',
    `documentCount` int DEFAULT '0'                     NOT NULL COMMENT '文档数量',
    `createTime` datetime DEFAULT CURRENT_TIMESTAMP     NULL COMMENT '创建时间',
    `updateTime` datetime DEFAULT CURRENT_TIMESTAMP     NULL ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    `isDelete` tinyint DEFAULT '0'                      NOT NULL COMMENT '是否删除',
    PRIMARY KEY (`id`),
    KEY `idx_userId` (`userId`),
    KEY `idx_status` (`status`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='知识库表';

-- ----------------------------
-- 9. 知识库-文档关联表
-- 存储知识库与文档的多对多关系
-- ----------------------------
DROP TABLE IF EXISTS `knowledge_base_document`;
CREATE TABLE `knowledge_base_document` (
    `id` bigint NOT NULL AUTO_INCREMENT                 COMMENT 'id',
    `knowledgeBaseId` bigint                         NOT NULL COMMENT '知识库ID',
    `documentId` bigint                               NOT NULL COMMENT '文档ID',
    `createTime` datetime DEFAULT CURRENT_TIMESTAMP     NULL COMMENT '添加时间',
    `isDelete` tinyint DEFAULT '0'                      NOT NULL COMMENT '是否删除',
    PRIMARY KEY (`id`),
    UNIQUE KEY `uk_knowledgeBaseDocument` (`knowledgeBaseId`, `documentId`),
    KEY `idx_knowledgeBaseId` (`knowledgeBaseId`),
    KEY `idx_documentId` (`documentId`),
    CONSTRAINT `fk_knowledge_base` FOREIGN KEY (`knowledgeBaseId`) REFERENCES `knowledge_base` (`id`) ON DELETE CASCADE,
    CONSTRAINT `fk_document` FOREIGN KEY (`documentId`) REFERENCES `document` (`id`) ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='知识库-文档关联表';


-- ----------------------------
-- 10. 用户签到记录表
-- 存储用户每日的签到记录
-- ----------------------------
DROP TABLE IF EXISTS `user_checkin`;
CREATE TABLE `user_checkin` (
    `id` bigint NOT NULL AUTO_INCREMENT                 COMMENT 'id',
    `userId` bigint                                     NOT NULL COMMENT '用户ID',
    `checkinDate` varchar(32)                           NOT NULL COMMENT '签到日期（YYYY-MM-DD格式）',
    `rewardQuota` int DEFAULT '0'                       NULL COMMENT '赠送配额数量',
    `createTime` datetime DEFAULT CURRENT_TIMESTAMP     NULL COMMENT '创建时间',
    `updateTime` datetime DEFAULT CURRENT_TIMESTAMP     NULL ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    `isDelete` tinyint DEFAULT '0'                      NOT NULL COMMENT '是否删除',
    PRIMARY KEY (`id`),
    UNIQUE KEY `uk_userCheckinDate` (`userId`, `checkinDate`),
    KEY `idx_checkinDate` (`checkinDate`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='用户签到记录表';

-- ----------------------------
-- 11. BI 统计表
-- 存储系统每日的综合统计
-- ----------------------------
DROP TABLE IF EXISTS `bi_statistics`;
CREATE TABLE `bi_statistics` (
    `id` bigint NOT NULL AUTO_INCREMENT                 COMMENT 'id',
    `statDate` datetime                                 NOT NULL COMMENT '统计日期',
    `totalUsers` int DEFAULT '0'                        NULL COMMENT '累计用户数',
    `newUsers` int DEFAULT '0'                          NULL COMMENT '新增用户数',
    `activeUsers` int DEFAULT '0'                       NULL COMMENT '活跃用户数',
    `totalDocuments` int DEFAULT '0'                    NULL COMMENT '累计文档数',
    `newDocuments` int DEFAULT '0'                      NULL COMMENT '新增文档数',
    `totalQuestions` int DEFAULT '0'                    NULL COMMENT '累计问答数',
    `newQuestions` int DEFAULT '0'                      NULL COMMENT '新增问答数',
    `totalQuotaUsage` bigint DEFAULT '0'                NULL COMMENT '累计配额消耗次数',
    `newQuotaUsage` bigint DEFAULT '0'                  NULL COMMENT '新增配额消耗次数',
    `totalTokens` bigint DEFAULT '0'                    NULL COMMENT '累计Token消耗',
    `newTokens` bigint DEFAULT '0'                      NULL COMMENT '新增Token消耗',
    `totalExtractions` int DEFAULT '0'                 NULL COMMENT '累计信息提取次数',
    `newExtractions` int DEFAULT '0'                    NULL COMMENT '新增信息提取次数',
    `avgParseTime` decimal(10,2)                       NULL COMMENT '平均解析时长 (秒)',
    `successRate` decimal(5,2)                          NULL COMMENT '解析成功率 (%)',
    `createTime` datetime DEFAULT CURRENT_TIMESTAMP     NULL COMMENT '创建时间',
    `updateTime` datetime DEFAULT CURRENT_TIMESTAMP     NULL ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    `isDelete` tinyint DEFAULT '0'                      NOT NULL COMMENT '是否删除',
    PRIMARY KEY (`id`),
    UNIQUE KEY `uk_statDate` (`statDate`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='BI统计表';


