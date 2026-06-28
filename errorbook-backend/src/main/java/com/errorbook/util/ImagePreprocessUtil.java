package com.errorbook.util;

import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;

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
}
