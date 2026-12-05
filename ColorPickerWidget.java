package com.example.custombook.client.widget;

import com.example.custombook.client.ClientStore;
import com.example.custombook.util.Colors;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.narration.NarrationElementOutput;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.network.chat.Component;

import java.util.List;
import java.util.function.IntConsumer;

/**
 * Seletor de cor reutilizável, de cima para baixo:
 * quadrado saturação × brilho, barra de matiz, paleta de 24 cores e favoritas.
 * Clique esquerdo escolhe; clique direito numa favorita a remove.
 * O campo HEX e a prévia ficam por conta de quem usa o widget.
 */
public class ColorPickerWidget extends AbstractWidget {
    public static final int WIDTH = 108;
    public static final int HEIGHT = 122;
    /** Posição (relativa ao widget) da linha de favoritas. */
    public static final int FAV_Y = 112;

    private static final int SV_H = 64;
    private static final int HUE_Y = 68, HUE_H = 10;
    private static final int PAL_Y = 82;
    private static final int CELL = 9, COLS = 12;

    private static final int[] PALETTE = {
            0x000000, 0x3B2A14, 0x5C3A21, 0x8B1A1A, 0xC0392B, 0xEE6C4D,
            0xD9453A, 0xE67E22, 0xF1C40F, 0xD4AF37, 0xC9A227, 0xFFD700,
            0xFFFFFF, 0xD9D9D9, 0x8C8C8C, 0x2ECC71, 0x1F8A70, 0x1ABC9C,
            0x00E5FF, 0x3498DB, 0x0B3C5D, 0x7B2CBF, 0xFF2E88, 0xF1E3C0
    };

    private enum Drag { NONE, SV, HUE }

    private final IntConsumer onChange;
    private float hue, sat, val;
    private int rgb;
    private Drag drag = Drag.NONE;

    public ColorPickerWidget(int x, int y, int initialRgb, IntConsumer onChange) {
        super(x, y, WIDTH, HEIGHT, Component.literal("Seletor de cor"));
        this.onChange = onChange;
        setColor(initialRgb);
    }

    public int getColor() {
        return rgb;
    }

    /** Define a cor sem disparar o callback (usado quando a mudança veio de fora, ex.: campo HEX). */
    public void setColor(int newRgb) {
        this.rgb = newRgb & 0xFFFFFF;
        float[] hsv = Colors.rgbToHsv(rgb);
        // cinza/preto não têm matiz: mantém o que já estava para a barra não "pular"
        if (hsv[1] > 0.001f && hsv[2] > 0.001f) hue = hsv[0];
        sat = hsv[1];
        val = hsv[2];
    }

    private void pick(int newRgb) {
        setColor(newRgb);
        onChange.accept(rgb);
    }

    private void fromHsv() {
        rgb = Colors.hsvToRgb(hue, sat, val);
        onChange.accept(rgb);
    }

    // ----------------------------------------------------------------- entrada

    @Override
    public boolean mouseClicked(double mx, double my, int button) {
        if (!this.active || !this.visible || !isMouseOver(mx, my)) return false;
        int lx = (int) (mx - getX());
        int ly = (int) (my - getY());

        List<Integer> favs = ClientStore.favorites();
        int fav = cell(lx, ly, FAV_Y, 1);

        if (button == 1) {
            if (fav >= 0 && fav < favs.size()) {
                ClientStore.removeFavorite(favs.get(fav));
                return true;
            }
            return false;
        }
        if (button != 0) return false;

        if (ly >= 0 && ly < SV_H) {
            drag = Drag.SV;
            updateSv(mx, my);
            return true;
        }
        if (ly >= HUE_Y && ly < HUE_Y + HUE_H) {
            drag = Drag.HUE;
            updateHue(mx);
            return true;
        }
        int pal = cell(lx, ly, PAL_Y, 2);
        if (pal >= 0 && pal < PALETTE.length) {
            pick(PALETTE[pal]);
            return true;
        }
        if (fav >= 0 && fav < favs.size()) {
            pick(favs.get(fav));
            return true;
        }
        return false;
    }

    @Override
    public void onDrag(double mx, double my, double dx, double dy) {
        if (drag == Drag.SV) updateSv(mx, my);
        else if (drag == Drag.HUE) updateHue(mx);
    }

    @Override
    public void onRelease(double mx, double my) {
        drag = Drag.NONE;
    }

    private void updateSv(double mx, double my) {
        sat = clamp((float) ((mx - getX()) / (WIDTH - 1)));
        val = 1f - clamp((float) ((my - getY()) / (SV_H - 1)));
        fromHsv();
    }

    private void updateHue(double mx) {
        hue = clamp((float) ((mx - getX()) / (WIDTH - 1)));
        fromHsv();
    }

    private static float clamp(float v) {
        return Math.max(0f, Math.min(1f, v));
    }

    /** Índice da célula (linha*12 + coluna) em uma grade que começa em startY, ou -1. */
    private static int cell(int lx, int ly, int startY, int rows) {
        if (ly < startY || ly >= startY + rows * CELL || lx < 0 || lx >= COLS * CELL) return -1;
        return ((ly - startY) / CELL) * COLS + lx / CELL;
    }

    // ------------------------------------------------------------------ desenho

    @Override
    public void renderWidget(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
        int x = getX(), y = getY();

        // Quadrado saturação × brilho (uma coluna de 1px por valor de saturação)
        for (int i = 0; i < WIDTH; i++) {
            int topColor = Colors.argb(Colors.hsvToRgb(hue, i / (float) (WIDTH - 1), 1f));
            g.fillGradient(x + i, y, x + i + 1, y + SV_H, topColor, 0xFF000000);
        }
        outline(g, x - 1, y - 1, WIDTH + 2, SV_H + 2, 0xFF000000);
        int mx = x + Math.round(sat * (WIDTH - 1));
        int my = y + Math.round((1f - val) * (SV_H - 1));
        outline(g, mx - 3, my - 3, 7, 7, 0xFF000000);
        outline(g, mx - 2, my - 2, 5, 5, 0xFFFFFFFF);

        // Barra de matiz
        for (int i = 0; i < WIDTH; i++) {
            g.fill(x + i, y + HUE_Y, x + i + 1, y + HUE_Y + HUE_H,
                    Colors.argb(Colors.hsvToRgb(i / (float) (WIDTH - 1), 1f, 1f)));
        }
        outline(g, x - 1, y + HUE_Y - 1, WIDTH + 2, HUE_H + 2, 0xFF000000);
        int hx = x + Math.round(hue * (WIDTH - 1));
        g.fill(hx - 1, y + HUE_Y - 2, hx + 2, y + HUE_Y + HUE_H + 2, 0xFFFFFFFF);
        g.fill(hx, y + HUE_Y - 1, hx + 1, y + HUE_Y + HUE_H + 1, 0xFF000000);

        // Paleta
        for (int i = 0; i < PALETTE.length; i++) {
            int cx = x + (i % COLS) * CELL;
            int cy = y + PAL_Y + (i / COLS) * CELL;
            g.fill(cx, cy, cx + CELL - 1, cy + CELL - 1, Colors.argb(PALETTE[i]));
            if (PALETTE[i] == rgb) outline(g, cx - 1, cy - 1, CELL + 1, CELL + 1, 0xFFFFFFFF);
        }
        hoverOutline(g, mouseX, mouseY, PAL_Y, 2, PALETTE.length);

        // Favoritas
        List<Integer> favs = ClientStore.favorites();
        for (int i = 0; i < COLS; i++) {
            int cx = x + i * CELL;
            int cy = y + FAV_Y;
            if (i < favs.size()) {
                g.fill(cx, cy, cx + CELL - 1, cy + CELL - 1, Colors.argb(favs.get(i)));
                if (favs.get(i) == rgb) outline(g, cx - 1, cy - 1, CELL + 1, CELL + 1, 0xFFFFFFFF);
            } else {
                g.fill(cx, cy, cx + CELL - 1, cy + CELL - 1, 0xFF2A2A2A);
            }
        }
        hoverOutline(g, mouseX, mouseY, FAV_Y, 1, favs.size());
    }

    private void hoverOutline(GuiGraphics g, int mouseX, int mouseY, int startY, int rows, int count) {
        int idx = cell(mouseX - getX(), mouseY - getY(), startY, rows);
        if (idx < 0 || idx >= count) return;
        int cx = getX() + (idx % COLS) * CELL;
        int cy = getY() + startY + (idx / COLS) * CELL;
        outline(g, cx - 1, cy - 1, CELL + 1, CELL + 1, 0xFFE0E0E0);
    }

    private static void outline(GuiGraphics g, int x, int y, int w, int h, int color) {
        g.fill(x, y, x + w, y + 1, color);
        g.fill(x, y + h - 1, x + w, y + h, color);
        g.fill(x, y + 1, x + 1, y + h - 1, color);
        g.fill(x + w - 1, y + 1, x + w, y + h - 1, color);
    }

    @Override
    public void updateWidgetNarration(NarrationElementOutput output) {
        this.defaultButtonNarrationText(output);
    }
}
