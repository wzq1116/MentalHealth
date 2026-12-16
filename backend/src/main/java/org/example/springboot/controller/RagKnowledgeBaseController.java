package org.example.springboot.controller;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.extern.slf4j.Slf4j;
import org.example.springboot.AiService.RagKnowledgeBaseService;
import org.example.springboot.DTO.response.RagDocumentDTO;
import org.example.springboot.common.Result;
import org.example.springboot.exception.BusinessException;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import jakarta.annotation.Resource;
import java.util.List;

/**
 * RAG知识库管理控制器
 * 管理员可手动上传PDF文档到RAG知识库，内置默认文档保留、支持追加
 */
@Tag(name = "RAG知识库管理")
@RestController
@Slf4j
@RequestMapping("/rag")
public class RagKnowledgeBaseController {

    @Resource
    private RagKnowledgeBaseService ragKnowledgeBaseService;

    /**
     * 查询RAG知识库文档列表
     */
    @Operation(summary = "查询RAG知识库文档列表")
    @GetMapping("/documents")
    public Result<List<RagDocumentDTO>> listDocuments() {
        try {
            return Result.success(ragKnowledgeBaseService.listDocuments());
        } catch (Exception e) {
            log.error("查询RAG知识库文档列表失败：{}", e.getMessage(), e);
            return Result.error("查询RAG知识库文档列表失败：" + e.getMessage());
        }
    }

    /**
     * 上传RAG知识库文档（仅PDF）
     */
    @Operation(summary = "上传RAG知识库文档")
    @PostMapping("/documents")
    public Result<RagDocumentDTO> uploadDocument(@RequestParam("file") MultipartFile file) {
        try {
            return Result.success("上传成功", ragKnowledgeBaseService.uploadDocument(file));
        } catch (BusinessException e) {
            log.warn("上传RAG知识库文档失败：{}", e.getMessage());
            return Result.error(e.getMessage());
        } catch (Exception e) {
            log.error("上传RAG知识库文档失败：{}", e.getMessage(), e);
            return Result.error("上传RAG知识库文档失败：" + e.getMessage());
        }
    }

    /**
     * 删除RAG知识库文档（仅手动上传的文档）
     */
    @Operation(summary = "删除RAG知识库文档")
    @DeleteMapping("/documents/{id}")
    public Result<Void> deleteDocument(@PathVariable String id) {
        try {
            ragKnowledgeBaseService.deleteDocument(id);
            return Result.success();
        } catch (BusinessException e) {
            log.warn("删除RAG知识库文档失败：{}", e.getMessage());
            return Result.error(e.getMessage());
        } catch (Exception e) {
            log.error("删除RAG知识库文档失败：{}", e.getMessage(), e);
            return Result.error("删除RAG知识库文档失败：" + e.getMessage());
        }
    }

    /**
     * 恢复默认知识库（移除全部手动上传文档，仅保留内置默认文档）
     */
    @Operation(summary = "恢复默认知识库")
    @PostMapping("/reset")
    public Result<Integer> resetToDefault() {
        try {
            return Result.success("已恢复默认知识库", ragKnowledgeBaseService.resetToDefault());
        } catch (Exception e) {
            log.error("恢复默认知识库失败：{}", e.getMessage(), e);
            return Result.error("恢复默认知识库失败：" + e.getMessage());
        }
    }
}
