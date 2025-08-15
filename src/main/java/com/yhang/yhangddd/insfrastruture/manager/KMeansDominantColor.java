package com.yhang.yhangddd.insfrastruture.manager;

import java.awt.Color;
import java.awt.image.BufferedImage;
import java.util.*;

public class KMeansDominantColor {

    public static Color getDominantColorKMeans(BufferedImage image, int k) {
        List<Color> pixels = new ArrayList<>();
        for (int y = 0; y < image.getHeight(); y++) {
            for (int x = 0; x < image.getWidth(); x++) {
                int rgb = image.getRGB(x, y);
                if ((rgb >> 24) != 0x00) { // 非透明
                    pixels.add(new Color(rgb));
                }
            }
        }

        if (pixels.isEmpty()) return Color.GRAY;

        // 初始化 K 个中心点
        List<Color> centroids = new ArrayList<>(pixels.subList(0, Math.min(k, pixels.size())));

        for (int iter = 0; iter < 20; iter++) {
            Map<Color, List<Color>> clusters = new HashMap<>();
            for (Color c : centroids) clusters.put(c, new ArrayList<>());

            // 分配像素到最近的中心
            for (Color pixel : pixels) {
                Color nearest = centroids.stream()
                        .min((a, b) -> Double.compare(distance(a, b), distance(pixel, a)))
                        .orElse(pixel);
                clusters.get(nearest).add(pixel);
            }

            // 更新中心点
            boolean changed = false;
            for (Map.Entry<Color, List<Color>> entry : clusters.entrySet()) {
                Color old = entry.getKey();
                List<Color> group = entry.getValue();
                if (group.isEmpty()) continue;

                Color newCenter = averageColor(group);
                centroids.remove(old);
                centroids.add(newCenter);

                if (distance(old, newCenter) > 1) changed = true;
            }
            if (!changed) break;
        }

        // 返回最大的簇的中心
        return centroids.stream()
                .max((a, b) -> {
                    long countA = pixels.stream().filter(p -> distance(p, a) < 20).count();
                    long countB = pixels.stream().filter(p -> distance(p, b) < 20).count();
                    return Long.compare(countA, countB);
                })
                .orElse(Color.GRAY);
    }

    private static double distance(Color a, Color b) {
        return Math.pow(a.getRed() - b.getRed(), 2) +
               Math.pow(a.getGreen() - b.getGreen(), 2) +
               Math.pow(a.getBlue() - b.getBlue(), 2);
    }

    private static Color averageColor(List<Color> colors) {
        long r = 0, g = 0, b = 0;
        for (Color c : colors) {
            r += c.getRed();
            g += c.getGreen();
            b += c.getBlue();
        }
        int n = colors.size();
        return new Color((int)(r/n), (int)(g/n), (int)(b/n));
    }
}