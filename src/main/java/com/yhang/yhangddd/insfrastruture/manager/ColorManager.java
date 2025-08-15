package com.yhang.yhangddd.insfrastruture.manager;

import java.awt.*;
import java.awt.image.BufferedImage;
import java.util.HashMap;
import java.util.Map;

public class ColorManager {
    public static Color getDominantColorQuantized(BufferedImage image) {
        Map<Integer, Integer> colorCount = new HashMap<>();

        for (int y = 0; y < image.getHeight(); y++) {
            for (int x = 0; x < image.getWidth(); x++) {
                int rgb = image.getRGB(x, y);
                if ((rgb >> 24) == 0x00) continue; // 跳过透明

                Color color = new Color(rgb);
                // 量化：只保留 R/G/B 高 5 位（32×32×32 = 32768 种颜色）
                int r = (color.getRed() >> 3) & 0x1F;
                int g = (color.getGreen() >> 3) & 0x1F;
                int b = (color.getBlue() >> 3) & 0x1F;
                int key = (r << 10) | (g << 5) | b;

                colorCount.merge(key, 1, Integer::sum);
            }
        }

        int dominantKey = colorCount.entrySet().stream()
                .max(Map.Entry.comparingByValue())
                .map(Map.Entry::getKey)
                .orElse(0);

        // 还原为真实颜色（乘回 8）
        int r = (dominantKey >> 10) & 0x1F;
        int g = (dominantKey >> 5) & 0x1F;
        int b = dominantKey & 0x1F;
        return new Color(r << 3, g << 3, b << 3);
    }
    /**
     * 计算两个颜色的相似度
     *
     * @param color1 第一个颜色
     * @param color2 第二个颜色
     * @return 相似度（0到1之间，1为完全相同）
     */
    public static double calculateSimilarity(Color color1, Color color2) {
        int r1 = color1.getRed();
        int g1 = color1.getGreen();
        int b1 = color1.getBlue();

        int r2 = color2.getRed();
        int g2 = color2.getGreen();
        int b2 = color2.getBlue();

        // 计算欧氏距离
        double distance = Math.sqrt(Math.pow(r1 - r2, 2) + Math.pow(g1 - g2, 2) + Math.pow(b1 - b2, 2));

        // 计算相似度
        return 1 - distance / Math.sqrt(3 * Math.pow(255, 2));
    }
}
