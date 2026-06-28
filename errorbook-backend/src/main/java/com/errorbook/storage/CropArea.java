package com.errorbook.storage;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * 图片裁剪区域参数
 * <p>用于 StorageService 上传重载方法，仅将裁剪区域内图像送入 OCR 识别。
 * 原始完整图片仍由本地/MinIO 保留存档。</p>
 * <p>坐标以原图左上角为原点，单位为像素。</p>
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
public class CropArea {

    /** 裁剪区域左上角 X 坐标（像素） */
    private int x;

    /** 裁剪区域左上角 Y 坐标（像素） */
    private int y;

    /** 裁剪区域宽度（像素） */
    private int width;

    /** 裁剪区域高度（像素） */
    private int height;
}
