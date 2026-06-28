package com.errorbook.util;

import com.errorbook.vo.QuestionDetailVO;
import lombok.extern.slf4j.Slf4j;
import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.pdmodel.PDPage;
import org.apache.pdfbox.pdmodel.PDPageContentStream;
import org.apache.pdfbox.pdmodel.common.PDRectangle;
import org.apache.pdfbox.pdmodel.font.PDFont;
import org.apache.pdfbox.pdmodel.font.PDType0Font;
import org.apache.pdfbox.pdmodel.font.PDType1Font;
import org.apache.pdfbox.pdmodel.font.Standard14Fonts;
import org.apache.pdfbox.pdmodel.graphics.image.PDImageXObject;
import org.springframework.stereotype.Component;

import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.FileInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.util.List;

/**
 * PDF 导出工具（基于 Apache PDFBox 3.x）
 * <p>支持单题导出与批量合并导出，A4 排版，中文字体优先加载 Windows simhei.ttf。</p>
 */
@Slf4j
@Component
public class PdfExportUtil {

    private static final PDRectangle PAGE = PDRectangle.A4;
    private static final float MARGIN = 40f;
    private static final float TITLE_SIZE = 18f;
    private static final float BODY_SIZE = 12f;
    private static final float LINE_HEIGHT = 20f;

    /** 中文字体候选路径 */
    private static final String[] FONT_CANDIDATES = {
            "C:/Windows/Fonts/simhei.ttf",
            "C:/Windows/Fonts/simsun.ttf",
            "C:/Windows/Fonts/msyh.ttf",
            "C:/Windows/Fonts/Deng.ttf",
            "/usr/share/fonts/truetype/wqy/wqy-microhei.ttc",
            "/System/Library/Fonts/Supplemental/Songti.ttc"
    };

    /**
     * 导出单题 PDF
     *
     * @param vo          错题详情
     * @param imageBytes  错题图片字节（可为 null）
     * @return PDF 字节
     */
    public byte[] exportSingle(QuestionDetailVO vo, byte[] imageBytes) {
        try (PDDocument doc = new PDDocument();
             ByteArrayOutputStream baos = new ByteArrayOutputStream()) {
            PDFont font = loadChineseFont(doc);
            PDPage page = new PDPage(PAGE);
            doc.addPage(page);
            renderQuestion(doc, page, font, vo, imageBytes, true);
            doc.save(baos);
            return baos.toByteArray();
        } catch (IOException e) {
            throw new RuntimeException("导出单题 PDF 失败: " + e.getMessage(), e);
        }
    }

    /**
     * 批量导出 PDF（每题一页）
     *
     * @param list           错题详情列表
     * @param imageBytesList 与列表等长的图片字节列表（元素可为 null）
     * @return PDF 字节
     */
    public byte[] exportBatch(List<QuestionDetailVO> list, List<byte[]> imageBytesList) {
        try (PDDocument doc = new PDDocument();
             ByteArrayOutputStream baos = new ByteArrayOutputStream()) {
            PDFont font = loadChineseFont(doc);
            for (int i = 0; i < list.size(); i++) {
                QuestionDetailVO vo = list.get(i);
                byte[] img = (imageBytesList != null && i < imageBytesList.size()) ? imageBytesList.get(i) : null;
                PDPage page = new PDPage(PAGE);
                doc.addPage(page);
                renderQuestion(doc, page, font, vo, img, false);
            }
            doc.save(baos);
            return baos.toByteArray();
        } catch (IOException e) {
            throw new RuntimeException("批量导出 PDF 失败: " + e.getMessage(), e);
        }
    }

    /**
     * 渲染一道错题到指定页面
     */
    private void renderQuestion(PDDocument doc, PDPage page, PDFont font, QuestionDetailVO vo, byte[] imageBytes, boolean withTitle) throws IOException {
        try (PDPageContentStream cs = new PDPageContentStream(doc, page)) {
            float y = PAGE.getHeight() - MARGIN;
            if (withTitle) {
                cs.beginText();
                cs.setFont(font, TITLE_SIZE);
                cs.newLineAtOffset(MARGIN, y);
                cs.showText(safe(vo.getTitle(), "错题详情"));
                cs.endText();
                y -= LINE_HEIGHT * 1.5f;
            }
            // 错题图片
            if (imageBytes != null && imageBytes.length > 0) {
                try {
                    String ext = detectExt(imageBytes);
                    PDImageXObject img = PDImageXObject.createFromByteArray(doc, imageBytes, "question." + ext);
                    float maxW = PAGE.getWidth() - 2 * MARGIN;
                    float maxH = 220f;
                    float scale = Math.min(maxW / img.getWidth(), maxH / img.getHeight());
                    float drawW = img.getWidth() * scale;
                    float drawH = img.getHeight() * scale;
                    cs.drawImage(img, MARGIN, y - drawH, drawW, drawH);
                    y -= drawH + LINE_HEIGHT;
                } catch (Exception e) {
                    log.warn("嵌入错题图片失败: {}", e.getMessage());
                }
            }
            // 文本内容
            y = writeLine(cs, font, BODY_SIZE, MARGIN, y, "学科: " + safe(vo.getSubject(), "-") + "    错误类型: " + safe(vo.getErrorType(), "-"));
            y = writeLine(cs, font, BODY_SIZE, MARGIN, y, "OCR 题干: " + truncate(safe(vo.getOcrText(), "无"), 200));
            QuestionDetailVO.Analysis analysis = vo.getAnalysis();
            if (analysis != null) {
                y = writeLine(cs, font, BODY_SIZE, MARGIN, y, "知识点: " + safe(analysis.getKnowledge(), "-"));
                y = writeLine(cs, font, BODY_SIZE, MARGIN, y, "错误根源: " + safe(analysis.getErrorRootCause(), "-"));
                if (analysis.getSolveSteps() != null && !analysis.getSolveSteps().isEmpty()) {
                    y = writeLine(cs, font, BODY_SIZE, MARGIN, y, "解题步骤:");
                    for (int i = 0; i < analysis.getSolveSteps().size(); i++) {
                        y = writeLine(cs, font, BODY_SIZE, MARGIN + 20, y, (i + 1) + ". " + analysis.getSolveSteps().get(i));
                    }
                }
                y = writeLine(cs, font, BODY_SIZE, MARGIN, y, "易错提醒: " + safe(analysis.getTip(), "-"));
                y = writeLine(cs, font, BODY_SIZE, MARGIN, y, "AI模型: " + safe(analysis.getModelUsed(), "-"));
            }
            y = writeLine(cs, font, BODY_SIZE, MARGIN, y, "备注: " + safe(vo.getRemark(), "无"));
        }
    }

    /**
     * 写一行文本，超出自动换行，返回下一行起始 y
     */
    private float writeLine(PDPageContentStream cs, PDFont font, float size, float x, float y, String text) throws IOException {
        if (y < MARGIN) {
            return y;
        }
        String content = safe(text, "");
        float maxWidth = PAGE.getWidth() - 2 * MARGIN;
        List<String> lines = wrapText(font, size, content, maxWidth);
        for (String line : lines) {
            if (y < MARGIN) {
                break;
            }
            cs.beginText();
            cs.setFont(font, size);
            cs.newLineAtOffset(x, y);
            cs.showText(line);
            cs.endText();
            y -= LINE_HEIGHT;
        }
        return y;
    }

    /**
     * 简单按字符宽度换行（中文按 1 字宽计算，近似 size）
     */
    private List<String> wrapText(PDFont font, float size, String text, float maxWidth) throws IOException {
        java.util.List<String> result = new java.util.ArrayList<>();
        if (text == null || text.isEmpty()) {
            result.add("");
            return result;
        }
        StringBuilder line = new StringBuilder();
        for (int i = 0; i < text.length(); i++) {
            line.append(text.charAt(i));
            try {
                float w = font.getStringWidth(line.toString()) / 1000 * size;
                if (w > maxWidth) {
                    result.add(line.substring(0, line.length() - 1));
                    line = new StringBuilder().append(text.charAt(i));
                }
            } catch (IllegalArgumentException e) {
                // 遇到字体无法编码的字符，跳过该字符
                line.deleteCharAt(line.length() - 1);
            }
        }
        if (line.length() > 0) {
            result.add(line.toString());
        }
        return result;
    }

    /**
     * 加载中文字体，依次尝试候选路径，全部失败回退 Helvetica（中文将不可见但不报错）
     */
    private PDFont loadChineseFont(PDDocument doc) {
        for (String path : FONT_CANDIDATES) {
            File f = new File(path);
            if (!f.exists() || !f.isFile()) {
                continue;
            }
            try (InputStream is = new FileInputStream(f)) {
                PDFont font = PDType0Font.load(doc, is);
                log.info("PDF 中文字体加载成功: {}", path);
                return font;
            } catch (Exception e) {
                log.warn("加载字体失败 {}: {}", path, e.getMessage());
            }
        }
        log.warn("未找到可用中文字体，PDF 中文可能无法显示，回退 Helvetica");
        return new PDType1Font(Standard14Fonts.FontName.HELVETICA);
    }

    private String detectExt(byte[] bytes) {
        if (bytes.length >= 2 && (bytes[0] & 0xFF) == 0xFF && (bytes[1] & 0xFF) == 0xD8) {
            return "jpg";
        }
        return "png";
    }

    private String safe(String s, String def) {
        return (s == null || s.isBlank()) ? def : s;
    }

    private String truncate(String s, int max) {
        if (s == null) {
            return "";
        }
        return s.length() > max ? s.substring(0, max) + "..." : s;
    }
}
