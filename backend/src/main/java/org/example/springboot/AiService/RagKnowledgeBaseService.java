package org.example.springboot.AiService;

import cn.hutool.core.util.StrUtil;
import cn.hutool.json.JSONArray;
import cn.hutool.json.JSONObject;
import cn.hutool.json.JSONUtil;
import lombok.extern.slf4j.Slf4j;
import org.example.springboot.DTO.response.RagDocumentDTO;
import org.example.springboot.exception.BusinessException;
import org.springframework.ai.document.Document;
import org.springframework.ai.reader.pdf.PagePdfDocumentReader;
import org.springframework.ai.transformer.splitter.TokenTextSplitter;
import org.springframework.ai.vectorstore.SimpleVectorStore;
import org.springframework.ai.vectorstore.VectorStore;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.io.FileSystemResource;
import org.springframework.core.io.Resource;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import java.io.BufferedReader;
import java.io.File;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * RAG知识库文档管理服务
 *
 * <p>职责：
 * <ul>
 *     <li>管理员手动上传PDF文档，切分并向量化后追加到向量库（持久化到 vector_store.json）</li>
 *     <li>列出内置默认文档与手动上传文档</li>
 *     <li>删除手动上传文档（同步从向量库移除）</li>
 *     <li>恢复默认知识库（移除全部上传文档，仅保留内置默认文档）</li>
 * </ul>
 * 内置默认文档位于 {@code app.rag.pdf-path}，上传文档位于 {@code app.rag.upload-path}。
 */
@Slf4j
@Service
public class RagKnowledgeBaseService {

    /** 上传文档元数据清单文件（记录每个文档切分出的片段ID，用于删除时精确移除向量） */
    private static final String MANIFEST_PATH = "./rag_documents.json";

    @jakarta.annotation.Resource
    private VectorStore vectorStore;

    @Value("${spring.ai.openai.vectorstore.simple.store-file:./vector_store.json}")
    private String vectorStorePath;

    @Value("${app.rag.pdf-path:./data/psychology}")
    private String builtinPath;

    @Value("${app.rag.upload-path:./data/rag-uploads}")
    private String uploadPath;

    /** 内置文档片段数缓存（文件名 → 片段数），避免每次列表请求都重新解析大文件 */
    private Map<String, Integer> builtinChunkCountCache;

    /**
     * 查询知识库文档列表（内置默认文档 + 手动上传文档）
     */
    public List<RagDocumentDTO> listDocuments() {
        List<RagDocumentDTO> result = new ArrayList<>();

        // 1. 内置默认文档
        File builtinDir = new File(builtinPath);
        File[] builtinFiles = builtinDir.listFiles((dir, name) -> name.toLowerCase().endsWith(".pdf"));
        if (builtinFiles != null) {
            // 内置文档的片段数从向量库中按文件名统计（向量库按文件重建时才会变化）
            Map<String, Integer> builtinChunkCounts = countBuiltinChunks();
            // 按文件名开头的数字排序（1、2、3…），无数字前缀的排在最后
            Arrays.sort(builtinFiles, (a, b) -> {
                int na = extractLeadingNumber(a.getName());
                int nb = extractLeadingNumber(b.getName());
                return na != nb ? Integer.compare(na, nb) : a.getName().compareTo(b.getName());
            });
            for (File file : builtinFiles) {
                RagDocumentDTO dto = new RagDocumentDTO();
                dto.setId("builtin:" + file.getName());
                dto.setFileName(file.getName());
                dto.setSource("BUILTIN");
                dto.setSourceText("内置默认");
                dto.setChunkCount(builtinChunkCounts.getOrDefault(file.getName(), 0));
                dto.setSize(file.length());
                dto.setUploadTime(file.lastModified());
                dto.setDeletable(false);
                result.add(dto);
            }
        }

        // 2. 手动上传文档
        JSONArray manifest = readManifest();
        for (Object item : manifest) {
            JSONObject entry = (JSONObject) item;
            File file = new File(entry.getStr("storedPath", ""));
            result.add(toDTO(entry, file.exists() ? file.length() : 0L));
        }

        return result;
    }

    /**
     * 上传PDF文档并追加到RAG知识库
     *
     * @param file 上传的PDF文件
     * @return 上传后的文档信息
     */
    public RagDocumentDTO uploadDocument(MultipartFile file) {
        if (file == null || file.isEmpty()) {
            throw new BusinessException("上传文件不能为空");
        }
        String originalName = file.getOriginalFilename();
        if (StrUtil.isBlank(originalName) || !originalName.toLowerCase().endsWith(".pdf")) {
            throw new BusinessException("仅支持上传 PDF 格式的文档");
        }

        try {
            Path uploadDir = Paths.get(uploadPath).toAbsolutePath().normalize();
            if (!Files.exists(uploadDir)) {
                Files.createDirectories(uploadDir);
            }
            String storedName = System.currentTimeMillis() + ".pdf";
            Path targetPath = uploadDir.resolve(storedName);
            file.transferTo(targetPath.toFile());

            // 读取、切分、向量化
            Resource resource = new FileSystemResource(targetPath.toFile());
            PagePdfDocumentReader reader = new PagePdfDocumentReader(resource);
            List<Document> documents = reader.get();
            TokenTextSplitter splitter = new TokenTextSplitter();
            List<Document> splitDocuments = splitter.apply(documents);

            if (splitDocuments.isEmpty()) {
                Files.deleteIfExists(targetPath);
                throw new BusinessException("未能从该PDF中解析出有效内容");
            }

            vectorStore.add(splitDocuments);
            saveVectorStore();

            List<String> chunkIds = splitDocuments.stream().map(Document::getId).toList();

            JSONObject entry = new JSONObject();
            entry.set("id", UUID.randomUUID().toString());
            entry.set("fileName", originalName);
            entry.set("storedPath", targetPath.toString());
            entry.set("chunkCount", splitDocuments.size());
            entry.set("chunkIds", chunkIds);
            entry.set("uploadTime", System.currentTimeMillis());

            JSONArray manifest = readManifest();
            manifest.add(entry);
            writeManifest(manifest);

            log.info("RAG知识库文档上传成功：{}，切分片段数：{}", originalName, splitDocuments.size());
            return toDTO(entry, file.getSize());

        } catch (BusinessException e) {
            throw e;
        } catch (Exception e) {
            log.error("RAG知识库文档上传失败：{}", e.getMessage(), e);
            throw new BusinessException("RAG知识库文档上传失败：" + e.getMessage());
        }
    }

    /**
     * 删除手动上传的文档（同时从向量库中移除其片段）
     *
     * @param id 文档ID
     */
    public void deleteDocument(String id) {
        JSONArray manifest = readManifest();
        JSONObject target = null;
        for (Object item : manifest) {
            JSONObject entry = (JSONObject) item;
            if (id != null && id.equals(entry.getStr("id"))) {
                target = entry;
                break;
            }
        }
        if (target == null) {
            throw new BusinessException("文档不存在或不可删除");
        }

        removeVectorsAndFile(target);
        saveVectorStore();

        manifest.remove(target);
        writeManifest(manifest);
        log.info("RAG知识库文档已删除：id={}", id);
    }

    /**
     * 恢复默认知识库：移除全部手动上传文档，仅保留内置默认文档
     *
     * @return 被移除的文档数量
     */
    public int resetToDefault() {
        JSONArray manifest = readManifest();
        int count = manifest.size();
        for (Object item : manifest) {
            removeVectorsAndFile((JSONObject) item);
        }
        if (count > 0) {
            saveVectorStore();
        }
        writeManifest(new JSONArray());
        log.info("RAG知识库已恢复默认，移除上传文档 {} 个", count);
        return count;
    }

    // ==================== 私有辅助方法 ====================

    private void removeVectorsAndFile(JSONObject entry) {
        List<String> chunkIds = JSONUtil.toList(entry.getJSONArray("chunkIds"), String.class);
        if (chunkIds != null && !chunkIds.isEmpty()) {
            vectorStore.delete(chunkIds);
        }
        String storedPath = entry.getStr("storedPath");
        if (StrUtil.isNotBlank(storedPath)) {
            try {
                Files.deleteIfExists(Paths.get(storedPath));
            } catch (Exception e) {
                log.warn("删除上传文档文件失败：{}，错误：{}", storedPath, e.getMessage());
            }
        }
    }

    private void saveVectorStore() {
        if (vectorStore instanceof SimpleVectorStore simpleStore) {
            simpleStore.save(new File(vectorStorePath));
            log.info("向量数据库已保存到文件：{}", vectorStorePath);
        }
    }

    private RagDocumentDTO toDTO(JSONObject entry, long size) {
        RagDocumentDTO dto = new RagDocumentDTO();
        dto.setId(entry.getStr("id"));
        dto.setFileName(entry.getStr("fileName"));
        dto.setSource("UPLOAD");
        dto.setSourceText("手动上传");
        dto.setChunkCount(entry.getInt("chunkCount"));
        dto.setUploadTime(entry.getLong("uploadTime"));
        dto.setSize(size);
        dto.setDeletable(true);
        return dto;
    }

    /**
     * 提取文件名开头的数字（如 "1抑郁症…" → 1），用于内置文档排序；无数字前缀返回 Integer.MAX_VALUE
     */
    private int extractLeadingNumber(String fileName) {
        int i = 0;
        while (i < fileName.length() && Character.isDigit(fileName.charAt(i))) {
            i++;
        }
        if (i == 0) {
            return Integer.MAX_VALUE;
        }
        try {
            return Integer.parseInt(fileName.substring(0, i));
        } catch (NumberFormatException e) {
            return Integer.MAX_VALUE;
        }
    }

    /**
     * 统计内置默认文档的片段数：扫描 {@code vector_store.json}，按每条向量 metadata 中的
     * {@code file_name} 分组计数。结果缓存，避免每次列表请求都重新解析整个向量库文件。
     *
     * @return 文件名 → 片段数 的映射
     */
    private Map<String, Integer> countBuiltinChunks() {
        if (builtinChunkCountCache != null) {
            return builtinChunkCountCache;
        }
        Map<String, Integer> counts = new HashMap<>();
        File storeFile = new File(vectorStorePath);
        if (storeFile.exists()) {
            // 向量库为 JSON 文本，每条向量的 metadata 中 file_name 独占一行，按行匹配即可，无需整体解析（避免加载海量 embedding）
            Pattern fileLinePattern = Pattern.compile("^\\s*\"file_name\"\\s*:\\s*\"(.*)\"\\s*,?\\s*$");
            try (BufferedReader reader = Files.newBufferedReader(storeFile.toPath(), StandardCharsets.UTF_8)) {
                String line;
                while ((line = reader.readLine()) != null) {
                    Matcher matcher = fileLinePattern.matcher(line);
                    if (matcher.matches()) {
                        counts.merge(matcher.group(1), 1, Integer::sum);
                    }
                }
            } catch (Exception e) {
                log.warn("统计内置文档片段数失败：{}", e.getMessage());
            }
        }
        builtinChunkCountCache = counts;
        return counts;
    }

    private JSONArray readManifest() {
        File file = new File(MANIFEST_PATH);
        if (!file.exists()) {
            return new JSONArray();
        }
        try {
            String content = Files.readString(file.toPath(), StandardCharsets.UTF_8);
            if (StrUtil.isBlank(content)) {
                return new JSONArray();
            }
            return JSONUtil.parseArray(content);
        } catch (Exception e) {
            log.error("读取RAG文档清单失败：{}", e.getMessage(), e);
            return new JSONArray();
        }
    }

    private void writeManifest(JSONArray manifest) {
        try {
            Files.writeString(new File(MANIFEST_PATH).toPath(), manifest.toStringPretty(), StandardCharsets.UTF_8);
        } catch (Exception e) {
            log.error("保存RAG文档清单失败：{}", e.getMessage(), e);
        }
    }
}
