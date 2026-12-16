package org.example.springboot.DTO.response;

import lombok.Data;

/**
 * RAG知识库文档响应DTO
 */
@Data
public class RagDocumentDTO {

    /** 文档唯一标识 */
    private String id;

    /** 文档名称 */
    private String fileName;

    /** 来源：BUILTIN-内置默认，UPLOAD-手动上传 */
    private String source;

    /** 来源中文描述 */
    private String sourceText;

    /** 切分片段数 */
    private Integer chunkCount;

    /** 文件大小（字节） */
    private Long size;

    /** 上传/文件时间（毫秒时间戳） */
    private Long uploadTime;

    /** 是否可删除（内置默认为false） */
    private boolean deletable;
}
