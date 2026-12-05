package com.example.custombook.util;

/** Funções de cor sem dependência do Minecraft (RGB = 0xRRGGBB, ARGB = 0xAARRGGBB). */
public final class Colors {
    private Colors() {}

    public static int argb(int rgb) {
        return 0xFF000000 | (rgb & 0xFFFFFF);
    }

    public static int mix(int a, int b, float t) {
        t = Math.max(0f, Math.min(1f, t));
        int r = Math.round(((a >> 16) & 255) * (1 - t) + ((b >> 16) & 255) * t);
        int g = Math.round(((a >> 8) & 255) * (1 - t) + ((b >> 8) & 255) * t);
        int bl = Math.round((a & 255) * (1 - t) + (b & 255) * t);
        return (r << 16) | (g << 8) | bl;
    }

    public static int lighten(int rgb, float t) {
        return mix(rgb, 0xFFFFFF, t);
    }

    public static int darken(int rgb, float t) {
        return mix(rgb, 0x000000, t);
    }

    // ------------------------------------------------------------------ HEX

    public static boolean isHex(String s) {
        if (s == null) return false;
        String t = s.trim();
        if (t.startsWith("#")) t = t.substring(1);
        if (t.length() != 6) return false;
        for (int i = 0; i < 6; i++) {
            if (Character.digit(t.charAt(i), 16) < 0) return false;
        }
        return true;
    }

    public static int parseHex(String s, int fallback) {
        if (!isHex(s)) return fallback;
        String t = s.trim();
        if (t.startsWith("#")) t = t.substring(1);
        return Integer.parseInt(t, 16);
    }

    public static String toHex(int rgb) {
        return String.format("#%06X", rgb & 0xFFFFFF);
    }

    // ------------------------------------------------------------------ HSV

    /** h, s, v em [0, 1]. */
    public static int hsvToRgb(float h, float s, float v) {
        h = h - (float) Math.floor(h);
        float hh = h * 6f;
        int i = (int) hh;
        float f = hh - i;
        float p = v * (1f - s);
        float q = v * (1f - s * f);
        float t = v * (1f - s * (1f - f));
        float r, g, b;
        switch (i % 6) {
            case 0 -> { r = v; g = t; b = p; }
            case 1 -> { r = q; g = v; b = p; }
            case 2 -> { r = p; g = v; b = t; }
            case 3 -> { r = p; g = q; b = v; }
            case 4 -> { r = t; g = p; b = v; }
            default -> { r = v; g = p; b = q; }
        }
        return (Math.round(r * 255) << 16) | (Math.round(g * 255) << 8) | Math.round(b * 255);
    }

    /** Devolve {h, s, v} em [0, 1]. */
    public static float[] rgbToHsv(int rgb) {
        float r = ((rgb >> 16) & 255) / 255f;
        float g = ((rgb >> 8) & 255) / 255f;
        float b = (rgb & 255) / 255f;
        float max = Math.max(r, Math.max(g, b));
        float min = Math.min(r, Math.min(g, b));
        float d = max - min;
        float h;
        if (d == 0f) h = 0f;
        else if (max == r) h = ((g - b) / d) % 6f;
        else if (max == g) h = (b - r) / d + 2f;
        else h = (r - g) / d + 4f;
        h /= 6f;
        if (h < 0f) h += 1f;
        float s = max == 0f ? 0f : d / max;
        return new float[]{h, s, max};
    }
}
