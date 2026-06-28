package com.errorbook.util;

import com.errorbook.storage.CropArea;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.UUID;

/**
 * 图片预处理工具（一期不引入 OpenCV，使用 JDK 自带 BufferedImage 实现）
 * <p>提供：灰度化 → 自适应二值化（Otsu 阈值，去阴影）→ 边缘裁剪。</p>
 * <p>一期为简化实现，旋转矫正暂不实现（视觉 OCR 模型对原图宽容度高）。</p>
 */
@Slf4j
@Component
public class ImagePreprocessUtil {

    /**
     * 预处理图片字节：灰度化 + Otsu 二值化 + 白边裁剪，输出 PNG 字节
     *
     * @param src 原始图片字节
     * @return 预处理后图片字节；处理失败时原样返回
     */
    public byte[] preprocess(byte[] src) {
        if (src == null || src.length == 0) {
            return src;
        }
        try {
            BufferedImage origin = ImageIO.read(new ByteArrayInputStream(src));
            if (origin == null) {
                return src;
            }
            // 1. 灰度化
            BufferedImage gray = toGray(origin);
            // 2. Otsu 自适应二值化（去阴影）
            BufferedImage binary = otsuBinarize(gray);
            // 3. 裁剪白边
            BufferedImage cropped = cropWhiteBorder(binary);
            // 输出 PNG
            ByteArrayOutputStream baos = new ByteArrayOutputStream();
            ImageIO.write(cropped, "png", baos);
            return baos.toByteArray();
        } catch (IOException e) {
            log.warn("图片预处理失败，返回原图: {}", e.getMessage());
            return src;
        }
    }

    /**
     * 灰度化：按 ITU-R BT.601 亮度公式
     */
    private BufferedImage toGray(BufferedImage src) {
        BufferedImage gray = new BufferedImage(src.getWidth(), src.getHeight(), BufferedImage.TYPE_BYTE_GRAY);
        for (int y = 0; y < src.getHeight(); y++) {
            for (int x = 0; x < src.getWidth(); x++) {
                int rgb = src.getRGB(x, y);
                int r = (rgb >> 16) & 0xFF;
                int g = (rgb >> 8) & 0xFF;
                int b = rgb & 0xFF;
                int lum = (int) (0.299 * r + 0.587 * g + 0.114 * b);
                gray.setRGB(x, y, (lum << 16) | (lum << 8) | lum);
            }
        }
        return gray;
    }

    /**
     * Otsu 自适应阈值二值化：自动计算最佳阈值，去除阴影与光照不均
     */
    private BufferedImage otsuBinarize(BufferedImage gray) {
        int w = gray.getWidth();
        int h = gray.getHeight();
        int[] hist = new int[256];
        for (int y = 0; y < h; y++) {
            for (int x = 0; x < w; x++) {
                int lum = gray.getRGB(x, y) & 0xFF;
                hist[lum]++;
            }
        }
        int total = w * h;
        float sum = 0;
        for (int i = 0; i < 256; i++) {
            sum += i * hist[i];
        }
        float sumB = 0;
        int wB = 0;
        int threshold = 127;
        float maxVar = 0;
        for (int t = 0; t < 256; t++) {
            wB += hist[t];
            if (wB == 0) {
                continue;
            }
            int wF = total - wB;
            if (wF == 0) {
                break;
            }
            sumB += (float) (t * hist[t]);
            float mB = sumB / wB;
            float mF = (sum - sumB) / wF;
            float betweenVar = (float) wB * (float) wF * (mB - mF) * (mB - mF);
            if (betweenVar > maxVar) {
                maxVar = betweenVar;
                threshold = t;
            }
        }
        BufferedImage binary = new BufferedImage(w, h, BufferedImage.TYPE_BYTE_BINARY);
        for (int y = 0; y < h; y++) {
            for (int x = 0; x < w; x++) {
                int lum = gray.getRGB(x, y) & 0xFF;
                binary.setRGB(x, y, lum > threshold ? 0xFFFFFF : 0x000000);
            }
        }
        return binary;
    }

    /**
     * 裁剪全白边缘（简化边缘检测：寻找非白像素的最小包围盒）
     */
    private BufferedImage cropWhiteBorder(BufferedImage img) {
        int w = img.getWidth();
        int h = img.getHeight();
        int minX = w, minY = h, maxX = -1, maxY = -1;
        for (int y = 0; y < h; y++) {
            for (int x = 0; x < w; x++) {
                int rgb = img.getRGB(x, y) & 0xFF;
                if (rgb < 200) { // 非白像素
                    if (x < minX) minX = x;
                    if (x > maxX) maxX = x;
                    if (y < minY) minY = y;
                    if (y > maxY) maxY = y;
                }
            }
        }
        if (maxX < 0 || maxY < 0) {
            return img; // 全白，不裁剪
        }
        int cw = maxX - minX + 1;
        int ch = maxY - minY + 1;
        if (cw < 10 || ch < 10 || (cw == w && ch == h)) {
            return img;
        }
        return img.getSubimage(minX, minY, cw, ch);
    }

    /** 统一文件命名时间格式：yyyyMMddHHmmss */
    private static final DateTimeFormatter KEY_FMT = DateTimeFormatter.ofPattern("yyyyMMddHHmmss");

    /**
     * 按裁剪区域裁剪图片（二期新增）
     * <p>仅将裁剪区域内图像送入 OCR 识别，原始完整图片仍由存储层保留存档。</p>
     *
     * @param src  原始图片字节
     * @param area 裁剪区域（null 时原样返回）
     * @return 裁剪后图片字节（PNG 格式）；处理失败时原样返回
     */
    public byte[] crop(byte[] src, CropArea area) {
        if (src == null || src.length == 0 || area == null) {
            return src;
        }
        try {
            BufferedImage origin = ImageIO.read(new ByteArrayInputStream(src));
            if (origin == null) {
                return src;
            }
            int w = origin.getWidth();
            int h = origin.getHeight();
            // 边界保护：裁剪区域不能超出原图
            int x = Math.max(0, Math.min(area.getX(), w - 1));
            int y = Math.max(0, Math.min(area.getY(), h - 1));
            int cw = Math.min(area.getWidth(), w - x);
            int ch = Math.min(area.getHeight(), h - y);
            if (cw <= 0 || ch <= 0) {
                return src;
            }
            BufferedImage sub = origin.getSubimage(x, y, cw, ch);
            ByteArrayOutputStream baos = new ByteArrayOutputStream();
            ImageIO.write(sub, "png", baos);
            return baos.toByteArray();
        } catch (IOException e) {
            log.warn("图片裁剪失败，返回原图: {}", e.getMessage());
            return src;
        }
    }

    /**
     * 生成统一命名规则文件标识（二期新增）
     * <p>命名规则：yyyyMMddHHmmss_UUID.后缀</p>
     * <p>示例：20240628143005_a1b2c3d4e5f6789012345678.png</p>
     *
     * @param originalName 原始文件名（用于推断扩展名）
     * @return 统一命名文件标识
     */
    public String generateTimeBasedKey(String originalName) {
        String ts = LocalDateTime.now().format(KEY_FMT);
        String uuid = UUID.randomUUID().toString().replace("-", "");
        return ts + "_" + uuid + extractExtension(originalName);
    }

    /**
     * 从原始文件名提取扩展名（含点，如 .png），无扩展名返回空串
     */
    private String extractExtension(String originalName) {
        if (originalName == null) {
            return "";
        }
        int idx = originalName.lastIndexOf('.');
        if (idx < 0) {
            return "";
        }
        return originalName.substring(idx).toLowerCase();
    }
}
