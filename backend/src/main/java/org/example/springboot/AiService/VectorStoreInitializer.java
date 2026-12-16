package org.example.springboot.AiService;

import jakarta.annotation.PostConstruct;
import lombok.extern.slf4j.Slf4j;
import org.springframework.ai.document.Document;
import org.springframework.ai.reader.pdf.PagePdfDocumentReader;
import org.springframework.ai.transformer.splitter.TokenTextSplitter;
import org.springframework.ai.vectorstore.SimpleVectorStore;
import org.springframework.ai.vectorstore.VectorStore;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.io.FileSystemResource;
import org.springframework.core.io.Resource;
import org.springframework.stereotype.Component;

import java.io.BufferedReader;
import java.io.File;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

@Slf4j
@Component
public class VectorStoreInitializer {

    @Autowired
    private VectorStore vectorStore;

    @Autowired
    private OcrPdfReader ocrPdfReader;

    @Value("${spring.ai.openai.vectorstore.simple.store-file:./vector_store.json}")
    private String vectorStorePath;

    @Value("${app.rag.pdf-path:./data/psychology}")
    private String pdfPath;

    /**
     * 单线程后台执行器：向量库的构建/补齐（含耗时的 OCR）在后台串行执行，避免阻塞应用启动。
     * 使用守护线程，应用关闭时自动结束。
     */
    private final ExecutorService initExecutor = Executors.newSingleThreadExecutor(r -> {
        Thread thread = new Thread(r, "rag-vector-init");
        thread.setDaemon(true);
        return thread;
    });

    @PostConstruct
    public void init() {
        // 仅提交任务后立即返回，真正的构建/OCR 在后台线程执行，不阻塞应用启动
        log.info("提交向量数据库初始化任务（后台异步执行，不阻塞应用启动）...");
        initExecutor.submit(this::buildOrTopUp);
    }

    /**
     * 向量库构建/补齐主流程，在后台线程中执行（含 PDF 解析、OCR、向量化与持久化）。
     */
    private void buildOrTopUp() {
        try {
            // 若已存在持久化的向量库文件，跳过全量重建，但仍需补齐新增（或此前处理失败）的内置文档
            File storeFile = new File(vectorStorePath);
            if (storeFile.exists()) {
                log.info("检测到已存在的向量库文件 {}，跳过全量重建（如需全量重建，请先删除该文件）", vectorStorePath);
                topUpMissingBuiltinDocuments();
                return;
            }

            log.info("未检测到向量库文件，开始从内置默认文档构建向量数据库...");
            File pdfDir = new File(pdfPath);
            if (!pdfDir.exists()) {
                boolean created = pdfDir.mkdirs();
                log.info("创建知识库PDF目录: {}, 结果: {}", pdfPath, created);
                return;
            }

            File[] pdfFiles = pdfDir.listFiles((dir, name) -> name.toLowerCase().endsWith(".pdf"));
            if (pdfFiles == null || pdfFiles.length == 0) {
                log.warn("在目录 {} 下未找到PDF文件，跳过初始化", pdfPath);
                return;
            }

            log.info("在目录 {} 下找到 {} 个PDF文件，开始逐个向量化", pdfPath, pdfFiles.length);
            for (File pdfFile : pdfFiles) {
                addAndSaveIfPresent(pdfFile);
            }
            log.info("向量数据库初始化完成");
        } catch (Exception e) {
            log.error("向量数据库初始化失败", e);
        }
    }

    /**
     * 补齐尚未向量化的内置文档：读取向量库中已索引的文件名，仅处理缺失的内置PDF并追加到向量库。
     * <p>用于解决"向量库文件已存在时，后来新增（或此前处理失败）的内置文档不会被向量化"的问题。
     */
    private void topUpMissingBuiltinDocuments() {
        File pdfDir = new File(pdfPath);
        File[] pdfFiles = pdfDir.listFiles((dir, name) -> name.toLowerCase().endsWith(".pdf"));
        if (pdfFiles == null || pdfFiles.length == 0) {
            return;
        }
        Set<String> indexedFileNames = readIndexedFileNames();
        boolean anyAdded = false;
        for (File pdfFile : pdfFiles) {
            if (indexedFileNames.contains(pdfFile.getName())) {
                continue;
            }
            log.info("检测到尚未向量化的内置文档，开始处理: {}", pdfFile.getName());
            anyAdded |= addAndSaveIfPresent(pdfFile);
        }
        if (!anyAdded) {
            log.info("所有内置文档均已向量化，无需补齐");
        }
    }

    /**
     * 读取并切分单个 PDF，若非空则追加进向量库并立即持久化。
     * <p>逐个文档持久化可在长时间 OCR 过程中断后保留已完成进度，重启后只需继续处理未完成的文档。
     *
     * @return 是否向向量库追加了新的片段
     */
    private boolean addAndSaveIfPresent(File pdfFile) {
        List<Document> documents = readAndSplit(pdfFile);
        if (documents.isEmpty()) {
            return false;
        }
        vectorStore.add(documents);
        saveVectorStore();
        return true;
    }

    /**
     * 读取指定PDF并按 token 切分为文本片段，处理失败时记录日志并返回空列表
     */
    private List<Document> readAndSplit(File pdfFile) {
        try {
            log.info("正在读取PDF文件: {}", pdfFile.getName());
            Resource resource = new FileSystemResource(pdfFile);
            PagePdfDocumentReader reader = new PagePdfDocumentReader(resource);
            List<Document> documents = reader.get();

            // 扫描版PDF没有文字层，直接提取结果为空，此时改用OCR识别
            boolean hasText = documents.stream()
                    .anyMatch(doc -> doc.isText() && doc.getText() != null && !doc.getText().isBlank());
            if (!hasText) {
                log.info("文件 {} 未提取到文字层（扫描版PDF），改用OCR识别", pdfFile.getName());
                documents = ocrPdfReader.readPdf(pdfFile);
            }

            // 切分文本
            TokenTextSplitter splitter = new TokenTextSplitter();
            List<Document> splitDocuments = splitter.apply(documents);

            log.info("文件 {} 处理完成，切分为 {} 个片段", pdfFile.getName(), splitDocuments.size());
            return splitDocuments;
        } catch (Exception e) {
            log.error("处理文件 {} 失败: {}", pdfFile.getName(), e.getMessage(), e);
            return List.of();
        }
    }

    /**
     * 读取向量库文件中已索引的内置文档文件名（按每条向量 metadata 中的 file_name 去重）
     */
    private Set<String> readIndexedFileNames() {
        Set<String> names = new HashSet<>();
        File storeFile = new File(vectorStorePath);
        if (!storeFile.exists()) {
            return names;
        }
        Pattern fileLinePattern = Pattern.compile("^\\s*\"file_name\"\\s*:\\s*\"(.*)\"\\s*,?\\s*$");
        try (BufferedReader reader = Files.newBufferedReader(storeFile.toPath(), StandardCharsets.UTF_8)) {
            String line;
            while ((line = reader.readLine()) != null) {
                Matcher matcher = fileLinePattern.matcher(line);
                if (matcher.matches()) {
                    names.add(matcher.group(1));
                }
            }
        } catch (Exception e) {
            log.warn("读取向量库已索引文件名失败: {}", e.getMessage());
        }
        return names;
    }

    private void saveVectorStore() {
        if (vectorStore instanceof SimpleVectorStore simpleStore) {
            simpleStore.save(new File(vectorStorePath));
            log.info("向量数据库已保存到文件: {}", vectorStorePath);
        }
    }
}
