package org.example.springboot.AiService;

import com.benjaminwan.ocrlibrary.OcrResult;
import io.github.mymonstercat.Model;
import io.github.mymonstercat.ocr.InferenceEngine;
import io.github.mymonstercat.ocr.config.ParamConfig;
import lombok.extern.slf4j.Slf4j;
import org.apache.pdfbox.Loader;
import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.rendering.PDFRenderer;
import org.springframework.ai.document.Document;
import org.springframework.stereotype.Component;

import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.io.File;
import java.nio.file.Files;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * 基于 RapidOCR 的 PDF 文字识别组件，用于处理无文字层（扫描版）的 PDF。
 *
 * <p>原理：将 PDF 逐页渲染为图片后调用本地离线 OCR 引擎识别文字，
 * 再把每页识别结果封装成带有 {@code file_name} / {@code page_number} 元数据的 {@link Document}。
 */
@Slf4j
@Component
public class OcrPdfReader {

    /** 渲染 PDF 页面为图片时使用的 DPI，数值越大识别越准但越慢 */
    private static final float RENDER_DPI = 200f;

    private final ParamConfig paramConfig;
    private volatile InferenceEngine engine;

    public OcrPdfReader() {
        this.paramConfig = ParamConfig.getDefaultConfig();
        this.paramConfig.setDoAngle(true);
        this.paramConfig.setMostAngle(true);
    }

    /**
     * 延迟初始化 OCR 引擎，避免应用启动时就加载原生库与模型
     */
    private InferenceEngine getEngine() {
        if (engine == null) {
            synchronized (this) {
                if (engine == null) {
                    engine = InferenceEngine.getInstance(Model.ONNX_PPOCR_V3);
                }
            }
        }
        return engine;
    }

    /**
     * 逐页渲染 PDF 为图片并执行 OCR，将每页识别到的文字构造成一个 {@link Document}。
     *
     * @param pdfFile 待识别的 PDF 文件
     * @return 每页一个 Document（无文字的页面会被跳过）
     */
    public List<Document> readPdf(File pdfFile) {
        List<Document> documents = new ArrayList<>();
        try (PDDocument document = Loader.loadPDF(pdfFile)) {
            PDFRenderer renderer = new PDFRenderer(document);
            int pageCount = document.getNumberOfPages();
            log.info("开始OCR识别文件 {}，共 {} 页", pdfFile.getName(), pageCount);
            for (int i = 0; i < pageCount; i++) {
                String text = ocrPage(renderer, i);
                if (text != null && !text.isBlank()) {
                    Map<String, Object> metadata = new HashMap<>();
                    metadata.put("file_name", pdfFile.getName());
                    metadata.put("page_number", i + 1);
                    documents.add(new Document(text, metadata));
                }
                if ((i + 1) % 20 == 0) {
                    log.info("文件 {} OCR进度: {}/{} 页", pdfFile.getName(), i + 1, pageCount);
                }
            }
            log.info("文件 {} OCR完成，有效页数 {}/{}", pdfFile.getName(), documents.size(), pageCount);
        } catch (Exception e) {
            log.error("OCR处理文件 {} 失败: {}", pdfFile.getName(), e.getMessage(), e);
        }
        return documents;
    }

    /**
     * 渲染指定页为临时图片并调用 OCR 识别，返回该页文字
     */
    private String ocrPage(PDFRenderer renderer, int pageIndex) throws Exception {
        BufferedImage image = renderer.renderImageWithDPI(pageIndex, RENDER_DPI);
        File tempImage = File.createTempFile("ocr-page-", ".png");
        try {
            ImageIO.write(image, "png", tempImage);
            OcrResult result = getEngine().runOcr(tempImage.getAbsolutePath(), paramConfig);
            return result == null ? null : result.getStrRes();
        } finally {
            image.flush();
            Files.deleteIfExists(tempImage.toPath());
        }
    }
}
